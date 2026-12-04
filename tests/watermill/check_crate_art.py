"""Test pixel-exact original search crate animation on the JAR farm renderer."""
import argparse
import os
from pathlib import Path
import shutil
import subprocess
import sys
from zipfile import ZipFile

HERE=Path(__file__).resolve().parent
ROOT=HERE.parents[1]
sys.path.insert(0,str(ROOT))
from tools.art.watermill_crates import search_crate_sheet


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    for name in ('game','emulator','profile'):
        parser.add_argument(name,type=Path)
    args=parser.parse_args()
    game, api, profile=(getattr(args,name).resolve() for name in ('game','emulator','profile'))
    profile.mkdir(parents=True,exist_ok=False)
    with (ZipFile(ROOT/'inputs/green_farm_3_480x800_192541.jar') as midp,
          ZipFile(ROOT/'assets/provenance/original.apk') as apk, ZipFile(game) as jar):
        native=search_crate_sheet(midp,apk)
        assert jar.read('gf3-watermill-crate.aspr')==native
        (profile/'source-search-crate.aspr').write_bytes(native)
    bench=ROOT/'tests/emulator'
    shutil.copytree(bench/'fixtures/level3/rms',profile/'rms')
    driver=profile/'TouchBench.java'
    driver.write_text((bench/'TouchBench.java').read_text().replace(
        'case "quit":', 'case "crateart": CrateArtProbe.run(); break;\ncase "quit":'))
    subprocess.run(['javac','--release','8','-Xlint:-options','-cp',str(api),'-d',str(profile),
                    str(driver),str(HERE/'CrateArtProbe.java'),
                    str(ROOT/'tests/catalog/MarketProbe.java')],check=True)
    cmd=['java','-Xmx256m','-Djava.awt.headless=true','-Djava.security.manager=allow',
         '-Dfile.encoding=ISO_8859_1',f'-Duser.home={profile}',f'-Djava.io.tmpdir={profile}',
         '-cp',os.pathsep.join((str(profile),str(api))),'TouchBench',str(game),'480','800','0']
    ready=(bench/'verify-reload.txt').read_text().splitlines()[0]
    log=profile/'run.log'
    with log.open('wb') as output:
        process=subprocess.run(cmd,cwd=profile,input=(ready+'\ncrateart\nquit\n').encode('ascii'),
                               stdout=output,stderr=subprocess.STDOUT,timeout=75)
    text=log.read_text(encoding='latin1')
    if process.returncode or 'SEARCH_CRATE_PIXELS_OK' not in text:
        raise RuntimeError(f'Original crate did not render; see {log}')
    print(next(line for line in text.splitlines() if 'SEARCH_CRATE_PIXELS_OK' in line))


if __name__=='__main__':
    main()
