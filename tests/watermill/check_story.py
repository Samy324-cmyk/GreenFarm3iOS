"""Play the three added watermill missions and capture their native diary icons."""
import argparse,shutil,os,subprocess
from pathlib import Path
p=argparse.ArgumentParser()
for k in ('jar','api','out'): p.add_argument(k,type=Path)
a=p.parse_args()
here=Path(__file__).resolve().parent; tests=here.parent; bench=tests/'emulator'
jar,api,out=(a.jar.resolve(),a.api.resolve(),a.out.resolve())
out.mkdir(parents=True)
shutil.copytree(bench/'fixtures/level3/rms',out/'rms')
s=(bench/'TouchBench.java').read_text().replace('case "quit":',
    'case "story-play":WatermillStoryProbe.play();break;\ncase "story-reload":WatermillStoryProbe.reload();break;\ncase "quit":')
(out/'TouchBench.java').write_text(s)
sources=[out/'TouchBench.java',here/'WatermillGameplay.java',here/'WatermillDiaryProbe.java',
         here/'WatermillStoryProbe.java',tests/'catalog/MarketProbe.java']
subprocess.run(['javac','--release','17','-cp',str(api),'-d',str(out),*map(str,sources)],check=True)
ready=(bench/'verify-reload.txt').read_text().splitlines()[0]
for action in ('story-play','story-reload'):
    env=['java','-Xmx256m','-Djava.security.manager=allow','-Djava.awt.headless=true',
         '-Dfile.encoding=ISO_8859_1',f'-Duser.home={out}',f'-Djava.io.tmpdir={out}',
         '-cp',os.pathsep.join((str(out),str(api))),'TouchBench',str(jar),'480','800','0']
    with (out/(action+'.log')).open('wb') as log:
        r=subprocess.run(env,cwd=out,input=f'{ready}\n{action}\nquit\n'.encode(),stdout=log,stderr=subprocess.STDOUT,timeout=100)
    chk='WATERMILL_STORY_PLAY_OK' if action=='story-play' else 'WATERMILL_STORY_RELOAD_OK'
    if r.returncode or chk not in (out/(action+'.log')).read_text(encoding='latin-1'):
        raise RuntimeError(f'{action}: see {out}')
    print(chk)
