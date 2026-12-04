"""Copy Android's dedicated pet level-up controls to the native dialog."""
import json
import struct
import subprocess
from pathlib import Path
from tempfile import TemporaryDirectory

from tools.timing.classfile import ClassFile, convert_helper
from tools.world import entries, labels, pack
from .neighbor import entry, expose
from .visit_predators import _controls
from .wheel_art import rgba_frame, single
from tools.sprites import shards


def patch_pet_level(classes, apk, api):
    game = ClassFile(classes['a.class'])
    expose(game, game.methods, {('a','(Ljava/lang/String;Ljava/lang/String;II)V'),('b','(IIZ)V')})
    entry(game,'E','(I)Z','gf3PriorPetLevelDialog','dialogue','(I)Z',b'\x1a','GF3PetLevel')
    panels=entries(classes['6'])
    mobile=_controls(panels[4],False)
    source=_controls(entries(apk.read('assets/800x480/10'))[4],True)
    original=source[50:58]
    if [struct.unpack_from('<H',r,1)[0] for r in original]!=[78,97,74,98,99,122,123,75]:
        raise ValueError('Unknown pet level-up control layout')
    base=len(mobile)
    # Control 50 is used as the anchor for the original live preview actor.
    # Static controls use normal MIDP text/sprite records with visibility off.
    for src in original[1:]:
        r=bytearray(src)
        if r[0]==204:
            del r[-2]
            r[7]=mobile[8][7]
        elif r[0]==205:
            if r[8]!=1 or r[10]!=0:raise ValueError('Unexpected pet level sprite bank')
            del r[10]
        else: raise ValueError('Unexpected pet level control record')
        mobile.append(r)
    panels[4]=panels[4][:1]+b''.join(mobile)

    # The old bank-1 frame 66 is a magnifier, not Android’s level star.
    sheet=[blob for group in shards(apk,'assets/800x480/11').values() for blob in group][1]
    images,icon_positions={},[]
    for i,r in enumerate((original[1],original[3])):
        frame=struct.unpack_from('<H',r,9)[0]
        x,y=struct.unpack_from('<hh',r,3)
        parts=rgba_frame(sheet,frame)
        icon_positions.extend((x+min(p[0] for p in parts),y+min(p[1] for p in parts)))
        images[f'gf3-pet-level-{i}.png']=single(parts)
    data=labels(apk.read('assets/800x480/LATAM'))
    captions=','.join(json.dumps(data[i],ensure_ascii=True) for i in (993,12329,12290,12330))
    def coordinates(rows):
        return ','.join(str(v) for r in rows for v in struct.unpack_from('<hh',r,3))
    src=Path(__file__).resolve().parents[2]/'src/expansion/GF3PetLevel.java'
    with TemporaryDirectory() as tmp:
        directory=Path(tmp)
        (directory/'GF3PetLevelData.java').write_text(
            'final class GF3PetLevelData { static final String[] TEXT={'+captions+'};'
            'static final int[] ANCHOR={'+coordinates(original[:1])+'},'
            'CHROME={'+coordinates([source[i] for i in (5,8,11)])+'},'
            'VISIBLE={'+','.join(str(i) for i in range(base,base+7) if i not in (base,base+2))+'},'
            'ICON_XY={'+','.join(map(str,icon_positions))+'};'
            'static final int NEW_LEVEL='+str(base+1)+', BILLS='+str(base+3)+
            ', REWARDS='+str(base+4)+', INSTRUCTION='+str(base+5)+', LEVEL_UP='+str(base+6)+'; }',
            encoding='ascii')
        (directory/'a.java').write_text('''
        class a {
          static int F,transition; static short[][][] controls; static e[] art;
          static int screen(){return 0;}
          static void a(String x,String y,int z,int w){}
          static void a(int group,int slot,int flags,int a,int b,int c,int d){}
          static void b(int group){}
          static void a(String x,int y,int z,int u,int v){}
          static void b(String x,int y,int z,int u,int v){}
          static boolean gf3PriorPetLevelDialog(int phase){return false;}
          static void showControl(int panel,int row,boolean on){}
          static void enableControl(int panel,int row,boolean on){}
        }
        class GF3KitchenQueue {static boolean dismissWatermill(int event){return false;}} class GF3Watermill {static boolean handleDialogue(int event){return false;}static void hideMarket(){}}
        class f {int E;}
        class g {static javax.microedition.lcdui.Graphics graphics;static int N;static void gf3Open(String path){}static void l(){}}
        class e {}
        class k {k(e sheet,int x,int y){} void b(int animation,int repeats){} void c(int ms){} void gf3Render(){} boolean gf3Finished(){return false;}}
        ''', encoding='ascii')
        subprocess.run(['javac','--release','8','-g:none','-cp',str(api),'-d',str(directory),
                        str(directory/'a.java'),str(directory/'GF3PetLevelData.java'),str(src)],check=True)
        cpp=ClassFile((directory/'GF3PetLevel.class').read_bytes())
        for alias,target in {'screen':'a','transition':'af','controls':'a','art':'b','showControl':'a','gf3Open':'c','enableControl':'b','graphics':'a','gf3Render':'c','gf3Finished':'a'}.items():
            cpp.pool[cpp.utf(alias)]=cpp.pool[cpp.utf(target)]
        return {**images,'6':pack(panels),'a.class':game.bytes(),
                'GF3PetLevel.class':convert_helper(cpp.bytes()),
                'GF3PetLevelData.class':convert_helper((directory/'GF3PetLevelData.class').read_bytes())}
