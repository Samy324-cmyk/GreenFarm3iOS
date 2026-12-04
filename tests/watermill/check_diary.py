"""Exercise six native diary detail panels, a full legacy notebook and a reload."""
import argparse
import os
from pathlib import Path
import shutil
import subprocess

p=argparse.ArgumentParser()
for key in ('legacy','jar','api','out'):
    p.add_argument(key,type=Path)
a=p.parse_args()
here=Path(__file__).resolve().parent
tests=here.parent
bench=tests/'emulator'
legacy,jar,api,out=(getattr(a,key).resolve() for key in ('legacy','jar','api','out'))
out.mkdir(parents=True)
shutil.copytree(bench/'fixtures/level3/rms',out/'rms')
actions=('seed','checkAndSave','legacy','reload')
source=(bench/'TouchBench.java').read_text().replace('case "quit":',
    ''.join('case "diary-'+x+'":WatermillDiaryProbe.'+x+'();break;\n' for x in actions)+'case "quit":')
(out/'TouchBench.java').write_text(source)
subprocess.run(['javac','--release','17','-cp',str(api),'-d',str(out),str(out/'TouchBench.java'),
                str(here/'WatermillDiaryProbe.java'),str(tests/'catalog/MarketProbe.java')],check=True)
ready=(bench/'verify-reload.txt').read_text().splitlines()[0]
for name,subject,marker in zip(actions,(legacy,jar,legacy,jar),
    ('ORIGINAL_SAVE_OK','PROJECTED_SAVE_OK','LEGACY_PRESERVED','RELOAD_RESTORED')):
    run_dir=out
    if name=="legacy":
        run_dir=out/"legacy-copy"
        shutil.copytree(out/"rms",run_dir/"rms")
    opts=['java','-Xmx256m','-Djava.security.manager=allow','-Djava.awt.headless=true',
          '-Dfile.encoding=ISO_8859_1',f'-Duser.home={run_dir}',f'-Djava.io.tmpdir={run_dir}',
          '-cp',os.pathsep.join((str(out),str(api))),'TouchBench',str(subject),'480','800','0']
    log=out/(name+'.log')
    with log.open('wb') as handle:
        r=subprocess.run(opts,cwd=run_dir,input=f'{ready}\ndiary-{name}\nquit\n'.encode(),
                         stdout=handle,stderr=subprocess.STDOUT,timeout=60)
    expected='WATERMILL_DIARY_'+marker
    if r.returncode or expected not in log.read_text(encoding='latin-1'):
        raise RuntimeError(f'{expected} not confirmed: see {log}')
    print(expected)
