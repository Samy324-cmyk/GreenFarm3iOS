"""Keep the normal stand's pricing, customer generation and payouts for textiles."""
from pathlib import Path
import subprocess
import tempfile

from tools.timing.classfile import ClassFile, code_parts, convert_helper, pack_code, u2


def patch_textile_orders(data):
    # Replace only the three-byte level lookups in the product candidate
    # filters. Existing orders and inventory sales bypass these filters.
    sites = {'a(ILh;)V': (323,), 'b()Z': (614, 1595), 'aA(I)V': (48,)}
    game = ClassFile(data)
    level = b'\xb8' + u2(game.ref('GF3TextileOrders', 'level', '([I)I'))
    for _, name, desc, attrs in game.methods:
        key = game.string(name) + game.string(desc)
        if key not in sites:
            continue
        for i, (tag, body) in enumerate(attrs):
            if game.string(tag) != 'Code':
                continue
            header, code, exceptions, extra = code_parts(body)
            for pc in sites.pop(key):
                if code[pc-1:pc+3] != b'\x32\x10\x0b\x2e':
                    raise ValueError(f'Unknown product filter {key}+{pc}')
                code = code[:pc] + level + code[pc+3:]
            attrs[i] = tag, pack_code(header, code, exceptions, extra)
    if sites:
        raise ValueError(f'Missing product filters: {sites}')
    src = Path(__file__).resolve().parents[2] / 'src/expansion'
    with tempfile.TemporaryDirectory() as tmp:
        stub = Path(tmp) / 'GF3Watermill.java'
        stub.write_text('class GF3Watermill {static int stage(){return 0;}}', encoding='ascii')
        subprocess.run(['javac', '--release', '8', '-g:none', '-Xlint:-options', '-d', tmp,
                        str(stub), str(src / 'GF3WatermillState.java'),
                        str(src / 'GF3TextileOrders.java')], check=True)
        helper = convert_helper((Path(tmp) / 'GF3TextileOrders.class').read_bytes())
    return {'a.class': game.bytes(), 'GF3TextileOrders.class': helper}
