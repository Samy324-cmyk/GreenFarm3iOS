"""Check the packaged original ambience on quiet and compliant MMAPI providers."""
import argparse
import os
from pathlib import Path
import subprocess
import tempfile
import zipfile

from check_audio import read_audio_bank


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    for name in ('game', 'emulator'):
        parser.add_argument(name, type=Path)
    args = parser.parse_args()
    with tempfile.TemporaryDirectory(prefix='gf3-ambience-') as directory:
        wav = Path(directory) / 'ambience.wav'
        with zipfile.ZipFile(args.game) as jar:
            wav.write_bytes(read_audio_bank(jar)[25][1:])
            (Path(directory) / 'GF3AudioDevice.class').write_bytes(jar.read('GF3AudioDevice.class'))
        api = args.emulator.resolve()
        subprocess.run(['javac', '--release', '8', '-Xlint:-options', '-cp', str(api), '-d', directory,
                        str(Path(__file__).with_name('AmbienceProviderProbe.java'))], check=True)
        subprocess.run(['java', '-cp', os.pathsep.join((directory, str(api))), 'AmbienceProviderProbe',
                        str(wav)], check=True)


if __name__ == '__main__':
    main()
