"""Exercise the packaged river pixels and enlarged/reduced mill hit target."""
import argparse
import os
import shutil
import subprocess
from pathlib import Path
from PIL import Image, ImageChops

here = Path(__file__).resolve().parent
tests = here.parent
emulator = tests / 'emulator'
p = argparse.ArgumentParser()
for key in ('jar', 'api', 'out'):
    p.add_argument(key, type=Path)
a = p.parse_args()
jar, api, out = (item.resolve() for item in (a.jar, a.api, a.out))
out.mkdir(parents=True)
shutil.copytree(emulator/'fixtures/level3/rms', out/'rms')
driver = out/'TouchBench.java'
driver.write_text((emulator/'TouchBench.java').read_text().replace(
    'case "quit":', 'case "water-river":WatermillRiverProbe.run();break;\ncase "quit":'))
subprocess.run(['javac','--release','17','-cp',str(api),'-d',str(out),str(driver),
    str(tests/'catalog/MarketProbe.java'),str(tests/'catalog/ZoomProbe.java'),
    str(here/'WatermillGameplay.java'),str(here/'WatermillRiverProbe.java')],check=True)
ready = (emulator/'verify-reload.txt').read_text().splitlines()[0]
log = out/'river.log'
with log.open('wb') as stream:
    r = subprocess.run(['java','-Xmx256m','-Djava.security.manager=allow','-Djava.awt.headless=true',
         '-Dfile.encoding=ISO-8859-1',f'-Duser.home={out}',f'-Djava.io.tmpdir={out}',
         '-cp',os.pathsep.join((str(out),str(api))),'TouchBench',str(jar),'480','800','0'],
         cwd=out,input=f'{ready}\nwater-river\nquit\n'.encode(),stdout=stream,stderr=subprocess.STDOUT,timeout=60)
data = log.read_text(encoding='latin-1')
assert r.returncode == 0 and data.count('WATERMILL_RIVER_OK') == 2, data
for line in data.splitlines():
    if not line.startswith('MILL_ORIGIN '):
        continue
    z, u, v = map(int, line.split()[1:])
    f = z / 100
    bx = u - int(140*f) - (7 if z == 100 else 3)
    by = v - int(130*f) + int(16*f)
    patch = (bx+int(18*f),by+int(161*f),bx+int(111*f),by+int(201*f))
    frames = [Image.open(out/f'river-{z}-{n}.png').convert('RGB').crop(patch) for n in range(16)]
    # Bright blue highlights must actually appear on rendered video pixels,
    # and move across more than a single frame at each magnification.
    masks = []
    for frame in frames:
        masks.append(bytes(int(b > 183 and g > 167 and r > 68 and b > r + 22 and g > r + 13)
                           for r,g,b in frame.getdata()))
    assert len(set(masks)) >= 6 and max(map(sum,masks)) >= 9, (patch,z,[sum(m) for m in masks])
    assert max(sum(1 for px in ImageChops.difference(frames[0],frame).getdata()
                   if max(px) > 9) for frame in frames[1:]) >= round(95*f*f)
    print(f'WATERMILL_RIVER_PIXELS_OK zoom={z} movingHighlights={len(set(masks))}')
