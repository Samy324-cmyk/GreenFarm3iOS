"""Drive real FreeJ2ME pointer events and capture the restoration as RGB frames."""
import argparse,shutil,os,subprocess
from pathlib import Path
p=argparse.ArgumentParser()
for k in ('jar','api','out'): p.add_argument(k,type=Path)
p.add_argument('--audio',action='store_true',help='Save the real decoded clips and a playback event tape for the trailer')
a=p.parse_args()
here=Path(__file__).resolve().parent; tests=here.parent; bench=tests/'emulator'
jar,api,out=(a.jar.resolve(),a.api.resolve(),a.out.resolve())
out.mkdir(parents=True)
shutil.copytree(bench/'fixtures/level3/rms',out/'rms')
s=(bench/'TouchBench.java').read_text().replace('case "quit":',
    'case "water-play":WatermillGameplay.run();break;\ncase "water-cold":WatermillGameplay.cold();break;\ncase "quit":')
(out/'TouchBench.java').write_text(s)
sources=[out/'TouchBench.java',here/'WatermillGameplay.java',tests/'catalog/MarketProbe.java']
if a.audio:
    sources.append(tests/'audio/CaptureAudio.java')
    service=out/'META-INF/services/javax.sound.sampled.spi.MixerProvider'
    service.parent.mkdir(parents=True)
    service.write_text('CaptureAudio\n','ascii')
subprocess.run(['javac','--release','17','-cp',str(api),'-d',str(out),*map(str,sources)],check=True)
ready=(bench/'verify-reload.txt').read_text().splitlines()[0]
for action in ('water-play','water-cold'):
    env=['java','-Xmx256m','-Djava.security.manager=allow','-Djava.awt.headless=true',
         '-Dfile.encoding=ISO_8859_1',f'-Duser.home={out}',f'-Djava.io.tmpdir={out}',
         '-cp',os.pathsep.join((str(out),str(api))),'TouchBench',str(jar),'480','800','0']
    if a.audio and action=='water-play':
        env[1:1]=['-Dgf3.bench.audio=true','-Dgf3.bench.foreground=true',
                  '-Dgf3.bench.pcmDirectory='+str(out/'media')]
    with (out/(action+'.log')).open('wb') as log:
        r=subprocess.run(env,cwd=out,input=f'{ready}\n{action}\nquit\n'.encode(),stdout=log,stderr=subprocess.STDOUT,timeout=100)
    chk='WATERMILL_TOUCH_OK' if action=='water-play' else 'WATERMILL_COLD_OK'
    if r.returncode or chk not in (out/(action+'.log')).read_text(encoding='latin-1'):
        raise RuntimeError(f'{action}: see {out}')
    print(chk)
