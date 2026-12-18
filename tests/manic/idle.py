"""Measure Manic idle and walking LCD updates separately from game logic."""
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


def intervals(times, duration):
    gaps = sorted(b-a for a,b in zip([0, *times], [*times, duration]))
    return dict(count=len(times), fps=round(1000*len(times)/duration, 2),
                p95GapMs=round(gaps[int(.95*(len(gaps)-1))], 2), maxGapMs=round(gaps[-1], 2))


def summarize(data, visual):
    frames = data['frames']
    duration = data['durationMs']
    if len(frames)<3 or frames[0]['tick']==frames[-1]['tick']:
        raise AssertionError('The LCD or simulation stopped')
    stats = dict(lcd=intervals([f['ms'] for f in frames],duration))
    stats['logicHz'] = round(1000*(frames[-1]['tick']-frames[0]['tick']) /
                             (frames[-1]['ms']-frames[0]['ms']), 2)
    if visual:
        stats['readbackMs'] = round(sum(f['cost'] for f in frames)/len(frames), 3)
        stats['regions'] = {region:intervals([f['ms'] for f in frames if f['changed'][region]>=4],duration)
                            for region in frames[0]['changed']}
        # Only a visible difference at the same simulation tick shows that
        # the renderer supplied a new pose between two logic updates.
        for region, result in stats['regions'].items():
            result['sameTickChanges'] = sum(a['tick']==b['tick'] and b['changed'][region]>=4
                                            for a,b in zip(frames, frames[1:]))
        # Only the aggregate farm count is used for visible FPS. Region
        # counts can overlap when ducks fly over another animated sprite.
        stats['duckFrames'] = sum(f['ducks'] for f in frames)
        path = [f['farmer'] for f in frames if 'farmer' in f]
        stats['farmerDistance'] = sum(abs(a[0]-b[0])+abs(a[1]-b[1]) for a,b in zip(path,path[1:]))
        directions = [a[0]<b[0] for a,b in zip(path,path[1:]) if a[0]!=b[0]]
        stats['directionChanges'] = sum(a!=b for a,b in zip(directions,directions[1:]))
        if data['touches'] and (stats['farmerDistance'] < 150 or stats['directionChanges'] < 2):
            raise AssertionError('Touch sequence did not walk the farmer back and forth')
    return stats


async def measure(args):
    jar, out = args.jar.resolve(strict=True), args.out.resolve()
    out.mkdir(parents=True,exist_ok=True)
    report = dict(jarSha256=hashlib.sha256(jar.read_bytes()).hexdigest(), engine=args.engine,
                  coreCommit=CORE_COMMIT, size='480x800')
    with tempfile.TemporaryDirectory(prefix='gf3-idle-') as tmp:
        if jar.name!='GreenFarm3-MX.jar':
            jar = Path(shutil.copyfile(jar,Path(tmp)/'GreenFarm3-MX.jar'))
        async with session(jar,engine=args.engine,size=report['size'],before_open=restore_level_three,
                           init_script=(HERE/'scenes.js').read_text('utf8')) as (page,logs):
            try:
                home = report['home'] = await ready(page)
                if home['zoom']!=100:
                    raise AssertionError('Expected the level-three farm at 100%')
                await page.evaluate((HERE/'idle.js').read_text('utf8'))
                if args.zoom!=100:
                    await page.evaluate('z=>gf3Zoom.pinch(z/100,false)', args.zoom)
                    await page.wait_for_function('z=>gf3Zoom.state().zoom===z && gf3Zoom.manorScore()>.6',
                                                 arg=args.zoom, timeout=30000)
                    await page.wait_for_timeout(850)
                await capture(page,out/'home.png')
                for name in ('timing','idle','walk'):
                    opts=dict(home=home, duration=args.duration if name=='idle' else 3000,
                              visual=name!='timing',walk=name=='walk')
                    data = report[name] = await page.evaluate('opts=>measureIdle(opts)',opts)
                    pose = data['end'] = await page.evaluate('gf3Zoom.state()')
                    data['summary'] = summarize(data,opts['visual'])
                    print(name.upper(), json.dumps(data['summary']),flush=True)
                    if opts['visual'] and not data['summary']['regions']['farm']['sameTickChanges']:
                        raise AssertionError('Repeated farm frames between all simulation updates')
                    if pose['screen']!=17 or pose['zoom']!=args.zoom or pose['camera']!=data['camera']:
                        raise AssertionError(f'{name} changed screen or moved the camera: {pose}')
                    await capture(page,out/f'{name}.png')
            finally:
                await capture(page,out/'last.png')
                (out/'idle.json').write_text(json.dumps(report,indent=2)+'\n','utf8')
                (out/'core.log').write_text('\n'.join(logs),'utf8')


if __name__=='__main__':
    cli=argparse.ArgumentParser(description=__doc__)
    cli.add_argument('jar',type=Path)
    cli.add_argument('out',type=Path)
    cli.add_argument('--engine',choices=('webkit','chromium','edge'),default='webkit')
    cli.add_argument('--duration',type=int,default=7200,help='Idle pixel sampling period in milliseconds')
    cli.add_argument('--zoom',type=int,choices=(75,100),default=100)
    asyncio.run(measure(cli.parse_args()))
