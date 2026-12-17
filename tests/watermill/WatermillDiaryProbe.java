import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Paths;
import java.util.Arrays;
import javax.imageio.ImageIO;
import org.recompile.mobile.Mobile;
import org.recompile.mobile.MobilePlatform;
import org.recompile.mobile.PlatformImage;

/** Touch the physical diary and verify that its projected card never replaces
 * the original fourth card in native storage. The campaign itself is tested
 * independently through physical touch in WatermillGameplay. */
final class WatermillDiaryProbe {
    private static Class<?> game,handler,mill,stateClass;
    private static Object state;
    private static final int ORDINARY_ROW=13;
    private static final int[] CARDS={9310,9311,9312,9313,9314,9315,9316,9317,9318,9319,9320,9321};
    private static final int[] FRAMES={18,19,20,21,22,23,24,25,26,27,28,29};
    private static final String[] TITLES={
        "La carta del t\u00edo Hal","Materiales para el molino","Manos a la obra",
        "Que vuelva a correr el agua","La primera molienda","Pan para el vecino",
        "Un frasco para Harold","El cuaderno de Hal","Harina para la mansión",
        "El telar de Hal","Un suéter para Walt","Pies calientitos"
    };

    private static Method method(Class<?> c,String name,Class<?> rt,Class<?>... p){
        return MarketProbe.method(c,name,rt,p);
    }
    private static Field field(Class<?> c,String name,Class<?> t)throws Exception{return MarketProbe.variable(c,name,t);}
    private static int[] ints(String n)throws Exception{return (int[])field(game,n,int[].class).get(null);}
    private static int nativeNumber(String name)throws Exception{
        return (Integer)method(game,name,int.class).invoke(null);
    }
    private static int screen()throws Exception{return nativeNumber("a");}
    private static void economy(int level)throws Exception{
        yes(nativeNumber("f")==level && nativeNumber("d")==4220 && nativeNumber("e")==245,
            "Incorrect level/wallet: "+nativeNumber("f")+" / "+nativeNumber("d")+" / "+nativeNumber("e"));
    }
    private static void yes(boolean ok,String error){if(!ok)throw new AssertionError(error);}

    static void init()throws Exception{
        ClassLoader cl=Mobile.getPlatform().loader;
        game=Class.forName("a",true,cl);
        handler=Class.forName("GF3Presentation",true,cl);
        try{
            mill=Class.forName("GF3Watermill",true,cl);
            stateClass=Class.forName("GF3WatermillState",true,cl);
            state=field(mill,"state",stateClass).get(null);
        }catch(ClassNotFoundException old){mill=null;}
    }
    private static int slot(int id)throws Exception {
        int[] rows=ints("bD");
        for(int i=0;i<rows.length;i++)if(rows[i]==id)return i;
        return -1;
    }
    private static void waitSlot(int id)throws Exception {
        for(int k=0;k<80;k++){if(slot(id)>=0)return;Thread.sleep(45);}
        throw new AssertionError("No diary card "+id+": "+Arrays.toString(ints("bD")));
    }
    private static void hit(int id)throws Exception{
        for(int[] row:(int[][])field(game,"i",int[][].class).get(null)){
            if(row[5]!=id || row[2]==0 || row[3]==0)continue;
            int across=id>=65575 && id<=65578?Math.max(6,row[3]/5):row[3]/2;
            int x=479-row[1]-across,y=row[0]+row[2]/2;
            System.out.println("DIARY_HIT "+id+" at "+x+","+y+" "+java.util.Arrays.toString(row));
            MobilePlatform.pointerPressed(x,y);Thread.sleep(105);MobilePlatform.pointerReleased(x,y);Thread.sleep(550);
            return;
        }
        throw new AssertionError("Missing UI control "+id+" screen "+screen());
    }
    private static void waitScreen(int n)throws Exception{
        for(int i=0;i<100 && screen()!=n;i++)Thread.sleep(45);
        yes(screen()==n,"Screen "+screen()+" expected "+n);
    }
    private static void snap(String path)throws Exception{
        PlatformImage lcd=Mobile.getPlatform().getLcdFrontbuffer();
        BufferedImage im=new BufferedImage(480,800,BufferedImage.TYPE_INT_RGB);
        synchronized(lcd){im.setRGB(0,0,480,800,lcd.getDataBuffer(),0,480);}
        ImageIO.write(im,"png",Paths.get(path+".png").toFile());
    }
    static void show(int n)throws Exception{
        int id=CARDS[n];
        waitSlot(id);
        waitScreen(17);
        int index=slot(id);
        String[] titles=(String[])field(game,"i",String[].class).get(null);
        yes(TITLES[n].equals(titles[index]),"Wrong localized title: "+titles[index]);
        if(n==1)yes((Integer)method(game,"p",int.class,int.class).invoke(null,ints("bI")[index])==2,
            "Diary counter did not show two retrieved crates");
        short[][][] ctl=(short[][][])field(game,"a",short[][][].class).get(null);
        for(int k=0;k<3 && screen()==17;k++){
            if(ctl[1][38][10]!=1)hit(65580);
            Thread.sleep(1250);
            yes(ctl[1][39+index][6]==FRAMES[n],"Wrong native icon for "+id+": "+ctl[1][39+index][6]);
            snap("diary-icon-"+id);
            hit(65575+index);
        }
        waitScreen(26);
        yes(field(game,"fE",int.class).getInt(null)==index,"Wrong native detail selected "+id);
        Thread.sleep(1250);
        yes(ctl[5][56][5]==new int[]{7,7,15,26,26,25,7,26,7,26,7,7}[n],"Wrong portrait for "+id);
        snap("diary-card-"+id);
        hit(327737);
        waitScreen(17);
        System.out.println("WATERMILL_DIARY_TAP "+id+" slot="+index+" frame="+FRAMES[n]);
    }
    private static void flag(int level)throws Exception{
        int[] ledger=ints("cc");
        ledger[1]=9001;ledger[49]=9049;
        int[] chapters={9297,9299,9301,9302,9303,9304,9305};
        for(int i=0;i<chapters.length;i++)ledger[297+i]=chapters[i];
        method(game,"X",void.class,int.class).invoke(null,level);
        field(game,"C",int.class).setInt(null,-1);
    }
    private static void setStage(int stage,boolean construction)throws Exception{
        synchronized(handler){
            field(stateClass,"stage",int.class).setInt(state,stage);
            field(stateClass,"materials",int.class).setInt(state,stage>=3?7:stage==1?3:0);
            field(stateClass,"building",long.class).setLong(state,construction?System.currentTimeMillis()+120000L:0L);
        }
    }
    static void seed()throws Exception{
        init();
        synchronized(handler){
            flag(17);
            for(int i=0;i<4;i++){
                method(game,"f",void.class,int.class,int.class,boolean.class).invoke(null,ORDINARY_ROW-3+i,i,true);
                ints("cb")[i]=2;
            }
            ints("bI")[3]=(Integer)method(game,"o",int.class,int.class).invoke(null,2);
            ints("bN")[3]=(Integer)method(game,"o",int.class,int.class).invoke(null,1);
            method(handler,"saveNow",void.class).invoke(null);
        }
        verifyOriginal();economy(17);
        System.out.println("WATERMILL_DIARY_ORIGINAL_SAVE_OK");
    }
    static void checkAndSave()throws Exception{
        init();
        verifyOriginal();economy(17);
        synchronized(handler){flag(18);}
        int[] stages={0,1,3,3,4,5};
        for(int n=0;n<stages.length;n++){
            setStage(stages[n],n==3);
            show(n);
        }
        synchronized(handler){method(handler,"saveNow",void.class).invoke(null);}
        economy(18);
        System.out.println("WATERMILL_DIARY_PROJECTED_SAVE_OK");
    }
    static void verifyOriginal()throws Exception{
        yes(ints("bE")[3]==ORDINARY_ROW,"Original fourth mission row lost: "+Arrays.toString(ints("bE")));
        Method counter=method(game,"p",int.class,int.class);
        yes((Integer)counter.invoke(null,ints("bI")[3])==2 && (Integer)counter.invoke(null,ints("bN")[3])==1,
            "Lost objective progress of original fourth mission");
        yes(ints("cb")[3]==2,"Lost original quest state");
    }
    static void legacy()throws Exception{
        init();verifyOriginal();economy(18);
        System.out.println("WATERMILL_DIARY_LEGACY_PRESERVED");
    }
    static void reload()throws Exception{
        init();economy(18);show(5);
        synchronized(handler){ints("cc")[303]=-1;setStage(6,false);}
        Thread.sleep(650);
        verifyOriginal();
        yes(slot(9315)<0,"Completed campaign left an orphaned journal card");
        System.out.println("WATERMILL_DIARY_RELOAD_RESTORED");
    }
}
