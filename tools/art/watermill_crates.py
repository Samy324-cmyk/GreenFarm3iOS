"""Use the exact original type-22 search crate sheet from both game inputs."""
from hashlib import sha256
from tools.sprites import android_modules, geometry, midp_modules, shards


def _original(archive, bank):
    return [block for part in shards(archive, bank).values() for block in part][144]


def _module_pixels(decoded):
    _, _, palette, blocks = decoded
    # Palette indices differ across the original APK and MIDP. Compare the
    # actual RGB pixels, including the magenta transparency key, instead.
    return [b''.join(palette[3*i:3*i+3] for i in module) for module in blocks]


def search_crate_sheet(jar, apk):
    midp = _original(jar, '5')
    android = _original(apk, 'assets/800x480/9')
    if len(midp) != 54696 or sha256(midp).hexdigest() != '9f95caa65f1ce1ad9efef2211427e0b2368cb9afbaaf4b3760e247f6880c4d39':
        raise ValueError('Original type-22 search crate missing from MIDP sheet 144')
    signatures = [geometry(cue) for cue in (midp, android)]
    (layout, _, reader, flags, _), (other, xy, apk_reader, _, extra) = signatures
    if layout != other or layout[-2] != ((1,4,0,0,0),(2,4,0,0,0),(3,4,0,0,0),(4,4,0,0,0)):
        raise ValueError('Search crate frame/animation layout mismatch')
    if _module_pixels(midp_modules(layout, reader, flags)) != _module_pixels(android_modules(other, xy, apk_reader, extra)):
        raise ValueError('Original MIDP crate pixels differ from the APK')
    return midp
