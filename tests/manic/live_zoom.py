"""Measure visible camera movement during continuous pinch and subsequent drag."""
import argparse
import asyncio
import hashlib
import json
from pathlib import Path
import shutil
import tempfile

from core import CORE_COMMIT
from farm import restore_level_three
from runtime import session
from scenes import capture
from zoom import ready

HERE = Path(__file__).resolve().parent


def summarize(data, pinch):
    start, end = data['moves'][0][0], data['released']
    samples = [f for f in data['frames'] if start <= f['ms'] < end]
    changes = [f['ms'] for f in samples if f['delta'] >= .02]
    times = [start, *changes, end]
    gaps = sorted(b-a for a,b in zip(times,times[1:]))
    first = next((f['ms'] for f in data['frames'] if f['ms'] >= start and f['delta'] >= .02), None)
    metrics = dict(durationMs=end-start, moves=len(data['moves']), browserFrames=len(samples),
                   changedFrames=len(changes), visibleFps=1000*len(changes)/(end-start),
                   firstVisibleMs=None if first is None else first-start,
                   maxStillMs=gaps[-1], p95StillMs=gaps[int(.95*(len(gaps)-1))],
                   sampleCostMs=sum(f['cost'] for f in samples)/max(1,len(samples)))
    if pinch:
        final = next((f['ms'] for f in data['frames'] if f['ms'] >= end and f['target'] > .65), None)
        metrics.update(afterReleaseMs=None if final is None else final-end,
                       visibleZoomLevels=sorted({f['estimate'] for f in samples if f['best']>.6},reverse=True))
    else:
        cameras=[f['camera'] for f in samples if f['camera']]
        metrics['cameraPixels']=sum(abs(a[0]-b[0])+abs(a[1]-b[1]) for a,b in zip(cameras,cameras[1:]))
    data['summary'] = metrics
    print('PINCH' if pinch else 'PAN', json.dumps(metrics), flush=True)


async def measure(args):
    jar, out = args.jar.resolve(strict=True), args.out.resolve()
    out.mkdir(parents=True,exist_ok=True)
    report = dict(jarSha256=hashlib.sha256(jar.read_bytes()).hexdigest(), engine=args.engine,
                  coreCommit=CORE_COMMIT, size='480x800')
    with tempfile.TemporaryDirectory(prefix='gf3-live-zoom-') as tmp:
        if jar.name!='GreenFarm3-MX.jar':
            jar = Path(shutil.copyfile(jar,Path(tmp)/'GreenFarm3-MX.jar'))
        async with session(jar,engine=args.engine,size=report['size'],before_open=restore_level_three,
                           init_script=(HERE/'scenes.js').read_text('utf8')) as (page,logs):
            try:
                home = report['home'] = await ready(page)
                if home['zoom']!=100:
                    raise AssertionError('Expected a level-three farm at 100%')
                await capture(page,out/'home.png')
                await page.evaluate((HERE/'live_zoom.js').read_text('utf8'))
                for name, duration in [('pinch',args.duration),('pan',3200)]:
                    pinch = name=='pinch'
                    data = report[name] = await page.evaluate('opts=>liveZoom.run(opts)',dict(pinch=pinch,duration=duration))
                    summarize(data,pinch)
                    await capture(page,out/f'{name}.png')
                    if pinch:
                        if data['summary']['changedFrames'] < 5 or len(data['summary']['visibleZoomLevels']) < 4:
                            raise AssertionError('No continuous visual feedback during the pinch')
                        await page.wait_for_function('gf3Zoom.state().zoom===75 && gf3Zoom.manorScore()>.65',timeout=22000)
                    await page.wait_for_timeout(750)
                    pose = await page.wait_for_function("""() => {
                        const s=gf3Zoom.state();
                        return s.zoom===75 || s.screen!==17 ? s : false;
                    }""", timeout=5000)
                    end = data['state'] = await pose.json_value()
                    if end['zoom']!=75 or end['screen']!=17:
                        raise AssertionError(f'{name} lost camera or opened a menu: {end}')
                    if pinch:
                        await capture(page,out/'settled.png')
                        expected = [round((home['camera'][0]+440)*.75)-392,
                                    round((home['camera'][1]+270)*.75)-270]
                        if any(abs(a-b)>2 for a,b in zip(end['camera'],expected)):
                            raise AssertionError(f'Expected {expected}, observed {end}')
                        if data['summary']['afterReleaseMs'] is None:
                            raise AssertionError('Final projected manor missing on LCD')
                    elif data['summary']['cameraPixels'] < 120:
                        raise AssertionError('The pan failed to move the farm camera')
            finally:
                await capture(page,out/'last.png')
                (out/'live.json').write_text(json.dumps(report,indent=2)+'\n','utf8')
                (out/'core.log').write_text('\n'.join(logs),'utf8')


if __name__=='__main__':
    cli=argparse.ArgumentParser(description=__doc__)
    cli.add_argument('jar',type=Path)
    cli.add_argument('out',type=Path)
    cli.add_argument('--engine',choices=('webkit','chromium','edge'),default='webkit')
    cli.add_argument('--duration',type=int,default=1200,help='Pinch duration in milliseconds')
    asyncio.run(measure(cli.parse_args()))
