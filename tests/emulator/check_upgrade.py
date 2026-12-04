"""Check an existing game's RMS through a same-name JAR update and a cold restart."""
import argparse
import hashlib
import json
import os
import shutil
import subprocess
from pathlib import Path
from zipfile import ZipFile

HERE = Path(__file__).resolve().parent
IDENTITY = ('MIDlet-Name', 'MIDlet-Vendor', 'MIDlet-1', 'MIDlet-Version',
            'MicroEdition-Profile', 'MicroEdition-Configuration')


def manifest(jar):
    with ZipFile(jar) as z:
        fields = dict(line.split(': ', 1) for line in z.read(
            'META-INF/MANIFEST.MF').decode('utf-8').splitlines() if ': ' in line)
    return {k: fields[k] for k in IDENTITY}


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def main():
    p = argparse.ArgumentParser(description=__doc__)
    for name in ('previous', 'candidate', 'api', 'out'):
        p.add_argument(name, type=Path)
    p.add_argument('--profile', type=Path, default=HERE/'fixtures/level3')
    p.add_argument('--level43', action='store_true')
    args = p.parse_args()
    old, new, api = [p.resolve(strict=True) for p in (args.previous, args.candidate, args.api)]
    if manifest(old) != manifest(new):
        raise AssertionError('MIDlet suite identity changed')
    out = args.out.resolve()
    out.mkdir(parents=True, exist_ok=False)
    data = args.profile.resolve(strict=True)/'rms'
    original = {str(f.relative_to(data)): digest(f) for f in data.rglob('*') if f.is_file()}
    shutil.copytree(data, out/'rms')
    driver = out/'TouchBench.java'
    source = (HERE/'TouchBench.java').read_text(encoding='utf-8')
    assert source.count('case "quit":') == 1
    driver.write_text(source.replace('case "quit":', '''case "upgrade": UpgradeProbe.run(false);break;
            case "seed43": UpgradeProbe.run(true);break;
            case "quit":'''), encoding='utf-8')
    subprocess.run(['javac','--release','17','-cp',str(api),'-d',str(out),str(driver),
                    str(HERE/'UpgradeProbe.java'),str(HERE.parent/'catalog/MarketProbe.java')], check=True)
    jar = out/'GreenFarm3-MX.jar'
    ready = (HERE/'verify-reload.txt').read_text(encoding='utf-8').splitlines()[0]
    cmd = ['java','-Djava.security.manager=allow','-Djava.awt.headless=true',
           '-Dfile.encoding=ISO_8859_1',f'-Duser.home={out}',f'-Djava.io.tmpdir={out}',
           '-cp',os.pathsep.join([str(out),str(api)]),'TouchBench',str(jar),'480','800','0']

    def run(label, commands):
        log = out/f'{label}.log'
        with log.open('wb') as fp:
            result = subprocess.run(cmd, cwd=out, stdout=fp, stderr=subprocess.STDOUT,
                input=(ready+'\n'+commands+'\nquit\n').encode('ascii'), timeout=75)
        if result.returncode:
            raise RuntimeError(f'{label} failed; see {log}')
        return log.read_text(encoding='latin1').splitlines()

    shutil.copyfile(old, jar)
    if args.level43:
        if 'UPGRADE_SEEDED' not in run('seed-old', 'seed43\nclose\nwait 650'):
            raise AssertionError('Old binary did not save the test profile')
    before = [s for s in run('old', 'upgrade\nclose\nwait 650') if s.startswith('UPGRADE ')]
    if len(before)!=8 or args.level43 and ('level=43' not in before[0] or
            any(obj not in before[-3] for obj in ('52:3022','52:3012','50:1010','50:1011')) or
            'Sol' not in before[-2] or before[-1]!='UPGRADE dogXP=48'):
        raise AssertionError(f'Unexpected reference snapshot: {before}')
    shutil.copyfile(new, jar)  # Deliberately overwrite only the TEST JAR, not any RMS.
    for label in ('new', 'new-cold-reopen'):
        after = [s for s in run(label, 'upgrade\nclose\nwait 650') if s.startswith('UPGRADE ')]
        if before != after:
            changes=[(a,b) for a,b in zip(before,after) if a!=b]
            raise AssertionError(f'{label} does not preserve the reference profile: {changes}')
    assert original == {str(f.relative_to(data)): digest(f) for f in data.rglob('*') if f.is_file()}
    report = dict(identity=manifest(new), previousSHA256=digest(old), candidateSHA256=digest(new),
                  preparedOldProfile=args.level43, checked=before, coldReopen=True)
    (out/'upgrade.json').write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    print('UPGRADE_OK', before[0], before[-1])

if __name__ == '__main__':
    main()
