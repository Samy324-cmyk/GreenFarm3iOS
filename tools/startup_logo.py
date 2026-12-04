"""Center the native Gameloft artwork in the logical 800 × 480 viewport."""
from .expansion.hives import patch_code
from .timing.classfile import ClassFile, code_parts, instruction_offsets, pack_code, u2


def center_startup_logo(data):
    game = ClassFile(data)

    def field(owner, name, descriptor):
        symbol = game.intern(b'\x0c' + u2(game.utf(name)) + u2(game.utf(descriptor)))
        return b'\xb2' + u2(game.intern(b'\x09' + u2(game.cls(owner)) + u2(symbol)))

    # The startup-only screen paints UI atlas slot 19, frame 0, at (0,0).
    # Its native canvas is 888 × 600; the visible mark bounds in that
    # canvas are x=238..657, y=165..434. Crop symmetrically around the
    # lettering and emblem rather than around the extra canvas padding.
    sprite = field('a','a','[Le;') + b'\x10\x13\x32'
    graphics = 'Ljavax/microedition/lcdui/Graphics;'
    draw = b'\xb6' + u2(game.ref('e','a','(' + graphics + 'IIII)V'))
    start = sprite + field('g','a',graphics) + b'\x03'
    stock = start + b'\x03\x03\x03' + draw
    code_name = 'gf3DrawStartupLogo'
    call = b'\xb8' + u2(game.ref('a',code_name,'()V'))
    candidates = []
    for _, name, desc, attrs in game.methods:
        if game.string(desc) != '(II)Z':
            continue
        for tag, body in attrs:
            if game.string(tag) != 'Code':
                continue
            code = code_parts(body)[1]
            candidates.extend((game.string(name), pos) for pos in instruction_offsets(code)
                              if code[pos:pos+len(stock)] == stock)
    if len(candidates) != 1:
        raise ValueError('Expected one startup logo paint')
    method, pos = candidates[0]
    patch_code(game,method,'(II)Z',[(pos,stock,call)])
    body = start + b'\x10\xd0\x10\xc4\x03' + draw + b'\xb1'  # x=-48, y=-60
    game.methods.append((0x000a,game.utf(code_name),game.utf('()V'),
        [(game.utf('Code'),pack_code(u2(6)+u2(0),body,u2(0),[]))]))
    return game.bytes()
