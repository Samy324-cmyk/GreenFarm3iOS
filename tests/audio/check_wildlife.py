"""Trigger the next APK-origin flyover and canid calls under real MMAPI load."""
import argparse
from hashlib import sha256
import io
import json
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
    parser.add_argument('--pond',action='store_true',help='Play an actual pond cast under the same load')
    args = parser.parse_args()
    game, api, profile = (getattr(args, n).resolve() for n in ('game', 'emulator', 'profile'))
    profile.mkdir(parents=True, exist_ok=False)
    bench = TESTS/'emulator'
    source = (bench/'TouchBench.java').read_text(encoding='utf-8')
    source = source.replace('ImageIO.setUseCache(false);', 'CaptureAudio.install(); ImageIO.setUseCache(false);')
    source = source.replace('Mobile.config.sysSettings.put("sound", "off");',
                            'Mobile.config.sysSettings.put("sound", "on");')
    source = source.replace('case "quit":',
                            'case "wildlife":WildlifeProbe.run(t[1]);break;\n'
                            'case "pond":WildlifeProbe.pond();break;\ncase "quit":')
    (profile/'TouchBench.java').write_text(source, encoding='utf-8')
    service = profile/'META-INF/services/javax.sound.sampled.spi.MixerProvider'
    service.parent.mkdir(parents=True)
    service.write_text('CaptureAudio\n', encoding='ascii')
    subprocess.run(['javac','--release','8','-Xlint:-options','-cp',str(api),'-d',str(profile),
                    str(profile/'TouchBench.java'),str(HERE/'CaptureAudio.java'),
                    str(HERE/'WildlifeProbe.java'),str(TESTS/'catalog/PondProbe.java'),
                    str(TESTS/'catalog/MarketProbe.java')], check=True)
    shutil.copytree(bench/'fixtures/level3/rms',profile/'rms')
    ready = '\n'.join((bench/'verify-reload.txt').read_text().splitlines()[:5])+'\n'
    if args.pond:
        script = ready+'pond\nquit\n'
    else:
        script = ready+'wildlife prepare\nshot granja\nwildlife duck\nwait 2500\n'
        script += 'wildlife airborne\nwait 1200\nwildlife fox\nwait 2500\nwildlife wolf\nwait 3500\nwildlife mute\nwait 1500\nquit\n'
    cmd=['java','-Xmx256m','-Djava.security.manager=allow','-Djava.awt.headless=true',
         '-Dfile.encoding=ISO_8859_1',f'-Duser.home={profile}',f'-Djava.io.tmpdir={profile}',
         '-cp',os.pathsep.join((str(profile),str(api))),'TouchBench',str(game),'480','800','0']
    with (profile/'run.log').open('wb') as stream:
        result=subprocess.run(cmd,cwd=profile,input=script.encode('ascii'),
                              stdout=stream,stderr=subprocess.STDOUT,timeout=115)
    txt=(profile/'run.log').read_text(encoding='latin1')
    if result.returncode or 'AUDIO_CAPTURE selected' not in txt:
        raise RuntimeError(f'Game probe failed: {profile}/run.log')
    hashes={}
    with zipfile.ZipFile(game) as jar:
        for index,cue in enumerate(read_audio_bank(jar)):
            if cue[1:5]==b'RIFF':
                with wave.open(io.BytesIO(cue[1:])) as wav:
                    pcm=wav.readframes(wav.getnframes())
                    hashes.setdefault(sha256(pcm).hexdigest(), []).append(index)
    if args.pond:
        stages=re.split(r'^WILDLIFE_POND_(\d) voices=(\d+)\s*$',txt,flags=re.M)
        evidence={}
        for number,count,chunk in zip(stages[1::3],stages[2::3],stages[3::3]):
            number=int(number)
            if count!='5':
                raise AssertionError((number,count))
            mixes=[[hashes.get(h,[]) for h in mix.split()]
                   for mix in re.findall(r'^PCM_MIX (.*)$',chunk,re.M)]
            evidence[number]=mixes
            # The first three seeded ripples award coins in the native game.
            # Verify the exact catch PCM began while five cattle clips remained active.
            if number<3 and not any(any(46 in slots for slots in mix) and
                    sum(any(s in slots for s in range(15,20)) for slots in mix)==5
                    for mix in mixes):
                raise AssertionError(('Pond treasure PCM missing under load',number,mixes))
        if list(evidence)!=list(range(5)) or 'POND_AUDIO_REWARD_OK' not in txt:
            raise AssertionError('Native cast did not award all three prizes')
        if not any(any(38 in slots for slots in mix) for mix in evidence[4]):
            raise AssertionError('The final pond treasure reveal was silent')
        (profile/'pond-audio.json').write_text(json.dumps(evidence,indent=2)+'\n',encoding='utf-8')
        print('POND_TREASURE_PCM_OK source=45 catches=3 loadedVoices=5 finalSource=37')
        return
    plan={'DUCK':30,'AIRBORNE':22,'FOX':121,'WOLF':123,'MUTE':None}
    evidence=re.split(r'^WILDLIFE_(DUCK|AIRBORNE|FOX|WOLF|MUTE) voices=(\d+)\s*$',txt, flags=re.M)
    report={}
    for stage, count, chunk in zip(evidence[1::3],evidence[2::3],evidence[3::3]):
        starts=[hashes.get(h,[]) for h in re.findall(r'^PCM_START (\w+) ',chunk,re.M)]
        expected=plan[stage]
        if stage=='MUTE':
            # The effects and music toggles are independent.
            assert count=='0' and not any(s>=15 for slots in starts for s in slots), (stage, starts, count)
        else:
            channel={'DUCK':8,'AIRBORNE':12,'FOX':10,'WOLF':10}[stage]
            assert count=='5' and any(expected in slots for slots in starts), (stage, starts, count)
            assert f'WILDLIFE_CHANNEL {channel}' in chunk, (stage, channel)
            if stage=='WOLF':
                assert f'WILDLIFE_STOP channel={channel}' in chunk
            if stage=='AIRBORNE':
                assert sum(22 in slots for slots in starts)==1, starts
                assert 'WILDLIFE_OVERLAP channels=8,12' in chunk, chunk
        report[stage]={'voiceCountBeforeEvent':int(count),'playedSlots':starts}
    assert list(report)==list(plan), report
    (profile/'wildlife.json').write_text(json.dumps(report,indent=2)+'\n',encoding='utf-8')
    print('WILDLIFE_PCM_OK slots=30,22,121,123 livestockVoices=5 effectsMuted=true')


if __name__=='__main__':
    main()
