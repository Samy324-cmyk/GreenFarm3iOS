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
    parser.add_argument('--tutorials', action='store_true', help='Capture dog, honey and Harold tutorial sounds')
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
            case "honey":HoneyProbe.run(t[1]);break;
            case "lesson":LessonProbe.run(t[1]);break;
            case "neighbor":NeighborProbe.run(t[1]);break;
            case "musicSetup": {
                ClassLoader loader=Mobile.getPlatform().loader;
                Class<?> engine=Class.forName("a",true,loader);
                Class<?> music=Class.forName("GF3FarmAudio",true,loader);
                Class<?> mixer=Class.forName("k",true,loader);
                synchronized(Class.forName("GF3Presentation",false,loader)) {
                    // Arrange the normal pause between farm tracks. Do not
                    // stop voices, the ambient loop or any tutorial actor.
                    MarketProbe.method(mixer,"a",void.class,int.class,boolean.class).invoke(null,1,true);
                    Thread.sleep(200);
                    MarketProbe.variable(music,"musicStarted",long.class).setLong(null,System.currentTimeMillis()-1000L);
                    MarketProbe.variable(engine,"T",boolean.class).setBoolean(null,!t[1].equals("mute"));
                    if(t[1].equals("busy")){
                        MarketProbe.method(music,"music",void.class,int.class,boolean.class).invoke(null,6,false);
                        Thread.sleep(350);
                        MarketProbe.method(engine,"dU",void.class).invoke(null);
                        MarketProbe.method(engine,"dU",void.class).invoke(null);
                        Thread.sleep(200);
                        if(!(Boolean)MarketProbe.method(mixer,"b",boolean.class,int.class).invoke(null,1))
                            throw new AssertionError("Effects toggle stopped the farm song");
                    }
                }
                break;
            }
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
                    str(TESTS/'pets/LessonProbe.java'),
                    str(TESTS/'neighbor/HomeProbe.java'),str(TESTS/'neighbor/NeighborProbe.java'),str(TESTS/'neighbor/HoneyProbe.java'),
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
    if args.tutorials:
        honey=(bench/'verify-extractor.txt').read_text().splitlines()[0]+'\nhoney seed\nwait 1600\n'
        stages={
            'dog': (True, ready+'musicSetup idle\nstamp DOG\nhome adopt\nwait 1500\nquit\n'),
            'honey': (True, honey+'musicSetup idle\nstamp HONEY\nhoney accept-from-journal\nwait 700\nquit\n'),
            'busy': (True, honey+'stamp BUSY\nmusicSetup busy\nstamp JOURNAL_READY\nhoney accept-from-journal\nwait 700\nquit\n'),
            'mute': (True, ready+'musicSetup mute\nstamp MUTE\nhome adopt\nwait 1500\nquit\n'),
            'house': (True, ready+'lesson seed\nmusicSetup idle\nstamp HOUSE\nlesson house\nquit\n'),
            'harold': (True, ready+'neighbor seed\nneighbor mail\nmusicSetup idle\nstamp HAROLD\nneighbor harold\nwait 1000\nquit\n'),
        }
    hashes={}
    with zipfile.ZipFile(game) as jar:
        for index, cue in enumerate(read_audio_bank(jar)):
            if cue[1:5] == b'RIFF':
                with wave.open(io.BytesIO(cue[1:])) as wav:
                    pcm = wav.readframes(wav.getnframes())
                    hashes.setdefault(sha256(pcm).hexdigest(), []).append(index)
    def pcm_starts(events):
        return [hashes.get(h,[]) for h in re.findall(r'^PCM_START (\w+) ', events, re.M)]

    for mode,(save,script) in stages.items():
        run=profile/mode;run.mkdir()
        seed='level15' if mode in ('honey','busy') else 'level3'
        if save: shutil.copytree(bench/'fixtures'/seed/'rms',run/'rms')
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
        starts = pcm_starts(evidence)
        flat = {s for matches in starts for s in matches}
        if args.tutorials:
            heard=[slot for group in starts for slot in group if slot<15 or slot in (139,140)]
            expected={'dog':[140],'honey':[140],'busy':[6],'mute':[],'house':[],'harold':[139]}[mode]
            # The MMAPI mixer drains channel 1 before the effects channels
            # in one update. Compare events on each side of the physical tap,
            # without requiring a specific thread order within that update.
            selection=evidence
            effects={61}  # Android 60, card selection
            if mode in ('dog','mute'):
                marker='HOME_JOURNAL_TAP_OK id=9297'
                before,sep,selection=evidence.partition('HOME_JOURNAL_TAP_START')
                pending=pcm_starts(before)
                if not sep or sum(42 in group for group in pending)!=1 or any(140 in group for group in pending):
                    raise AssertionError(f'{mode}: expected one announcement and no theme before the tap: {pending}; see {log}')
                if not {121,138}<=flat:
                    raise AssertionError(f'{mode}: missing fox or first dialogue after adoption: {flat}; see {log}')
            elif mode=='house':
                marker='LESSON_JOURNAL_OK id=9299'
            elif mode=='harold':
                marker='HAROLD_VISIT_OK'
                effects={53,121}  # Android 52 (visit) and 69 (fox)
            else:
                marker='HONEY_JOURNAL_TAP_OK id=9304'
                if 138 not in flat:
                    raise AssertionError(f'{mode}: missing first honey dialogue: {flat}; see {log}')
                if mode=='busy':
                    # Re-enabling sound also plays 60. Do not count it as the card tap.
                    selection=evidence.partition('STORY_JOURNAL_READY')[2]
            actual={slot for group in pcm_starts(selection.partition(marker)[0]) for slot in group}
            if heard!=expected or marker not in evidence:
                raise AssertionError(f'{mode}: expected music {expected}; heard {heard}; see {log}')
            if not effects<=actual:
                raise AssertionError(f'{mode}: expected effects {effects}; heard {actual}; see {log}')
            print(f'STORY_{mode.upper()}_OK music={heard} effects={sorted(effects)}',flush=True)
            continue
        expected = {'intro': {138}, 'portrait': {60}, 'level': {34}, 'claim': {57}}[mode]
        if not expected <= flat or (mode=='claim' and 'HOME_REWARD_CLAIMED' not in evidence):
            raise AssertionError(f'{mode}: expected {expected}; heard {starts}; see {log}')
        print(f'STORY_{mode.upper()}_OK slots={sorted(flat)}', flush=True)


if __name__ == '__main__':
    main()
