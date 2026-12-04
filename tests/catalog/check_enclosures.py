"""Run the original enclosure behavior probe in FreeJ2ME Plus."""
import argparse
import os
from pathlib import Path
import shutil
import subprocess

here=Path(__file__).resolve().parent
p=argparse.ArgumentParser(description=__doc__)
for name in ('game','emulator','profile'):
    p.add_argument(name,type=Path)
args=p.parse_args()
out,game,api=(getattr(args,x).resolve() for x in ('profile','game','emulator'))
out.mkdir(parents=True,exist_ok=False)
em=here.parent/'emulator'
shutil.copytree(em/'fixtures/level3/rms',out/'rms')
source=(em/'TouchBench.java').read_text(encoding='utf-8')
test=out/'TouchBench.java'
test.write_text(source.replace('case "quit":','case "enclosures": EnclosureProbe.check(platform.loader);break;\ncase "quit":'),encoding='utf-8')
subprocess.run(['javac','--release','8','-Xlint:-options','-cp',str(api),'-d',str(out),
                str(test),str(here/'MarketProbe.java'),str(here/'EnclosureProbe.java')],check=True)
cmd=['java','-Xmx384m','-Djava.security.manager=allow','-Djava.awt.headless=true',
     f'-Duser.home={out}',f'-Djava.io.tmpdir={out}','-Dfile.encoding=ISO_8859_1',
     '-cp',os.pathsep.join((str(out),str(api))),'TouchBench',str(game),'480','800','0']
ready=(em/'verify-reload.txt').read_text().splitlines()[0]
with (out/'run.log').open('wb') as log:
    result=subprocess.run(cmd,cwd=out,input=f'{ready}\nenclosures\nquit\n'.encode(),
                          stdout=log,stderr=subprocess.STDOUT,timeout=75)
report=(out/'run.log').read_text(encoding='latin1')
if result.returncode or 'ENCLOSURES_OK' not in report:
    raise SystemExit(report)
print('\n'.join(line for line in report.splitlines() if line.startswith('ENCLOSURE')))
