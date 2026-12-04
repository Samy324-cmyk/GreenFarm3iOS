"""Hear the restored watermill through actual FreeJ2ME construction and recipe touches."""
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

HERE=Path(__file__).resolve().parent
TESTS=HERE.parent


def check(game,api,out):
    out.mkdir(parents=True,exist_ok=False)
    bench=TESTS/'emulator'
    shutil.copytree(bench/'fixtures/level3/rms',out/'rms')
    service=out/'META-INF/services/javax.sound.sampled.spi.MixerProvider'
    service.parent.mkdir(parents=True)
    service.write_text('CaptureAudio\n','ascii')
    bench_text=(bench/'TouchBench.java').read_text('utf8')
    bench_text=bench_text.replace('ImageIO.setUseCache(false);','CaptureAudio.install(); ImageIO.setUseCache(false);')
    bench_text=bench_text.replace('Mobile.config.sysSettings.put("sound", "off");',
                                  'Mobile.config.sysSettings.put("sound", "on");')
    bench_text=bench_text.replace('case "quit":','case "water-play":WatermillGameplay.run();break;\ncase "quit":')
    (out/'TouchBench.java').write_text(bench_text,'utf8')
    capture=(HERE/'CaptureAudio.java').read_text('utf8').replace(
        'if(ending!=null)ending.cancel(false);',
        'if(running && hash!=null)System.out.println("PCM_STOP "+hash);\n'
        '                if(ending!=null)ending.cancel(false);')
    (out/'CaptureAudio.java').write_text(capture,'utf8')
    probe=(TESTS/'watermill/WatermillGameplay.java').read_text('utf8')
    probe,count=re.subn(r'static void recipeAction\(\)throws Exception\{[^}]+\}',
        'static void recipeAction()throws Exception{tap(479-i(helper,null,"WORK_Y")-i(helper,null,"BUTTON_H")/2,'
        'i(helper,null,"WORK_X")+i(helper,null,"BUTTON_W")/2);}',probe)
    if count!=1:
        raise AssertionError('Watermill action rectangle changed')
    probe,count=re.subn(r'(static void selectRecipe\(\)throws Exception\{\s*)tap\([^;]+;',
        r'\1tap(479-i(helper,null,"RECIPE_Y")-i(helper,null,"RECIPE_H")/2,'
        r'i(helper,null,"RECIPE_X")+i(helper,null,"RECIPE_W")/2);',probe)
    if count!=1:
        raise AssertionError('Watermill recipe rectangle changed')
    # This is an audio probe, not the separate trailer's video recorder.
    probe=probe.replace('static final int FPS=24;','static final int FPS=2;')
    anchor='            marker("FAST_FORWARD");'
    if probe.count(anchor)!=1:
        raise AssertionError('Watermill gameplay script changed')
    probe=probe.replace(anchor,'''            // Real recipe panel close and re-open while the batch persists.
            System.out.println("MILL_AUDIO_TEST_LEAVE");
            recipeClose();
            Thread.sleep(1900L);
            System.out.println("MILL_AUDIO_TEST_REOPEN");
            openRecipe();
            Thread.sleep(2000L);
            System.out.println("MILL_AUDIO_TEST_MUTE");
            synchronized(lock){vf(game,"S",boolean.class).setBoolean(null,false);}
            Thread.sleep(1900L);
            System.out.println("MILL_AUDIO_TEST_UNMUTE");
            synchronized(lock){vf(game,"S",boolean.class).setBoolean(null,true);}
            Thread.sleep(1900L);
'''+anchor)
    probe=probe.replace('            Thread.sleep(1150);marker("HARVEST");',
                        '            Thread.sleep(1950);\n            System.out.println("MILL_AUDIO_TEST_COLLECT");\n            marker("HARVEST");')
    (out/'WatermillGameplay.java').write_text(probe,'utf8')
    subprocess.run(['javac','--release','17','-cp',str(api),'-d',str(out),str(out/'TouchBench.java'),
                    str(out/'CaptureAudio.java'),str(out/'WatermillGameplay.java'),
                    str(TESTS/'catalog/MarketProbe.java')],check=True)
    ready=(bench/'verify-reload.txt').read_text().splitlines()[0]
    java=['java','-Xmx256m','-Djava.awt.headless=true','-Djava.security.manager=allow',
          '-Dfile.encoding=ISO_8859_1',f'-Duser.home={out}',f'-Djava.io.tmpdir={out}',
          '-cp',os.pathsep.join((str(out),str(api))),'TouchBench',str(game),'480','800','0']
    with (out/'run.log').open('wb') as log:
        proc=subprocess.run(java,cwd=out,input=(ready+'\nwater-play\nquit\n').encode(),
                            stdout=log,stderr=subprocess.STDOUT,timeout=125)
    report=(out/'run.log').read_text('latin1')
    if proc.returncode or 'WATERMILL_TOUCH_OK' not in report:
        raise AssertionError(f'Mill gameplay did not finish: {out}')
    hashes={}
    with zipfile.ZipFile(game) as jar:
        bank=read_audio_bank(jar)
        for slot in (25,89,133,134):
            with wave.open(io.BytesIO(bank[slot][1:])) as wav:
                hashes[slot]=sha256(wav.readframes(wav.getnframes())).hexdigest()
    portions=re.split(r'^MILL_AUDIO_TEST_(\w+)\s*$',report,flags=re.M)
    spans=dict(zip(portions[1::2],portions[2::2]))
    def starts(span,slot):return len(re.findall(r'^PCM_START '+hashes[slot]+r' ',span,re.M))
    def stops(span,slot):return len(re.findall(r'^PCM_STOP '+hashes[slot]+r'$',span,re.M))
    assert starts(portions[0],133)>=1, 'No grinding PCM after starting with real recipe touch'
    assert any(hashes[25] in mix.split() and hashes[133] in mix.split()
               for mix in re.findall(r'^PCM_MIX (.*)$',report,re.M)), 'Grinding stopped the farm ambience'
    for step in ('LEAVE','MUTE'):
        assert not starts(spans[step],133) and stops(spans[step],133), (step,'grinding not stopped')
    for step in ('REOPEN','UNMUTE'):
        assert starts(spans[step],133)>=1,(step,'grinding did not start')
    assert starts(spans['UNMUTE'],89)==1,'Native ready cue missing, repeated, or played at the wrong moment'
    assert starts(spans['COLLECT'],134)==1,'Native collection PCM did not play exactly once'
    print('WATERMILL_AUDIO_PCM_OK originalSources=80,36,81 leavingStops=true muteStops=true unmuteResumes=true')


if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__)
    for key in ('jar','emulator','out'):p.add_argument(key,type=Path)
    args=p.parse_args()
    check(args.jar.resolve(),args.emulator.resolve(),args.out.resolve())
