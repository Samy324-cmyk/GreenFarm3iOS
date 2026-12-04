"""Cut a wheat crop by touching the tutorial, then verify the item lands with APK PCM under livestock load."""
import argparse
from hashlib import sha256
import io
import os
from pathlib import Path
import re
import subprocess
import wave
import zipfile
from check_audio import read_audio_bank

HERE = Path(__file__).resolve().parent
TESTS = HERE.parent


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    for name in ('game','emulator','profile'):
        parser.add_argument(name,type=Path)
    args=parser.parse_args()
    game,api,profile=(getattr(args,n).resolve() for n in ('game','emulator','profile'))
    profile.mkdir(parents=True,exist_ok=False)
    bench=TESTS/'emulator'
    source=(bench/'TouchBench.java').read_text('utf8')
    source=source.replace('ImageIO.setUseCache(false);','CaptureAudio.install(); ImageIO.setUseCache(false);')
    source=source.replace('Mobile.config.sysSettings.put("sound", "off");',
                          'Mobile.config.sysSettings.put("sound", "on");')
    source=source.replace('case "quit":','case "harvest":HarvestProbe.run(t[1]);break;\ncase "quit":')
    (profile/'TouchBench.java').write_text(source,'utf8')
    service=profile/'META-INF/services/javax.sound.sampled.spi.MixerProvider'
    service.parent.mkdir(parents=True)
    service.write_text('CaptureAudio\n','ascii')
    subprocess.run(['javac','--release','8','-Xlint:-options','-cp',str(api),'-d',str(profile),
                    str(profile/'TouchBench.java'),str(HERE/'CaptureAudio.java'),
                    str(HERE/'HarvestProbe.java'),str(TESTS/'catalog/MarketProbe.java')],check=True)
    first=(bench/'verify-harvest.txt').read_text('utf8').split('touch 264 414',1)[0]
    script=first+'harvest before\ntouch 264 414\nwait 60\nharvest load\nshot payout\nharvest landed\nharvest collected\nquit\n'
    cmd=['java','-Xmx256m','-Djava.security.manager=allow','-Djava.awt.headless=true',
         '-Dfile.encoding=ISO_8859_1',f'-Duser.home={profile}',f'-Djava.io.tmpdir={profile}',
         '-cp',os.pathsep.join((str(profile),str(api))),'TouchBench',str(game),'480','800','0']
    logfile=profile/'run.log'
    with logfile.open('wb') as log:
        result=subprocess.run(cmd,cwd=profile,input=script.encode('ascii'),stdout=log,
                              stderr=subprocess.STDOUT,timeout=100)
    evidence=logfile.read_text('latin1')
    if result.returncode or 'HARVEST_PAYOUT_COLLECTED' not in evidence:
        raise AssertionError(f'No native harvest landing: {logfile}')
    hashes={}
    with zipfile.ZipFile(game) as jar:
        for index,cue in enumerate(read_audio_bank(jar)):
            if cue[1:5]==b'RIFF':
                with wave.open(io.BytesIO(cue[1:])) as wav:
                    hashes.setdefault(sha256(wav.readframes(wav.getnframes())).hexdigest(),[]).append(index)
    mixes=[[hashes.get(h,[]) for h in mix.split()]
           for mix in re.findall(r'^PCM_MIX (.*)$',evidence.split('HARVEST_PAYOUT_STARTED',1)[1],re.M)]
    if not any(any(38 in slots for slots in mix) and
               sum(any(s in slots for s in range(15,20)) for slots in mix)==5 for mix in mixes):
        raise AssertionError(f'Physical crop yield landed silently under load: {mixes}')
    print('HARVEST_COLLECTIBLE_PCM_OK apkSource=37 crop=wheat livestockVoices=5')


if __name__=='__main__':
    main()
