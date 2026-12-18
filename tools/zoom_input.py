"""Keep Android's farm free of zoom buttons and route the available camera inputs."""
import struct
import subprocess
from pathlib import Path
from tempfile import TemporaryDirectory

from .continuous_zoom import patch_fractional, terrain_sheets
from .expansion.hives import patch_code
from .expansion.neighbor import expose
from .expansion.visit_predators import _controls
from .timing.classfile import ClassFile,convert_helper,pack_code,u2
from .world import entries
from .zoom_gles import compile_gles


# Compile-only API signatures. Never package these in a MIDlet: the optional
# listener uses the device's gesture implementation or stays unloaded.
NOKIA_API = {
    'GestureEvent': '''interface GestureEvent {
        int getType(); int getPinchDistanceStarting(); int getPinchDistanceCurrent();
        int getPinchCenterX(); int getPinchCenterY(); int getPinchCenterChangeX(); int getPinchCenterChangeY();
        int getStartX(); int getStartY(); int getDragDistanceX(); int getDragDistanceY(); float getFlickDirection();}''',
    'GestureInteractiveZone': '''class GestureInteractiveZone {
        public static final int GESTURE_PINCH=64; public GestureInteractiveZone(int gestures){}}''',
    'GestureListener': '''interface GestureListener {
        void gestureAction(Object canvas,GestureInteractiveZone zone,GestureEvent event);}''',
    'GestureRegistrationManager': '''class GestureRegistrationManager {
        public static boolean register(Object canvas,GestureInteractiveZone zone){return false;}
        public static void setListener(Object canvas,GestureListener listener){}}''',
}


def redirect_actors(actor):
    # Carry the identity of each moving actor through the native sprite calls.
    expose(actor,actor.fields,{('a','[[I')})
    for pc,owner,name,desc in [(10,'GF3Horizon','firstActor','(I)Lf;'),
                               (2036,'GF3FenceArt','following','(Lf;)Lf;'),
                               (674,'GF3Watermill','renderOriginal','(Lf;I)Z'),
                               (2044,'GF3FenceArt','overlays','(I)Lf;')]:
        patch_code(actor,'b','()V',[(pc,b'\xb8'+u2(actor.ref(owner,name,desc)),
                                        b'\xb8'+u2(actor.ref('GF3Camera',name,desc)))])

    heads=actor.intern(b'\x09'+u2(actor.cls('f'))+u2(actor.intern(b'\x0c'+u2(actor.utf('a'))+u2(actor.utf('[Lf;')))))
    next_field=actor.intern(b'\x09'+u2(actor.cls('f'))+u2(actor.intern(b'\x0c'+u2(actor.utf('a'))+u2(actor.utf('Lf;')))))
    patch_code(actor,'b','()V',[
        (58,b'\xb2'+u2(heads)+b'\x1b\x32',b'\x1b\xb8'+u2(actor.ref('GF3Camera','background','(I)Lf;'))+b'\0'),
        (638,b'\xb2'+u2(heads)+b'\x1b\x32',b'\x1b\xb8'+u2(actor.ref('GF3Camera','front','(I)Lf;'))+b'\0'),
        (2105,b'\xb4'+u2(next_field),b'\xb8'+u2(actor.ref('GF3Camera','nextEffect','(Lf;)Lf;')))])


def redirect_terrain(game):
    desc='(Ljavax/microedition/lcdui/Graphics;III)V'
    patch_code(game,'fM','()V',[(957,b'\xb8'+u2(game.ref('k','a',desc)),
                                     b'\xb8'+u2(game.ref('GF3Camera','prepare',desc)))])


def patch_zoom(game,engine,actor,tiles,apk,api):
    terrain=patch_fractional(game,actor,tiles,apk)
    expose(game,game.fields,{('B','I'),('C','I'),('bH','I'),('bK','I'),('m','Lf;')})
    expose(game,game.methods,{('a','()I')})
    hide=b'\xb8'+u2(game.ref('GF3Zoom','hide','(IIZ)V'))
    for pc,name in [(54,'a'),(61,'b'),(71,'a'),(78,'b')]:
        patch_code(game,'f','(Z)V',[(pc,b'\xb8'+u2(game.ref('a',name,'(IIZ)V')),hide)])
    patch_code(game,'fM','()V',[(432,b'\xb8'+u2(game.ref('f','a','()V')),
                                      b'\xb8'+u2(game.ref('GF3Zoom','update','()V')))])
    redirect_terrain(game)
    for phase,end in enumerate(('Pressed','Released','Dragged')):
        name='pointer'+end
        for i,(flags,n,d,attributes) in enumerate(game.methods):
            if (game.string(n),game.string(d))!=(name,'(II)V'):continue
            game.methods[i]=flags,game.utf('gf3Zoom'+end),d,attributes
            call=b'\x2a\x1b\x1c'+bytes([3+phase])+b'\xb8'+u2(game.ref('GF3Zoom','pointer','(La;III)V'))+b'\xb1'
            game.methods.append((flags,n,d,[(game.utf('Code'),pack_code(u2(4)+u2(3),call,u2(0),[]))]))
            break
        else:raise ValueError('Missing native '+name)
    # Drop a pending single press when a second contact changes the gesture
    # to a pinch. Sending a normal release would activate a crop or HUD button.
    clear=b''
    for name in ('c','d','e'):
        typ=engine.intern(b'\x0c'+u2(engine.utf(name))+u2(engine.utf('Z')))
        ref=engine.intern(b'\x09'+u2(engine.cls('g'))+u2(typ))
        clear+=b'\x03\xb3'+u2(ref)
    clear+=b'\xb8'+u2(engine.ref('g','q','()V'))+b'\xb1'
    engine.methods.append((8,engine.utf('cancelZoomPress'),engine.utf('()V'),[(engine.utf('Code'),
                          pack_code(u2(1)+u2(0),clear,u2(0),[]))]))
    return {'a.class':game.bytes(),'g.class':engine.bytes(),'f.class':actor.bytes(),'k.class':tiles.bytes(),
            'tiles.rgb':terrain,**compile_zoom_helpers(api)}


def compile_zoom_helpers(api):
    with TemporaryDirectory() as scratch:
        p=Path(scratch);stub=p/'a.java'
        stub.write_text('''abstract class a extends javax.microedition.lcdui.Canvas {static int B,C,bH,bK;static boolean l; static f camera,m;static e[] b,ui;static int screen(){return 0;}
          static void loadZoomMap(){} static boolean zoomPreScaled(int id){return false;}
          static void a(int p,int i,boolean v){} static void b(int p,int i,boolean v){}
          void gf3ZoomPressed(int x,int y){} void gf3ZoomReleased(int x,int y){} void gf3ZoomDragged(int x,int y){}}
          class f {int r,s,u,v,q,E,F,C; k animation,b; boolean placing; static int[][] damage; static int ay; static f[] actors; f next;void f(){} static void b(){}
            void c(int x,int y){} static void changeZoom(int n){} static void e(int n){} static void a(){}}
          class e {static int c;void a(int[] v,int i,int x,int y){}}
          class k {static void invalidate(){} static int[][] state; static byte[][][] maps; static int[] p;static int s;
            static void e(){} static void a(javax.microedition.lcdui.Graphics gc,int x,int y,int layer){}
            static void drawTiles(javax.microedition.lcdui.Graphics g,int a,int b,int c,int d,int e,int f,int h,boolean l){}}
          class GF3Presentation {static void touch(){}}
          class GF3Watermill {static boolean renderOriginal(f actor,int mask){return false;}}
          class GF3Horizon {static f firstActor(int group){return null;}}
          class GF3FenceArt {static f following(f p){return null;} static f overlays(int group){return null;}}
          class GF3HomePredator {static boolean watermillPointer(int x,int y,int phase){return false;}}
          class GF3Viewport {static void pinch(a canvas,float r,int x,int y,int dx,int dy){}}
          class l {int gf3Slot; javax.microedition.lcdui.Image a; static l a(int[] p,int w,int h,boolean alpha){return null;}}
          class g {static void cancelZoomPress(){} static int W,K,L; static int[][] a; static javax.microedition.lcdui.Graphics lcd;
            static int l(){return 0;} static int m(){return 0;}
            static void a(l img,int[] p,int offset,int stride,int x,int y,int w,int h){}
            static void a(javax.microedition.lcdui.Graphics gc,l img,int x,int y,int w,int h,int t,int dx,int dy,int anchor,boolean rotate){}
            static int[] a(javax.microedition.lcdui.Graphics gc,int[] p,int x,int y,int w,int h,int t,boolean alpha,boolean b,boolean draw){return null;}}''',encoding='ascii')
        src=Path(__file__).resolve().parents[1]/'src/catalog/GF3Zoom.java'
        stubs=[]
        for name,body in NOKIA_API.items():
            target=p/(name+'.java')
            target.write_text('package com.nokia.mid.ui.gestures; public '+body,encoding='ascii')
            stubs.append(str(target))
        subprocess.run(['javac','--release','8','-Xlint:-options','-g:none','-classpath',str(api),
                        '-d',str(p),str(stub),str(src),str(src.with_name('GF3Fractional.java')),
                        str(src.with_name('GF3Sprites.java')),str(src.with_name('GF3Camera.java')),str(src.with_name('GF3Surface.java')),
                        str(src.with_name('GF3NokiaPinch.java')),str(src.with_name('GF3Filter.java')),*stubs],check=True)
        cls=ClassFile((p/'GF3Zoom.class').read_bytes())
        cls.pool[cls.utf('screen')]=cls.pool[cls.utf('a')]
        projection=ClassFile((p/'GF3Fractional.class').read_bytes())
        camera=ClassFile((p/'GF3Camera.class').read_bytes())
        for source,target in [('state','a'),('actors','a'),('next','a'),('camera','c'),('lcd','a'),('invalidate','f'),('animation','a'),('damage','a'),('ui','a'),('placing','f')]:
            camera.pool[camera.utf(source)]=camera.pool[camera.utf(target)]
        for source,target in [('state','a'),('maps','a'),('camera','c'),('invalidate','f')]:
            projection.pool[projection.utf(source)]=projection.pool[projection.utf(target)]
        return {'GF3Zoom.class':convert_helper(cls.bytes()),'GF3Fractional.class':convert_helper(projection.bytes()),
                'GF3Sprites.class':convert_helper((p/'GF3Sprites.class').read_bytes()),
                'GF3Camera.class':convert_helper(camera.bytes()),'GF3Gles.class':compile_gles(),
                'GF3Surface.class':convert_helper((p/'GF3Surface.class').read_bytes()),
                'GF3NokiaPinch.class':convert_helper((p/'GF3NokiaPinch.class').read_bytes()),
                'GF3Filter.class':convert_helper((p/'GF3Filter.class').read_bytes())}


def filter_modules(data):
    # Native ASprite image path, after clipping and transform selection. Keep
    # the native branch for effects, uncached modules and non-farm graphics.
    cf=ClassFile(data)
    graphics='Ljavax/microedition/lcdui/Graphics;'
    original=(bytes.fromhex('1907190f03150a0303150a150bb8')+u2(cf.ref('g','a','(Ll;[IIIIIII)V'))+
              bytes.fromhex('1906190f15081509150a150b150c150d03150eb8')+
              u2(cf.ref('g','a','('+graphics+'[IIIIIIZZZ)[I')))
    replacement=(bytes.fromhex('19061907190f15081509150a150b150c150d150eb8')+
                 u2(cf.ref('GF3Filter','module','('+graphics+'Ll;[IIIIIIZZ)[I')))
    patch_code(cf,'a','('+graphics+'IIIIII)V',[(2737,original,replacement)])
    return cf.bytes()


def build_zoom(classes,apk,api):
    local=_controls(entries(classes['6'])[1],False)
    controls=_controls(entries(apk.read('assets/800x480/10'))[1],True)
    if struct.unpack_from('<H',local[58],1)[0]!=44 or any(struct.unpack_from('<H',r,1)[0]==44 for r in controls):
        raise ValueError('Original farm zoom controls changed')
    result=patch_zoom(ClassFile(classes['a.class']),ClassFile(classes['g.class']),
                      ClassFile(classes['f.class']),ClassFile(classes['k.class']),apk,api)
    result.update(terrain_sheets(result['tiles.rgb']))
    result['e.class']=filter_modules(classes['e.class'])
    image=ClassFile(classes['l.class'])
    image.fields.append((0,image.utf('gf3Slot'),image.utf('I'),[]))
    result['l.class']=image.bytes()
    name='META-INF/MANIFEST.MF'
    manifest=classes[name].decode('utf8').splitlines()
    manifest=[line for line in manifest if line]
    manifest.append('MIDlet-ScreenSize: 480x800')
    manifest.append('Nokia-UI-Enhancement: EnableMultiPointTouchEvents')
    result[name]=('\r\n'.join(manifest)+'\r\n\r\n').encode('utf8')
    return result
