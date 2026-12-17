"""Verify Manic pinch, camera anchoring, visible redraw, panning and optional RMS reload."""
import argparse
import asyncio
from hashlib import sha256
import json
from pathlib import Path
import shutil
import tempfile

from core import CORE_COMMIT
from farm import restore_level_three
from runtime import session
from scenes import capture

HERE = Path(__file__).resolve().parent


async def ready(page):
    await page.wait_for_function("gf3Scenes.matches({screen:17,button:65595})", timeout=210000)
    # WebKit may have populated the game's hit table while its LCD is still
    # displaying the loading bar. Wait for the original pause-button ink.
    await page.wait_for_function("""() => {
        const ctx=document.getElementById('canvas').getContext('2d');
        const px=ctx.getImageData(428,742,25,30).data;
        let count=0;
        for(let i=0;i<px.length;i+=4)if(px[i]===245 && px[i+1]===248 && px[i+2]===252)count++;
        return count>=290;
    }""", timeout=30000)
    await page.wait_for_timeout(1500)
    await page.evaluate((HERE / "zoom.js").read_text("utf8"))
    return await page.evaluate("gf3Zoom.state()")


async def pinch(page, out, report, ratio, first_up, dx, dy):
    start = await page.evaluate("gf3Zoom.state()")
    level = round(start["zoom"] * ratio)
    t0 = await page.evaluate("performance.now()")
    trace = await page.evaluate("args => gf3Zoom.pinch(...args)", [ratio, first_up, dx, dy])
    released = await page.evaluate("performance.now()")
    row = dict(start=start, expected=level, ratio=ratio, primaryFirst=first_up,
               shift=[dx, dy], samples=trace)
    report["gestures"].append(row)
    # Require both the requested level and the corresponding manor on the LCD.
    # The gesture is delivered exclusively through the device's touch events.
    await page.wait_for_function("""level => {
        const s=gf3Zoom.state();
        return s.screen!==17 || (s.zoom===level && gf3Zoom.manorScore()>.60);
    }""", arg=level, polling=80, timeout=35000)
    t1 = await page.evaluate("performance.now()")
    row.update(elapsedMs=round(t1-t0), afterReleaseMs=round(t1-released),
               manorScore=await page.evaluate("gf3Zoom.manorScore()"))
    end = await page.evaluate("gf3Zoom.state()")
    row["end"] = end
    if end["screen"] != 17 or end["zoom"] != level:
        raise AssertionError(f"A pinch activated a button or missed {level}%: {end}")
    # World coordinate beneath the initial midpoint must follow its movement.
    for axis, (anchor, drift) in enumerate(((440, dx), (270, dy))):
        predicted = (start["camera"][axis] + anchor) * level / start["zoom"] - anchor - drift
        if abs(end["camera"][axis] - predicted) > 2:
            raise AssertionError(f"Pinch slipped off its focus on axis {axis}: {row}")
    await page.wait_for_function("t => gf3Zoom.state().ticks > t+2", arg=end["ticks"], timeout=15000)
    await page.wait_for_timeout(750)
    held = await page.evaluate("gf3Zoom.state()")
    if held["zoom"] != level or held["camera"] != end["camera"] or held["screen"] != 17:
        raise AssertionError(f"View changed after release: {end} -> {held}")
    await capture(page, out / f"zoom-{level}.png")
    if level == 50 and not await page.evaluate("""() => {
        const raw = document.getElementById('canvas').getContext('2d').getImageData(467,310,11,150).data;
        let sky = 0;
        for(let i=0;i<raw.length;i+=4)if(raw[i+2]>200 && raw[i]<80)sky++;
        return sky>1500;
    }"""):
        raise AssertionError("Terrain visible in the northern sky at 50%")
    if level == 75 and not await page.evaluate("gf3Zoom.sidingIntact()"):
        raise AssertionError("Grass showing through manor wall at 75%")
    print(f'MANIC_PINCH {level}% {row["elapsedMs"]} ms, {row["afterReleaseMs"]} ms after release, '
          f'manor={row["manorScore"]:.2f}, camera={end["camera"]}', flush=True)


async def drag(page, report):
    # Reuse the same gesture and LCD timing as the full-scale pan benchmark.
    await page.evaluate((HERE / "pan.js").read_text("utf8"))
    await page.evaluate("attachScreen()")
    data = await page.evaluate("measurePan({pan:true,visual:false,duration:4300})")
    frames, cameras = data["frames"], data["camera"]
    distance = sum(abs(b[0]-a[0])+abs(b[1]-a[1]) for a, b in zip(cameras, cameras[1:]))
    final = await page.evaluate("gf3Zoom.state()")
    if len(frames) < 3 or distance < 120 or final["zoom"] != 72 or final["screen"] != 17:
        raise AssertionError(f"One-finger drag after pinch failed: {distance}px, {len(frames)} frames, {final}")
    gaps = sorted(b-a for a, b in zip(frames, frames[1:]))
    fps = 1000 * len(gaps) / (frames[-1]-frames[0])
    report["pan"] = dict(fps=fps, p95ms=gaps[int(.95*(len(gaps)-1))], cameraPixels=distance,
                         zoom=final["zoom"], frames=len(frames))
    print(f"MANIC_ZOOM_PAN {fps:.2f} FPS, {distance} camera pixels", flush=True)


async def run(args):
    jar, out = args.jar.resolve(strict=True), args.output.resolve()
    out.mkdir(parents=True, exist_ok=True)
    report = dict(jarSha256=sha256(jar.read_bytes()).hexdigest(), coreCommit=CORE_COMMIT,
                  engine=args.engine, gestures=[])
    options = dict(engine=args.engine, size="480x800", init_script=(HERE / "scenes.js").read_text("utf8"))
    with tempfile.TemporaryDirectory(prefix="gf3-zoom-") as folder:
        # Manic keys the fixture by the installed filename. Keep its build bytes unchanged.
        if jar.name != "GreenFarm3-MX.jar":
            jar = Path(shutil.copyfile(jar, Path(folder) / "GreenFarm3-MX.jar"))
        try:
            async with session(jar, before_open=restore_level_three, **options) as (page, logs):
                try:
                    home = await ready(page)
                    if home["zoom"] != 100:
                        raise AssertionError(f"Unexpected initial farm: {home}")
                    await capture(page, out / "zoom-100.png")
                    await pinch(page, out, report, .50, False, 0, 0)
                    await pinch(page, out, report, 2.00, True, 0, 0)
                    await pinch(page, out, report, .75, False, 0, 0)
                    await pinch(page, out, report, 1.20, True, 0, 0)
                    await pinch(page, out, report, .80, False, 36, -30)
                    await drag(page, report)
                    if args.reload:
                        data = await page.evaluate("window.j2meAPI.getSaveData()")
                        if not data:
                            raise RuntimeError("Manic could not export the zoomed farm")
                except Exception:
                    report["failure"] = await page.evaluate("window.gf3Zoom?.state() || gf3Scenes.state()")
                    raise
                finally:
                    await capture(page, out / "last.png")
                    (out / "core.log").write_text("\n".join(logs), "utf8")
            if args.reload:
                async def restore(page):
                    await page.wait_for_function("typeof fs !== 'undefined' && fs.exists('/Persistent')")
                    await page.evaluate("""b64 => new Promise((ok,fail) => SaveManager.importSaveFromZip(
                      new Blob([Uint8Array.from(atob(b64),c=>c.charCodeAt(0))]),
                      v=>v?ok():fail(Error('Import failed'))))""", data)
                async with session(jar, before_open=restore, **options) as (page, logs):
                    await ready(page)
                    await page.wait_for_function("gf3Zoom.state().zoom===72", timeout=20000)
                    report["restored"] = await page.evaluate("gf3Zoom.state()")
                    await capture(page, out / "restored.png")
                    print("MANIC_ZOOM_RELOAD 72%", flush=True)
        finally:
            (out / "zoom.json").write_text(json.dumps(report, indent=2)+"\n", "utf8")


if __name__ == "__main__":
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("jar", type=Path)
    cli.add_argument("output", type=Path)
    cli.add_argument("--engine", choices=("webkit", "chromium", "edge"), default="webkit")
    cli.add_argument("--reload", action="store_true", help="Export the save and restart in a fresh profile")
    asyncio.run(run(cli.parse_args()))
