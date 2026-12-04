import java.awt.image.BufferedImage;
import java.lang.reflect.*;
import java.io.*;
import java.nio.file.*;
import javax.imageio.ImageIO;
import org.recompile.mobile.Mobile;
import org.recompile.mobile.MobilePlatform;
import org.recompile.mobile.PlatformImage;

final class WatermillGameplay {
    static Class<?> game, actor, lock, helper, engine;
    static Object state,box,mill;
    static volatile boolean recording;
    static Thread recorder;
    static final Path video=Paths.get("video");
    static int frame;
    static void check(boolean ok,String error){if(!ok)throw new AssertionError(error);}
    static Field vf(Class<?> c,String s,Class<?> t)throws Exception{return MarketProbe.variable(c,s,t);}
    static Method method(Class<?> c,String s,Class<?> rt,Class<?>... args){return MarketProbe.method(c,s,rt,args);}
    static int i(Class<?> c,Object o,String k)throws Exception{return vf(c,k,int.class).getInt(o);}
    static int screen()throws Exception{return (Integer)method(game,"a",int.class).invoke(null);}
    static int stock(int product)throws Exception{return (Integer)method(game,"g",int.class,int.class,int.class).invoke(null,0,product);}
    static boolean change(int product,int n)throws Exception{return (Boolean)method(game,"a",boolean.class,int.class,int.class,int.class).invoke(null,0,product,n);}
    static int stage()throws Exception{return i(engine,state,"stage");}
    static void tap(int x,int y)throws Exception{
        MobilePlatform.pointerPressed(x,y);Thread.sleep(115);MobilePlatform.pointerReleased(x,y);Thread.sleep(540);
    }
    static void waitScreen(int n) throws Exception {
        for(int k=0;k<40;k++){if(screen()==n)return;Thread.sleep(45);}
        throw new AssertionError("Expected screen "+n+" observed "+screen());
    }
    static Object find(int row)throws Exception {
        Object a=Array.newInstance(actor,1);
        Method get=method(actor,"a",int.class,int.class,int.class,int.class,a.getClass(),int.class);
        for(int layer=0;layer<2;layer++){
            get.invoke(null,layer,50,row,a,1);
            Object o=Array.get(a,0);if(o!=null)return o;
        }
        return null;
    }
    static void focus(Object o)throws Exception {
        Object c=vf(game,"c",actor).get(null);
        method(actor,"a",void.class,int.class,int.class,int.class).invoke(c,i(actor,o,"r"),i(actor,o,"s"),0);
        Thread.sleep(850);
    }
    static void open(Object o,String want)throws Exception{
        if(o==box) {
            focus(o);
            Class<?> sprite=Class.forName("e",true,game.getClassLoader());
            Object art=Array.get(vf(game,"b",Array.newInstance(sprite,0).getClass()).get(null),i(actor,o,"E"));
            int[] dims=new int[4];
            method(sprite,"a",void.class,int.class,int.class,int[].class,int.class).invoke(art,i(actor,o,"F"),0,dims,0);
            int zoom=i(game,null,"B"), x=i(actor,o,"u")+(dims[0]+dims[2]/2)*zoom/100,y=i(actor,o,"v")+(dims[1]+dims[3]/2)*zoom/100;
            System.out.println("MAILBOX_PIXEL "+(479-y)+" "+x+" bounds "+java.util.Arrays.toString(dims));
            tap(479-y,x);waitScreen(19);
            check(want.equals(vf(game,"o",String.class).get(null)),"Wrong mailbox title: "+vf(game,"o",String.class).get(null));
            Thread.sleep(1050);
            return;
        }
        focus(o);
        int x=479-i(actor,o,"v"),y=i(actor,o,"u");
        for(int[] d:new int[][]{{33,-42},{25,0},{30,-60},{10,-20},{55,-37},{60,0},{5,5}}) {
            tap(x+d[0],y+d[1]);
            if(screen()==19)break;
            if(screen()!=17)throw new AssertionError("Opened other screen: "+screen());
        }
        waitScreen(19);
        check(want.equals(vf(game,"o",String.class).get(null)),"Wrong title: "+vf(game,"o",String.class).get(null));
        Thread.sleep(1050);
    }
    static void arrow()throws Exception{
        short[][][] controls=(short[][][])vf(game,"a",short[][][].class).get(null);
        short[] row=controls[4][11];
        if(stage()>0)check(controls[4][30][10]==0,"Unrelated market shortcut appeared");
        Class<?> sprite=Class.forName("e",true,game.getClassLoader());
        Object art=Array.get(vf(game,"a",Array.newInstance(sprite,0).getClass()).get(null),row[5]);
        int[] dims=new int[4];
        method(sprite,"a",void.class,int.class,int.class,int[].class,int.class).invoke(art,(int)row[6],0,dims,0);
        int x=row[2]+dims[0]+dims[2]/2,y=row[3]+dims[1]+dims[3]/2;
        tap(479-y,x);
    }
    static void step(Object o,String t,int n)throws Exception{
        open(o,t);arrow();waitScreen(17);check(stage()==n,"Expected stage "+n+" got "+stage());
        System.out.println("WATERMILL_STAGE "+n+" "+t);
    }
    static void init()throws Exception{
        ClassLoader cl=Mobile.getPlatform().loader;
        game=Class.forName("a",true,cl);actor=Class.forName("f",true,cl);
        lock=Class.forName("GF3Presentation",true,cl);helper=Class.forName("GF3Watermill",true,cl);engine=Class.forName("GF3WatermillState",true,cl);
        state=vf(helper,"state",engine).get(null);
        mill=find(27);
        if(mill==null){synchronized(lock){method(game,"r",void.class,int.class).invoke(null,4);}mill=find(27);}
        box=find(15);check(box!=null && mill!=null,"Packaged map has no mailbox/watermill");
    }
    static void record()throws IOException{
        Files.createDirectories(video);recording=true;
        recorder=new Thread(()->{
            BufferedImage b=new BufferedImage(480,800,BufferedImage.TYPE_INT_RGB);
            long begin=System.nanoTime();
            while(recording){
                try {
                    PlatformImage lcd=Mobile.getPlatform().getLcdFrontbuffer();
                    synchronized(lcd){b.setRGB(0,0,480,800,lcd.getDataBuffer(),0,480);}
                    ImageIO.write(b,"jpg",video.resolve(String.format("%06d.jpg",frame++)).toFile());
                    long delay=(begin+frame*83333333L-System.nanoTime())/1000000L;
                    if(delay>0)Thread.sleep(delay);
                }catch(Exception e){throw new RuntimeException(e);}
            }
        },"video-capture");recorder.setDaemon(true);recorder.start();
    }
    static void run()throws Exception{
        init();
        synchronized(lock){
            int[] ledger=(int[])vf(game,"cc",int[].class).get(null);
            ledger[1]=9001;
        }
        open(mill,"Esperando al molino de agua");arrow();waitScreen(17);check(stage()==0,"Level gate");
        synchronized(lock){
            int[] ledger=(int[])vf(game,"cc",int[].class).get(null);
            int[] chapters={9297,9299,9301,9302,9303,9304,9305};
            for(int q=0;q<chapters.length;q++)ledger[297+q]=chapters[q];
            method(game,"X",void.class,int.class).invoke(null,18);
            vf(game,"C",int.class).setInt(null,-1);
            check(change(9,8),"Provide wheat");
        }
        Thread.sleep(400);
        record();
        try {
            step(box,"La carta del tío Hal",1);
            step(mill,"Que vuelva a correr el agua",2);
            step(mill,"Que vuelva a correr el agua",3);
            step(mill,"La primera vuelta",4);
            System.out.println("VIDEO_RESTORED "+frame);
            Thread.sleep(1800);
            Class<?> im=Class.forName("javax.microedition.lcdui.Image");
            Object[][] frames=(Object[][])vf(helper,"sprites",Array.newInstance(im,0,0).getClass()).get(null);
            int animated=0;for(Object[] variant:frames)for(Object picture:variant)if(picture!=null)animated++;
            check(animated>=3,"Restored wheel did not render multiple animation frames: "+animated);
            int wheat=stock(9),flour=stock(28),bread=stock(76);
            step(mill,"El molino del tío Hal",4);
            check(stock(9)==wheat-4 && stock(28)==flour,"Consumes a single batch");
            open(mill,"El molino del tío Hal");
            long ready=vf(engine,"ready",long.class).getLong(state);
            check(ready>System.currentTimeMillis()+600000,"Real 12-minute timer");
            arrow();waitScreen(17);
            System.out.println("VIDEO_FAST_FORWARD "+frame);
            synchronized(lock){vf(engine,"ready",long.class).setLong(state,System.currentTimeMillis()-10L);}
            step(mill,"Harina lista",5);
            check(stock(28)==flour+3,"Batch pays exactly three");
            open(mill,"Pan para el vecino");arrow();waitScreen(17);
            System.out.println("VIDEO_SEED_BREAD "+frame);
            synchronized(lock){check(change(76,1),"Provide one baked bread for turn-in test");}
            open(box,"Pan para el vecino");arrow();Thread.sleep(650);
            check(stage()==6 && stock(76)==bread,"Exactly one bread delivery");
            if(screen()==19){arrow();waitScreen(17);}
            focus(mill);Thread.sleep(1500);
            method(lock,"saveNow",void.class).invoke(null);
            System.out.println("WATERMILL_TOUCH_OK stages=6 wheatSpent=4 flourReceived=3 breadDelivered=1");
        } finally {recording=false;recorder.join(1000);}
    }
    static void cold()throws Exception{
        init();
        check(stage()==6,"Campaign completion was not saved");
        open(mill,"El molino del tío Hal");arrow();waitScreen(17);
        check(vf(engine,"ready",long.class).getLong(state)>System.currentTimeMillis(),"Can mill after completing");
        System.out.println("WATERMILL_COLD_OK");
    }
}
