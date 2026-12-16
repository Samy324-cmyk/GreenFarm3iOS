"""Attach Android fence membership to native MIDP placement and idle roaming."""
from pathlib import Path
import subprocess
from tempfile import TemporaryDirectory

from .hives import patch_code
from .neighbor import expose
from ..timing.classfile import ClassFile, convert_helper, pack_code, u2


def patch_enclosures(classes):
    game, actor = ClassFile(classes['a.class']), ClassFile(classes['f.class'])
    for name, desc, alias, helper, finish in (
        ('a', '(Lf;)Z', 'gf3PenNativeCollision', 'collision', b'\xac'),
        ('a', '(Lf;)V', 'gf3PenNativeRegister', 'register', b'\xb1'),
        ('b', '(Lf;)V', 'gf3PenNativeUnregister', 'unregister', b'\xb1'),
    ):
        index, = [i for i, (_, n, d, _) in enumerate(game.methods)
                  if (game.string(n), game.string(d)) == (name, desc)]
        flags,n,d,attrs=game.methods[index]
        game.methods[index]=flags&~2,game.utf(alias),d,attrs
        code=b'\x2a\xb8'+u2(game.ref('GF3Enclosures',helper,desc))+finish
        game.methods.append((flags,n,d,[(game.utf('Code'),
            pack_code(u2(1)+u2(1),code,u2(0),[]))]))
    # The <actor>, random target tile and stock footprint were tested here.
    old=bytes.fromhex('1908032e1908042e1904b400ed04781904b400ee0478b8010b')
    new=bytes.fromhex('19041908032e1908042eb8')+u2(actor.ref(
        'GF3Enclosures','roamBlocked','(Lf;II)Z'))
    expose(actor,actor.fields,{('m','Z')})
    step=b'\xb7'+u2(actor.ref('f','L','()V'))
    walk=b'\xb8'+u2(actor.ref('GF3Enclosures','walk','(Lf;)V'))
    patch_code(actor,'a','()V',[(2986,old,new),(3072,step,walk)])
    with TemporaryDirectory() as temp:
        work=Path(temp)
        stub=work/'a.java'
        stub.write_text('''class a {static f placing;
          static void c(int[] x,int[] y){}
          static boolean a(int x,int y,int w,int h){return false;}
          static boolean gf3PenNativeCollision(f x){return false;}
          static void gf3PenNativeRegister(f x){} static void gf3PenNativeUnregister(f x){}
        }
        class f {static f[] heads; f next; int q,y,r,s,J,w,x,D,A,B; boolean scripted;
          void L(){} boolean a(int flag){return false;}}''',
                        encoding='ascii')
        source=Path(__file__).resolve().parents[2]/'src/expansion/GF3Enclosures.java'
        subprocess.run(['javac','--release','8','-g:none','-d',str(work),str(stub),str(source)],check=True)
        helper=ClassFile((work/'GF3Enclosures.class').read_bytes())
        for alias,native in [('heads','a'),('next','a'),('placing','a'),('scripted','m')]:
            helper.pool[helper.utf(alias)]=helper.pool[helper.utf(native)]
        return {'a.class':game.bytes(),'f.class':actor.bytes(),
                'GF3Enclosures.class':convert_helper(helper.bytes())}
