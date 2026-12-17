"""Run the recipe menu on two fresh FreeJ2ME JVMs sharing a disposable save."""
import argparse
import os
from pathlib import Path
import shutil
import subprocess


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for key in ('jar', 'api', 'out'):
        parser.add_argument(key, type=Path)
    args = parser.parse_args()
    jar, api, out = args.jar.resolve(), args.api.resolve(), args.out.resolve()
    here = Path(__file__).resolve().parent
    bench = here.parent / 'emulator'
    out.mkdir(parents=True)
    shutil.copytree(bench / 'fixtures/level3/rms', out / 'rms')
    harness = out / 'TouchBench.java'
    harness.write_text((bench / 'TouchBench.java').read_text().replace(
        'case "quit":', 'case "recipes": WatermillRecipesProbe.play();break;\n'
                       'case "reload-recipes": WatermillRecipesProbe.reload();break;\ncase "quit":'))
    sources = [harness, here / 'WatermillGameplay.java', here / 'WatermillRecipesProbe.java',
               here / 'TextileSalesProbe.java',
               here.parent / 'catalog/MarketProbe.java']
    subprocess.run(['javac', '--release', '17', '-cp', str(api), '-d', str(out),
                    *map(str, sources)], check=True)
    ready = (bench / 'verify-reload.txt').read_text().splitlines()[0]
    launch = ['java', '-Xmx256m', '-Djava.security.manager=allow', '-Djava.awt.headless=true',
              '-Dfile.encoding=ISO_8859_1', f'-Duser.home={out}', f'-Djava.io.tmpdir={out}',
              '-cp', os.pathsep.join((str(out), str(api))), 'TouchBench', str(jar), '480', '800', '0']
    for command in ('recipes', 'reload-recipes'):
        path = out / (command + '.log')
        with path.open('wb') as log:
            run = subprocess.run(launch, cwd=out, input=f'{ready}\n{command}\nquit\n'.encode(),
                                 stdout=log, stderr=subprocess.STDOUT, timeout=100)
        marker = 'WATERMILL_' + command.replace('-', '_').upper() + '_OK'
        if run.returncode or marker not in path.read_text(encoding='latin1'):
            raise RuntimeError(f'{command} failed, see {path}')
        print(marker)


if __name__ == '__main__':
    main()
