"""Verify cue PCM from the game's dialog, level-up and quest-claim entry points."""
import argparse
from hashlib import sha256
import io
import os
from pathlib import Path
import re
import shutil
import subprocess
import wave
import zipfile
from check_audio import read_audio_bank

HERE = Path(__file__).resolve().parent
TESTS = HERE.parent


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ('game', 'emulator', 'profile'):
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    game, api, profile = (getattr(args, n).resolve() for n in ('game', 'emulator', 'profile'))
    profile.mkdir(parents=True, exist_ok=False)
    bench = TESTS/'emulator'
    source = (bench/'TouchBench.java').read_text(encoding='utf-8')
    source = source.replace('ImageIO.setUseCache(false);', 'CaptureAudio.install(); ImageIO.setUseCache(false);')
    source = source.replace('Mobile.config.sysSettings.put("sound", "off");',
                            'Mobile.config.sysSettings.put("sound", "on");')
    source = source.replace('case "quit":', '''case "stamp": System.out.println("STORY_"+t[1]);break;
            case "home":HomeProbe.run(t[1]);break;
            case "portrait":
                Class<?> dialogue=Class.forName("a",false,Mobile.getPlatform().loader);
                System.out.println("STORY_PORTRAIT");
                synchronized(Class.forName("GF3Presentation",false,Mobile.getPlatform().loader)){
                    MarketProbe.method(dialogue,"a",void.class,String.class,String.class,int.class,int.class)
                        .invoke(null,"Granja","Mensaje de prueba",7,0);
                }
                break;
            case "level":
                Class<?> game=Class.forName("a",false,Mobile.getPlatform().loader);
                java.lang.reflect.Method level=MarketProbe.method(game,"f",int.class);
                int before=(Integer)level.invoke(null);
                System.out.println("STORY_LEVEL");
                synchronized(Class.forName("GF3Presentation",false,Mobile.getPlatform().loader)){
                    MarketProbe.method(game,"gi",void.class).invoke(null);
                    if((Integer)level.invoke(null)!=before+1)throw new AssertionError("Native level-up did not advance");
                }
                break;
            case "quit":''')
    (profile/'TouchBench.java').write_text(source, encoding='utf-8')
    service = profile/'META-INF/services/javax.sound.sampled.spi.MixerProvider'
    service.parent.mkdir(parents=True)
    service.write_text('CaptureAudio\n', encoding='ascii')
    subprocess.run(['javac','--release','8','-Xlint:-options','-cp',str(api),'-d',str(profile),
                    str(profile/'TouchBench.java'),str(HERE/'CaptureAudio.java'),
                    str(TESTS/'neighbor/HomeProbe.java'),str(TESTS/'neighbor/NeighborProbe.java'),
                    str(TESTS/'catalog/MarketProbe.java'),str(TESTS/'catalog/SceneCacheProbe.java')], check=True)
    ready = (bench/'verify-reload.txt').read_text().splitlines()[0]+'\n'
    first = (bench/'verify-harvest.txt').read_text()
    first = 'stamp INTRO\n' + first.split('measure')[0]+'wait 1400\nquit\n'
    stages = {
        'intro': (False, first),
        'portrait': (True, ready+'portrait\nwait 1800\nquit\n'),
        'level': (True, ready+'wait 1000\nlevel\nwait 1900\nquit\n'),
        'claim': (True, ready+'home adopt\nhome shelf\nwait 400\nhome select\nhome place\n'
                   +(TESTS/'neighbor/adoption.txt').read_text().replace('home claim\n','stamp CLAIM\nhome claim\nwait 1000\n'))
    }
    hashes={}
    with zipfile.ZipFile(game) as jar:
        for index, cue in enumerate(read_audio_bank(jar)):
            if cue[1:5] == b'RIFF':
                with wave.open(io.BytesIO(cue[1:])) as wav:
                    pcm = wav.readframes(wav.getnframes())
                    hashes.setdefault(sha256(pcm).hexdigest(), []).append(index)
    for mode,(save,script) in stages.items():
        run=profile/mode;run.mkdir()
        if save: shutil.copytree(bench/'fixtures/level3/rms',run/'rms')
        cmd=['java','-Xmx256m','-Djava.security.manager=allow','-Djava.awt.headless=true',
             '-Dfile.encoding=ISO_8859_1',f'-Duser.home={run}',f'-Djava.io.tmpdir={run}',
             '-cp',os.pathsep.join((str(profile),str(api))),'TouchBench',str(game),'480','800','0']
        log=run/'run.log'
        with log.open('wb') as stream:
            result=subprocess.run(cmd,cwd=run,input=script.encode('ascii'),stdout=stream,
                                  stderr=subprocess.STDOUT,timeout=105)
        txt=log.read_text(encoding='latin1')
        if result.returncode or 'AUDIO_CAPTURE selected' not in txt:
            raise RuntimeError(f'{mode} game route failed: {log}')
        evidence = txt.split('STORY_'+mode.upper(),1)[1]
        starts = [hashes.get(h,[]) for h in re.findall(r'^PCM_START (\w+) ', evidence, re.M)]
        flat = {s for matches in starts for s in matches}
        expected = {'intro': {138}, 'portrait': {60}, 'level': {34}, 'claim': {57}}[mode]
        if not expected <= flat or (mode=='claim' and 'HOME_REWARD_CLAIMED' not in evidence):
            raise AssertionError(f'{mode}: expected {expected}; heard {starts}; see {log}')
        print(f'STORY_{mode.upper()}_OK slots={sorted(flat)}', flush=True)


if __name__ == '__main__':
    main()
