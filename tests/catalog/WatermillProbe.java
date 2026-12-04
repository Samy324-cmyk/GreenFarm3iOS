import java.lang.reflect.Array;
import org.recompile.mobile.Mobile;
import org.recompile.mobile.MobilePlatform;

/** Touch the map's original watermill; the deed and quest ledger use an isolated profile. */
final class WatermillProbe {
    private static int field(Class<?> c,Object obj,String name)throws Exception {
        return (Integer)MarketProbe.field(c,obj,name,int.class);
    }
    private static int screen(Class<?> game)throws Exception {
        return (Integer)MarketProbe.method(game,"a",int.class).invoke(null);
    }
    private static void tap(int x,int y)throws Exception {
        MobilePlatform.pointerPressed(x,y); Thread.sleep(110);
        MobilePlatform.pointerReleased(x,y); Thread.sleep(300);
    }
    static void run(boolean migrated, boolean scenery)throws Exception {
        ClassLoader loader=Mobile.getPlatform().loader;
        Class<?> game=Class.forName("a",true,loader),actor=Class.forName("f",true,loader);
        Class<?> lock=Class.forName("GF3Presentation",true,loader);
        Object list=Array.newInstance(actor,1);
        java.lang.reflect.Method find=MarketProbe.method(actor,"a",int.class,int.class,int.class,int.class,list.getClass(),int.class);
        find.invoke(null,0,50,27,list,1);
        if(Array.get(list,0)==null) {
            // The older fixture predates importing the Android map. Load
            // the actual packaged plot so the stock map parser creates it.
            synchronized(lock){MarketProbe.method(game,"r",void.class,int.class).invoke(null,4);}
            find.invoke(null,0,50,27,list,1);
        }
        Object mill=Array.get(list,0);

        if(mill==null || field(actor,mill,"J")!=1017)throw new AssertionError("Missing original watermill");
        Object camera=MarketProbe.field(game,null,"c",actor);
        MarketProbe.method(actor,"a",void.class,int.class,int.class,int.class)
            .invoke(camera,field(actor,mill,"r"),field(actor,mill,"s"),0);
        Thread.sleep(850);
        int x=479-field(actor,mill,"v"),y=field(actor,mill,"u");
        System.out.println("WATERMILL_ACTOR screen=" + x + "," + y);
        int[] ledger=(int[])MarketProbe.field(game,null,"cc",int[].class);
        int original=ledger[1];
        try {
            synchronized(lock){ledger[1]=-1;}
            tap(x+25,y);
            if(screen(game)!=17)throw new AssertionError("Popup before quest 9001");
            synchronized(lock){
                if(migrated){
                    // An older save can retain its farm and level without
                    // every quest flag. Suppress unrelated expansion guides.
                    for(int i=297;i<=301;i++)ledger[i]=9000+i;
                    MarketProbe.method(game,"X",void.class,int.class).invoke(null,13);
                    if(scenery) {
                        // Some old imports render the ruin but the picker
                        // drops it. Leave the actual building and art intact.
                        MarketProbe.method(actor,"l",void.class,int.class).invoke(mill,512);
                        MarketProbe.variable(game,"C",int.class).setInt(null,23);
                    }
                }else ledger[1]=9001;
            }
            Thread.sleep(800);
            if(screen(game)!=17)throw new AssertionError("Unrelated dialogue: "+
                MarketProbe.field(game,null,"p",String.class));
            if(scenery) {
                MobilePlatform.pointerPressed(x+50,y-40);
                Thread.sleep(110);
                MobilePlatform.pointerDragged(x+65,y-70);
                Thread.sleep(110);
                MobilePlatform.pointerDragged(x+82,y-120);
                MobilePlatform.pointerReleased(x+82,y-120);
                Thread.sleep(650);
                if(screen(game)!=17)throw new AssertionError("Dragging over ruins opened notice");
                x=479-field(actor,mill,"v");y=field(actor,mill,"u");
            }
            for(int offset:new int[]{45,25,65,90,5}){
                tap(x+offset,y-35);
                if(screen(game)==19)break;
            }
            if(screen(game)!=19)throw new AssertionError("Watermill popup did not open");
            String title=(String)MarketProbe.field(game,null,"o",String.class);
            String text=(String)MarketProbe.field(game,null,"p",String.class);
            if(!"Esperando al molino de agua".equals(title) ||
                !"¡No creo que tardemos mucho en restaurar el viejo molino de agua! ¡Sigue así!".equals(text))
                throw new AssertionError(title+" / "+text);
            short[][][] controls=(short[][][])MarketProbe.field(game,null,"a",short[][][].class);
            if(controls[4][30][10]!=0)throw new AssertionError("Market button shown in a plain notice");
            System.out.println("WATERMILL_DIALOG_OK originalLATAM=true migrated="+migrated+" scenery="+scenery);
        } finally {synchronized(lock){ledger[1]=original;}}
    }
    static void dismiss()throws Exception {
        ClassLoader loader=Mobile.getPlatform().loader;
        Class<?> game=Class.forName("a",true,loader),sprite=Class.forName("e",true,loader);
        short[] row=((short[][][])MarketProbe.field(game,null,"a",short[][][].class))[4][11];
        if(row[10]==0 || row[18]==0)throw new AssertionError("Watermill notice dismiss button missing");
        Object[] sheets=(Object[])MarketProbe.field(game,null,"a",Array.newInstance(sprite,0).getClass());
        int[] bounds=new int[4];
        MarketProbe.method(sprite,"a",void.class,int.class,int.class,int[].class,int.class)
            .invoke(sheets[row[5]],(int)row[6],0,bounds,0);
        tap(479-row[3]-bounds[1]-bounds[3]/2,row[2]+bounds[0]+bounds[2]/2);
        Thread.sleep(550);
        if(screen(game)!=17)throw new AssertionError("Watermill notice did not return to farm: screen="+screen(game)+
            " body="+MarketProbe.field(game,null,"p",String.class));
        System.out.println("WATERMILL_DISMISS_OK");
    }
}
