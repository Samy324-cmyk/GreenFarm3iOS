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
    static final int FPS=24;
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
            if(stage()!=5)focus(o); // Delivery must work with the game's own camera.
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
    static void arrow()throws Exception{arrow(11);}
    static void arrow(int index)throws Exception{
        short[][][] controls=(short[][][])vf(game,"a",short[][][].class).get(null);
        short[] row=controls[4][index];
        if(stage()>0)check(controls[4][30][10]==0,"Unrelated market shortcut appeared");
        Class<?> sprite=Class.forName("e",true,game.getClassLoader());
        Object art=Array.get(vf(game,"a",Array.newInstance(sprite,0).getClass()).get(null),row[5]);
        int[] dims=new int[4];
        method(sprite,"a",void.class,int.class,int.class,int[].class,int.class).invoke(art,(int)row[6],0,dims,0);
        int x=row[2]+dims[0]+dims[2]/2,y=row[3]+dims[1]+dims[3]/2;
        tap(479-y,x);
    }
    static void step(Object o,String t,int n)throws Exception{
        open(o,t);
        if(n==1){check(i(game,null,"eG")==7,"Cindy must read the letter in her original portrait");marker("CINDY");Thread.sleep(480);}
        arrow();waitScreen(17);check(stage()==n,"Expected stage "+n+" got "+stage());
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
            System.out.println("VIDEO_START_NS "+begin);
            while(recording){
                try {
                    PlatformImage lcd=Mobile.getPlatform().getLcdFrontbuffer();
                    synchronized(lcd){b.setRGB(0,0,480,800,lcd.getDataBuffer(),0,480);}
                    ImageIO.write(b,"jpg",video.resolve(String.format("%06d.jpg",frame++)).toFile());
                    long delay=(begin+frame*1000000000L/FPS-System.nanoTime())/1000000L;
                    if(delay>0)Thread.sleep(delay);
                }catch(Exception e){throw new RuntimeException(e);}
            }
        },"video-capture");recorder.setDaemon(true);recorder.start();
    }
    static final int[] anchors={15,18,27};
    static void marker(String s) {System.out.println("VIDEO_"+s+" "+frame);}
    static void crate(int pair)throws Exception{crate(pair,true);}
    static void crate(int pair,boolean real)throws Exception{
        Object anchor=find(anchors[pair]);check(anchor!=null,"Crate landmark "+pair);
        Thread.sleep(900); // Let the actual guide move the camera.
        int direction=(i(engine,state,"variation")>>pair)&1;
        if(!real)direction=1-direction;
        int n=pair+3*direction;
        int[] xs=(int[])vf(helper,"crateX",int[].class).get(null),ys=(int[])vf(helper,"crateY",int[].class).get(null);
        int x=xs[n],y=ys[n]-9;
        System.out.println("CRATE_PIXEL "+n+" "+x+","+y+" real="+real);
        check(x>40 && x<760 && y>55 && y<420,"Crate touch offscreen");
        if(pair==0 && !real) {
            MobilePlatform.pointerPressed(479-y,x);Thread.sleep(130);
            MobilePlatform.pointerDragged(479-y,x+44);Thread.sleep(240);
            check(xs[n]>x+20,"Dragging over a crate should pan the farm");
            MobilePlatform.pointerReleased(479-y,x+44);Thread.sleep(300);
            check(screen()==17 && !(Boolean)method(engine,"has",boolean.class,int.class).invoke(state,n),
                    "A drag opened the box or its underlying farm object");
            x=xs[n];y=ys[n]-9;
        }
        int count=(Integer)method(helper,"cratesFound",int.class).invoke(null);
        marker((real?"CRATE":"JUNK")+pair);
        tap(479-y,x);waitScreen(19);
        String text=(String)vf(game,"p",String.class).get(null);
        check(text.startsWith("Has encontrado:"),"Expected native search result: "+text);
        check((Integer)method(helper,"cratesFound",int.class).invoke(null)==count+(real?1:0),"Wrong search progress for "+n);
        check((Boolean)method(engine,"has",boolean.class,int.class).invoke(state,n),"Opened box must disappear");
        System.out.println("WATERMILL_FIND real="+real+" "+text);
        marker((real?"FOUND":"JUNK_FOUND")+pair);
        Thread.sleep(1100);
        arrow(4);waitScreen(17);
    }
    static void millTouch()throws Exception{
        focus(mill);
        int x=479-i(actor,mill,"v"),y=i(actor,mill,"u");
        tap(x+33,y-42);
    }
    static void millTap()throws Exception{
        millTouch();
        check(screen()==17 && i(helper,null,"overlay")>0,"No mill panel");
    }
    static void openRecipe()throws Exception{millTouch();waitScreen(27);}
    static void recipeAction()throws Exception{tap(479-(i(helper,null,"WORK_Y")+20),i(helper,null,"WORK_X")+105);}
    static void recipeClose()throws Exception{
        tap(479-45,745);
        if(stage()==5 && screen()==19){
            check(((String)vf(game,"p",String.class).get(null)).contains("cocina de la mansión"),"Wrong baking tip");
            marker("CINDY_BREAD");Thread.sleep(1400);arrow(4);
        }
        waitScreen(17);
    }
    static void selectRecipe()throws Exception{
        tap(479-(i(helper,null,"RECIPE_Y")+75),i(helper,null,"RECIPE_X")+81);
        check(vf(helper,"selected",boolean.class).getBoolean(null),"The flour recipe did not open");
    }
    static void hud(int want)throws Exception{
        check(i(helper,null,"overlay")==want,"Expected mill HUD "+want+" got "+i(helper,null,"overlay"));
    }
    static void slideOff(int x,int y)throws Exception{
        MobilePlatform.pointerPressed(479-y,x);Thread.sleep(155);
        check(i(helper,null,"panelPress")==5,"Pressed control not highlighted");
        MobilePlatform.pointerDragged(479-y,x-75);Thread.sleep(95);
        MobilePlatform.pointerReleased(479-y,x);Thread.sleep(290);
        check(i(helper,null,"panelPress")==-1,"Release did not clear control");
    }
    static void halfBar(int x,int y)throws Exception{
        PlatformImage lcd=Mobile.getPlatform().getLcdFrontbuffer();
        int blue=0;
        synchronized(lcd){
            for(int dx=0;dx<147;dx++){
                int rgb=lcd.getDataBuffer()[(x+12+dx)*480+479-y-12];
                if((rgb&255)-((rgb>>16)&255)>90)blue++;
            }
        }
        check(blue>=70 && blue<=76,"Expected a half-filled blue timer, saw "+blue+" columns");
        System.out.println("WATERMILL_HALF_BAR_OK "+blue+"/147");
    }
    static void tapMeter()throws Exception{
        int x=i(helper,null,"meterX")+85,y=i(helper,null,"meterY")+10;
        check(x>=85 && x<=715 && y>82 && y<460,"Missing mill progress bar");
        tap(479-y,x);
    }
    static void pressControl(int id)throws Exception{
        for(int[] h:(int[][])vf(game,"i",int[][].class).get(null)){
            if(h[5]!=id || h[2]<=0 || h[3]<=0)continue;
            tap(479-h[1]-h[3]/2,h[0]+h[2]/2);
            return;
        }
        throw new AssertionError("No active control "+id+" on "+screen());
    }
    static void bake()throws Exception{
        // The original mansion and kitchen handle all the inventory changes.
        Object door=find(18);
        int flour=stock(28),bread=stock(76),milk=stock(2),cash=bills();
        tap(479-i(actor,door,"v")+50,i(actor,door,"u"));waitScreen(29);
        pressControl(851970);waitScreen(11);
        pressControl(1441951);Thread.sleep(500);
        for(int swipe=0;swipe<2;swipe++){
            MobilePlatform.pointerPressed(116,690);
            for(int n=1;n<=20;n++){
                Thread.sleep(24);
                MobilePlatform.pointerDragged(116,690-564*n/20);
            }
            MobilePlatform.pointerReleased(116,126);
            Thread.sleep(1050);
        }
        pressControl(1441906);waitScreen(10);
        check(i(game,null,"cG")==76,"Selected recipe is not bread");
        marker("BREAD_RECIPE");
        pressControl(458787);
        check(stock(28)==flour-2 && stock(2)==milk-2,"Wrong bread ingredients");
        pressControl(458794);waitScreen(11);
        // With both ingredients on hand, the original kitchen may already
        // have folded the recipe drawer when returning to the queue.
        Thread.sleep(650);
        for(int[] h:(int[][])vf(game,"i",int[][].class).get(null)){
            if(h[5]==1441951 && h[1]<380 && h[2]>0 && h[3]>0){
                pressControl(1441951);Thread.sleep(650);break;
            }
        }
        pressControl(1441806);Thread.sleep(1150);
        check(bills()==cash-6,"Unexpected cost of advancing the kitchen clock");
        pressControl(1441809);Thread.sleep(700);
        check(stock(76)==bread+1,"Kitchen should deliver one bread");
        pressControl(1441879);waitScreen(29);
        pressControl(852006);waitScreen(17);Thread.sleep(850);
        check(vf(game,"b",actor).get(null)==box,"Guide should lead back to Harold");
        System.out.println("WATERMILL_KITCHEN_OK flour=2 milk=2 baked=1");
    }
    static void primary()throws Exception{
        int x=i(helper,null,"left")+290,y=i(helper,null,"top")+140;
        System.out.println("HUD_TOUCH "+i(helper,null,"overlay")+" x="+x+" y="+y+
             " special="+i(game,null,"af")+" placing="+vf(game,"a",actor).get(null));
        tap(479-y,x);
    }
    static void close()throws Exception{
        int x=i(helper,null,"left")+380,y=i(helper,null,"top")+22;
        tap(479-y,x);
    }
    static int bills()throws Exception{return (Integer)method(game,"e",int.class).invoke(null);}
    static void run()throws Exception{
        init();
        synchronized(lock){
            int[] ledger=(int[])vf(game,"cc",int[].class).get(null);
            ledger[1]=9001;
        }
        open(mill,"Esperando al molino de agua");arrow();waitScreen(17);check(stage()==0,"Level gate");
        synchronized(lock){
            int[] ledger=(int[])vf(game,"cc",int[].class).get(null);
            ledger[49]=-1;
            int[] chapters={9297,9299,9301,9302,9303,9304,9305};
            for(int q=0;q<chapters.length;q++)ledger[297+q]=chapters[q];
            method(game,"X",void.class,int.class).invoke(null,18);
            vf(game,"C",int.class).setInt(null,-1);
            check(!(Boolean)method(helper,"eligible",boolean.class).invoke(null),"Ghost reveal must precede the new campaign");
            ledger[49]=9049;
            check((Boolean)method(helper,"eligible",boolean.class).invoke(null),"Original ghost and honey gates open the campaign");
            check(change(9,8),"Provide wheat");
            ledger[0]=9000;
            vf(game,"G",int.class).setInt(null,1);
            check(change(2,1) && stock(2)==2,"Provide the second milk");
        }
        Thread.sleep(400);
        if(Boolean.getBoolean("gf3.bench.foreground")){
            synchronized(lock){vf(game,"T",boolean.class).setBoolean(null,false);}
        }
        record();
        try {
            marker("LETTER");
            step(box,"La carta del tío Hal",1);
            Thread.sleep(330);
            int xp=(Integer)method(game,"x",int.class).invoke(null);
            int beforeCrates=bills(),coins=(Integer)method(game,"d",int.class).invoke(null);
            for(int pair=0;pair<3;pair++){crate(pair,false);crate(pair,true);}
            check(bills()==beforeCrates && (Integer)method(game,"d",int.class).invoke(null)==coins && coins>=0,"Crates altered saved currency");
            check((Integer)method(game,"x",int.class).invoke(null)==xp,"Harvested a crop beneath a crate");
            check(stage()==3,"Materials did not unlock construction");
            marker("BUILD");
            focus(mill);marker("RUIN");Thread.sleep(700);
            millTap();hud(1);Thread.sleep(1000);
            slideOff(i(helper,null,"left")+290,i(helper,null,"top")+140);hud(1);
            primary();hud(2);marker("TIMER");Thread.sleep(1150);
            long build=vf(engine,"building",long.class).getLong(state);
            check(build>System.currentTimeMillis()+1700000,"Real 30 minute timer");
            close();hud(0);marker("SCAFFOLD");Thread.sleep(1350);
            Class<?> imageType=Class.forName("javax.microedition.lcdui.Image");
            Object[] work=(Object[])vf(helper,"work",Array.newInstance(imageType,0).getClass()).get(null);
            check(work[0]!=null || work[1]!=null,"Worksite sprite was not drawn at the native world position");
            System.out.println("WATERMILL_WORKSITE_OK");
            synchronized(lock){vf(engine,"building",long.class).setLong(state,System.currentTimeMillis()+900000L);}
            Thread.sleep(750);
            halfBar(i(helper,null,"meterX"),i(helper,null,"meterY"));
            synchronized(lock){vf(engine,"building",long.class).setLong(state,build);}
            tapMeter();hud(2);
            check(vf(engine,"building",long.class).getLong(state)==build,"Reopening reset construction");
            primary();hud(3);marker("SKIP");Thread.sleep(950);
            int cash=bills();
            slideOff(i(helper,null,"left")+290,i(helper,null,"top")+140);hud(3);
            close();hud(2);
            check(bills()==cash,"Cancelling spent bills");
            primary();hud(3);primary();waitScreen(19);
            check("La primera molienda".equals(vf(game,"o",String.class).get(null)) &&
                  i(game,null,"eG")==26,"Hal must explain the tutorial in dialogue");
            marker("HAL_LESSON");Thread.sleep(1450);
            arrow();waitScreen(27);
            check(stage()==4 && bills()==cash-5,"Skip didn't spend 5 bills exactly once");
            recipeClose();marker("RESTORED");Thread.sleep(1550);
            Class<?> im=Class.forName("javax.microedition.lcdui.Image");
            Object[][] frames=(Object[][])vf(helper,"sprites",Array.newInstance(im,0,0).getClass()).get(null);
            int animated=0;for(Object[] variant:frames)for(Object picture:variant)if(picture!=null)animated++;
            check(animated>=3,"Restored wheel did not render multiple frames: "+animated);
            int wheat=stock(9),flour=stock(28),bread=stock(76);
            openRecipe();marker("RECIPE_LIST");Thread.sleep(850);
            recipeAction();check(stock(9)==wheat,"An unselected recipe spent wheat");
            selectRecipe();marker("HUD");Thread.sleep(1250);
            slideOff(i(helper,null,"WORK_X")+105,i(helper,null,"WORK_Y")+20);
            check(stock(9)==wheat,"Dragging started milling");
            recipeAction();marker("MILLING");Thread.sleep(1200);
            check(stock(9)==wheat-4 && stock(28)==flour,"Consumes a single batch");
            long ready=vf(engine,"ready",long.class).getLong(state);
            check(ready>System.currentTimeMillis()+600000,"Real 12-minute timer");
            recipeAction();check(stock(9)==wheat-4,"Duplicate milling");
            recipeClose();tapMeter();waitScreen(27);
            check(vf(engine,"ready",long.class).getLong(state)==ready,"Reopening reset milling");
            synchronized(lock){vf(engine,"ready",long.class).setLong(state,System.currentTimeMillis()+360000L);}
            Thread.sleep(750);
            halfBar(564,331);
            synchronized(lock){vf(engine,"ready",long.class).setLong(state,ready);}
            marker("FAST_FORWARD");
            synchronized(lock){vf(engine,"ready",long.class).setLong(state,System.currentTimeMillis()-10L);}
            Thread.sleep(1150);marker("HARVEST");
            recipeAction();check(stage()==5 && stock(28)==flour+3,"Batch pays exactly three");
            Thread.sleep(1050);recipeClose();Thread.sleep(700);
            check(vf(game,"b",actor).get(null)==find(18),"Guide should point to the manor entrance");
            System.out.println("WATERMILL_CONTROLS_OK timers=2 slides=3 kitchen=18");
            marker("BAKE_BREAD");
            bake();
            open(box,"Pan para el vecino");arrow();Thread.sleep(650);
            check(stage()==6 && stock(76)==bread,"Exactly one bread delivery");
            if(screen()==19){check(i(game,null,"eG")==26,"Epilogue must use ghost Hal");arrow();waitScreen(17);}
            focus(mill);marker("OUTRO");Thread.sleep(1650);
            method(lock,"saveNow",void.class).invoke(null);
            System.out.println("WATERMILL_TOUCH_OK crates=3 buildCost=5 stages=6 wheatSpent=4 flourReceived=3 breadDelivered=1");
        } finally {recording=false;recorder.join(1000);}
    }
    static void cold()throws Exception{
        init();
        check(stage()==6,"Campaign completion was not saved");
        openRecipe();recipeAction();
        check(vf(engine,"ready",long.class).getLong(state)>System.currentTimeMillis(),"Can mill after completing");
        System.out.println("WATERMILL_COLD_OK");
    }
}
