"""Run original dog mood/feeding and the ordinary livestock control in FreeJ2ME Plus."""
import argparse
import os
from pathlib import Path
import shutil
import subprocess

here=Path(__file__).resolve().parent
p=argparse.ArgumentParser(description=__doc__)
for name in ('game','emulator','profile'):
    p.add_argument(name,type=Path)
mode=p.add_mutually_exclusive_group()
mode.add_argument('--ground-feed',action='store_true',help='Verify the actual floor sprite for dogs and livestock')
mode.add_argument('--level-up',action='store_true',help='Feed a level-one adult at 26 XP to verify the level-two modal')
args=p.parse_args()
out,game,api=(getattr(args,x).resolve() for x in ('profile','game','emulator'))
out.mkdir(parents=True,exist_ok=False)
em=here.parent/'emulator'
shutil.copytree(em/'fixtures/level3/rms',out/'rms')
source=(em/'TouchBench.java').read_text(encoding='utf-8')
test=out/'TouchBench.java'
test.write_text(source.replace('case "quit":','case "care": CareProbe.run(t[1]);break;\ncase "quit":'),encoding='utf-8')
subprocess.run(['javac','--release','8','-Xlint:-options','-cp',str(api),'-d',str(out),
                str(test),str(here.parent/'catalog/MarketProbe.java'),str(here/'CareProbe.java')],check=True)
cmd=['java','-Xmx384m','-Djava.security.manager=allow','-Djava.awt.headless=true',
     f'-Duser.home={out}',f'-Djava.io.tmpdir={out}','-Dfile.encoding=ISO_8859_1',
     '-cp',os.pathsep.join((str(out),str(api))),'TouchBench',str(game),'480','800','0']
ready=(em/'verify-reload.txt').read_text().splitlines()[0]
actions='care feed-level2\nclose\nwait 700\nquit\n' if args.level_up else 'care feed\nshot despues\ncare roam\nshot paseo\ncare livestock\nquit\n'
markers=('TIRED','HUNGER','TOUCH_FEED','LEVEL2') if args.level_up else ('TIRED','HUNGER','TOUCH_FEED','LIVESTOCK','ANDROID_IDLE_ROLL','ROAM')
setup='care tired\nwait 750\nshot cansado\ncare hungry\nshot hambre\n'
if args.ground_feed:
    setup=''
    actions='care ground-setup\ncare ground-wheel\ncare ground-puppy\ncare ground-meal\ncare ground-grain\nquit\n'
    markers=('GROUND_WHEEL','GROUND_PUPPY','GROUND_MEAL','GROUND_GRAIN')
with (out/'run.log').open('wb') as log:
    result=subprocess.run(cmd,cwd=out,input=(ready+'\n'+setup+
                                          actions).encode(),
                          stdout=log,stderr=subprocess.STDOUT,timeout=95)
report=(out/'run.log').read_text(encoding='latin1')
if result.returncode or any('CARE_'+marker+'_OK' not in report for marker in markers):
    raise SystemExit(report)
print('\n'.join(line for line in report.splitlines() if line.startswith('CARE_')))
