"""Reconcile the MIDP animal state machine with the offline dog actor."""
from pathlib import Path
import subprocess
import tempfile
from .hives import patch_code
from tools.timing.classfile import ClassFile, convert_helper, pack_code, u2


def patch_dogs(f_class, javac='javac'):
    actor = ClassFile(f_class)
    actor.fields.append((0,actor.utf('gf3PetPrompt'),actor.utf('I'),[]))
    actor.fields.append((0,actor.utf('gf3PetRoam'),actor.utf('Z'),[]))
    def call(name,desc):
        return b'\xb8'+u2(actor.ref('GF3Dogs',name,desc))

    for key,original,helper,desc,ret in [
        (('h','()Z'),'gf3AnimalTouch','touch','(Lf;)Z',b'\xac'),
        (('gf3AnimalCare','()V'),'gf3NativeCare','care','(Lf;)V',b'\xb1'),
        (('j','(I)V'),'gf3NativePrompt','prompt','(Lf;I)V',b'\xb1')]:
        for idx,(flags,n,d,attributes) in enumerate(actor.methods):
            if (actor.string(n),actor.string(d)) == key:
                actor.methods[idx] = flags,actor.utf(original),d,attributes
                argc=2 if key[1]=='(I)V' else 1
                body = (b'\x2a\x1b' if argc==2 else b'\x2a') + call(helper,desc) + ret
                actor.methods.append((flags,n,d,[(actor.utf('Code'),
                    pack_code(u2(argc)+u2(argc),body,u2(0),[]))]))
                break
        else:
            raise ValueError(f'Missing pet actor hook {key}')

    for idx,(flags,n,d,attrs) in enumerate(actor.methods):
        if (actor.string(n),actor.string(d))==('i','(I)V'):
            actor.methods[idx]=flags,actor.utf('gf3NativeState'),d,attrs
            body=bytes.fromhex('2a1bb6')+u2(actor.ref('f','gf3NativeState','(I)V'))+bytes.fromhex('2a1b')+call('state','(Lf;I)V')+b'\xb1'
            actor.methods.append((flags,n,d,[(actor.utf('Code'),pack_code(u2(2)+u2(2),body,u2(0),[]))]))
            break
    else:raise ValueError('Missing animal animation entry')
    # Only the timer-driven maturity call is suppressed for a puppy. The
    # separate instant-finish entry still calls J() just as the APK does.
    grow = b'\x2a\xb7'+u2(actor.ref('f','J','()V'))+b'\xb1'
    actor.methods.append((16,actor.utf('gf3Mature'),actor.utf('()V'),[(actor.utf('Code'),
        pack_code(u2(1)+u2(1),grow,u2(0),[]))]))
    patch_code(actor,'a','()V',[
        (2828,bytes.fromhex('2db4009ab601a5'),b'\x2d'+call('idleReady','(Lf;)Z')),
        (2884,bytes.fromhex('031064b8018f'),b'\x2d'+call('idleMotion','(Lf;)I')),
        (3973,bytes.fromhex('b7015b'),call('age','(Lf;)V')),
        (3306,bytes.fromhex('b6017c'),call('finishedEating','(Lf;I)V')),
        (3252,bytes.fromhex('b6017c'),call('finishedCleaning','(Lf;I)V')),
        (4301,bytes.fromhex('b6017f'),call('productionDue','(Lf;I)V'))])
    # The stock render pass draws the ground pile even on canine idle clips
    # 2/7. Preserve the livestock condition but gate dog piles by real care.
    patch_code(actor,'b','()V',[
        (1612,bytes.fromhex('1904b4009ab601a3593605049f0017150510069f00101505'
                            '059f000a15051007a00059'),
         b'\x19\x04'+call('groundFeedFrame','(Lf;)I')+bytes.fromhex('5936059b0071')),
        (1697,bytes.fromhex('1022'),bytes.fromhex('1505')),
        (1721,bytes.fromhex('1022'),bytes.fromhex('1505'))])
    patch_code(actor,'J','()V',[(284,bytes.fromhex('b80122'),call('growthEvent','(III)I'))])

    source = Path(__file__).resolve().parents[2] / 'src/expansion/GF3Dogs.java'
    with tempfile.TemporaryDirectory() as temp:
        folder=Path(temp)
        stub=folder/'f.java'
        stub.write_text("""class f {int q,J,f,c,d,r,s,D,gf3PetPrompt; short feedType; boolean gf3PetRoam; k a; long e; boolean a(int flag){return false;}
        static f a(int t,int l,int[] p){return null;} void a(int x,int y,int t,int d,boolean collect,int n){}
        void i(int s){} void i(int x,int y){} void j(int flags){} void k(int flags){} void l(int flags){} void gf3NativePrompt(int flag){} void H(){} void r(){} boolean gf3AnimalTouch(){return false;}
        void gf3Link(f prompt){} void gf3Mature(){} void gf3NativeCare(){} } class k {boolean finished(){return false;}int clip(){return 0;}void b(int i,int n){}} class a {static int F,C;static int currentScreen(){return 0;}static void c(int[] a,int[] b){}static void d(int[] a,int[] b){}static int b(int i,int n,int action){return 0;}static int stock(int feed){return 0;}static void c(int sound){}}
        class GF3PetLevel {static void queue(f pet,int level,int reward){}}
        class GF3Enclosures {static boolean roamBlocked(f a,int x,int y){return false;}}
        class g {static int c(int a,int b){return a;}} class GF3FarmAudio {static void original(int cue){}}""",encoding='ascii')
        subprocess.run([javac,'--release','8','-g:none','-d',str(folder),str(stub),str(source)],check=True)
        helper=ClassFile((folder/'GF3Dogs.class').read_bytes())
        helper.pool[helper.utf('clip')]=helper.pool[helper.utf('a')]
        helper.pool[helper.utf('finished')]=helper.pool[helper.utf('a')]
        helper.pool[helper.utf('feedType')]=helper.pool[helper.utf('a')]
        helper.pool[helper.utf('stock')]=helper.pool[helper.utf('c')]
        helper.pool[helper.utf('currentScreen')]=helper.pool[helper.utf('a')]
        helper=convert_helper(helper.bytes())
    return {'f.class':actor.bytes(),'GF3Dogs.class':helper}
