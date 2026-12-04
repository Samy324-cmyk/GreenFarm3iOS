"""Render the new watermill at the original actor's depth without changing that map record."""
from pathlib import Path
from tools.timing.classfile import ClassFile, u2
from tools.expansion.hives import patch_code

from tools.art.watermill_crates import search_crate_sheet

def patch_watermill_world(classes, jar, apk):
    actor=ClassFile(classes['f.class'])
    original=b'\x2d\x10\x08\xb6'+u2(actor.ref('f','a','(I)Z'))
    call=b'\x2d\x10\x08\xb8'+u2(actor.ref('GF3Watermill','renderOriginal','(Lf;I)Z'))
    # In the native depth-sorted renderer, the result of the visibility bit
    # gates the full drawing phase for this actor, including static scenery.
    original_check=b'\xb6'+u2(actor.ref('f','a','(I)Z'))
    underlay=b'\xb8'+u2(actor.ref('GF3Watermill','originalUnderlay','(Lf;I)Z'))
    patch_code(actor,'b','()V',[(32,original_check,underlay),(596,original_check,underlay),(671,original,call)])
    path=Path(__file__).resolve().parents[2]/'assets/watermill'
    art={p.name:p.read_bytes() for p in path.glob('gf3-watermill-river-[01]-[01][0-9].png')}
    if len(art)!=24:raise ValueError('Missing watermill river animation')
    for size in range(2):
        name=f'gf3-watermill-work-{size}.png'
        art[name]=(path/name).read_bytes()
    art['gf3-watermill-interior.png']=(path/'gf3-watermill-interior.png').read_bytes()
    art['gf3-watermill-crate.aspr']=search_crate_sheet(jar, apk)
    return {'f.class':actor.bytes(),**art}
