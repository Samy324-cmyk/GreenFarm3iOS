"""Run the original watermill through the FreeJ2ME farm touchscreen."""
import argparse
import os
from pathlib import Path
import shutil
import subprocess

p = argparse.ArgumentParser(description=__doc__)
for name in ('game', 'emulator', 'profile'):
    p.add_argument(name, type=Path)
p.add_argument('--migrated',action='store_true')
p.add_argument('--scenery',action='store_true',help='Also clear the selectable bit and leave an old tutorial marker')
args = p.parse_args()
here = Path(__file__).resolve().parent
bench = here.parent / 'emulator'
out, game, api = (getattr(args, n).resolve() for n in ('profile', 'game', 'emulator'))
out.mkdir(parents=True)
shutil.copytree(bench / 'fixtures/level3/rms', out / 'rms')
driver = out / 'TouchBench.java'
source = (bench / 'TouchBench.java').read_text()
driver.write_text(source.replace('case "quit":',
    f'case "watermill": WatermillProbe.run({str(args.migrated or args.scenery).lower()}, {str(args.scenery).lower()});break;\ncase "watermill-dismiss": WatermillProbe.dismiss();break;\ncase "quit":'))
subprocess.run(['javac','--release','8','-Xlint:-options','-cp',str(api),'-d',str(out),
                str(driver),str(here/'MarketProbe.java'),str(here/'WatermillProbe.java')], check=True)
ready = (bench/'verify-reload.txt').read_text().splitlines()[0]
cmd = ['java','-Djava.awt.headless=true','-Djava.security.manager=allow',
       '-Dfile.encoding=ISO_8859_1',f'-Duser.home={out}',f'-Djava.io.tmpdir={out}',
       '-cp',os.pathsep.join((str(out),str(api))),'TouchBench',str(game),'480','800','0']
with (out/'run.log').open('wb') as log:
    run = subprocess.run(cmd,cwd=out,input=(ready+'\nwatermill\nwait 750\nshot aviso\nwatermill-dismiss\nquit\n').encode(),
                         stdout=log,stderr=subprocess.STDOUT,timeout=75)
report = (out/'run.log').read_text(encoding='latin1')
if run.returncode or not all(s in report for s in ('WATERMILL_DIALOG_OK', 'WATERMILL_DISMISS_OK')):
    raise SystemExit(report)
print('WATERMILL_DIALOG_OK')
