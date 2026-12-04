"""Observe the real airborne flock and source 21 after restoring a saved farm."""
import argparse
import asyncio
from hashlib import sha256
import json
from pathlib import Path

from audio import MONITOR
from farm import restore_level_three
from runtime import session

HERE = Path(__file__).resolve().parent
FLOCK = r"""() => {
 const actor = CLASSES.getClass('f'), game = CLASSES.getClass('a');
 const rt = [...J2ME.RuntimeTemplate.all].find(r => r.staticObjectAddresses[game.id]);
 const offset = (type, name, desc, isStatic) =>
     type.getFieldByName(J2ME.toUTF8(name), J2ME.toUTF8(desc), isStatic).byteOffset;
 const address = (type, name, desc) => rt.staticObjectAddresses[type.id] + offset(type,name,desc,true);
 const read = (obj, name, desc='I') => i32[(obj+offset(actor,name,desc,false))>>2];
 window.flock = () => {
   const heads = J2ME.getArrayFromAddr(i32[address(actor,'a','[Lf;')>>2]);
   const camera = i32[address(game,'c','Lf;')>>2];
   for (const head of heads) {
     for(let f=head, n=0; f && n<1500; f=read(f,'a','Lf;'),n++) {
       if(read(f,'q')!==34 || read(f,'y')!==2 || read(f,'E')!==157) continue;
       const world = [read(f,'r'),read(f,'s')];
       return {at:performance.now(),world, intro:i8[address(game,'c','Z')],
         view:[world[0]-read(camera,'r'),world[1]-read(camera,'s')],
         clip:read(f,'D'),latched:!!i8[f+offset(actor,'o','Z',false)]};
     }
   }
   return null;
 };
}"""


async def check(jar, out, report, engine):
    hashes = {r['wavSha256']: r['apk'] for r in json.loads(report.read_text('utf8'))['media']['apkAudio']}
    out.mkdir(parents=True, exist_ok=True)
    async def prepare(page):
        await restore_level_three(page)
        await page.evaluate(MONITOR.replace('duration:this.buffer.duration,',
                                            'duration:this.buffer.duration, wall:performance.now(),'), hashes)
        await page.touchscreen.tap(1,1)

    samples = []
    async with session(jar, engine=engine, before_open=prepare, size='480x800',
                       init_script=(HERE/'scenes.js').read_text('utf8')) as (page, logs):
        try:
            await page.wait_for_function("gf3Scenes.matches({screen:17,button:65595})",timeout=90000)
            await page.evaluate(FLOCK)
            first, passed = None, None
            end = asyncio.get_running_loop().time()+108
            while asyncio.get_running_loop().time()<end:
                state = await page.evaluate('flock()')
                if state is not None and state['intro']==0:
                    samples.append(state)
                    x,y=state['view']
                    if 5<x<795 and 5<y<475:
                        first = state if first is None else first
                        if state['latched']:
                            passed=state
                            await page.screenshot(path=out/'bandada.png')
                            break
                await page.wait_for_timeout(100)
            if passed is None:
                raise AssertionError('Natural flock never entered the restored farm viewport')
            await page.wait_for_timeout(1600)
            calls = await page.evaluate('played.filter(p => p.id===21 && p.peak>0.001)')
            matches=[p for p in calls if first['at']-200<=p['wall']<=passed['at']+500]
            if len(matches)!=1:
                raise AssertionError(f'Expected one audible original duck call while in view: {matches}')
            print(f"MANIC_AIRBORNE_FLOCK_OK source=21 peak={matches[0]['peak']:.4f} intro=0",flush=True)
        finally:
            events=await page.evaluate('played')
            (out/'wildlife.json').write_text(json.dumps({'jarSha256':sha256(jar.read_bytes()).hexdigest(),
                    'engine':engine,'samples':samples,'webAudio':events},indent=2),'utf8')
            (out/'run.log').write_text('\n'.join(logs),'utf8')


if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('jar',type=Path)
    parser.add_argument('out',type=Path)
    parser.add_argument('--report',type=Path)
    parser.add_argument('--engine',choices=('chromium','edge','webkit'),default='chromium')
    args=parser.parse_args()
    asyncio.run(check(args.jar,args.out,args.report or args.jar.with_name('build.json'),args.engine))
