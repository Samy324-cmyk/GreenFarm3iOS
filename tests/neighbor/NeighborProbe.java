import java.lang.reflect.*;
import java.util.Arrays;
import org.recompile.mobile.Mobile;
import org.recompile.mobile.MobilePlatform;

final class NeighborProbe {
    static int coinsBeforeClaim, xpBeforeClaim, initialDistance;
    static long attackTap;

    private static int approachDistance(Class<?> enc,Class<?> actor)throws Exception {
        Object dog=read(enc,null,"dog",actor),fox=read(enc,null,"fox",actor);
        if(dog==null || fox==null)throw new AssertionError("Predator visit not loaded");
        int dx=(Integer)read(actor,fox,"r",int.class)-(Integer)read(actor,dog,"r",int.class);
        int dy=(Integer)read(actor,fox,"s",int.class)-(Integer)read(actor,dog,"s",int.class);
        return Math.max(Math.abs(dx),Math.abs(dy));
    }
    private static void tap(int x,int y)throws Exception{
        MobilePlatform.pointerPressed(x,y);
        Thread.sleep(105);
        MobilePlatform.pointerReleased(x,y);
        Thread.sleep(480);
    }
    private static int screen(Class<?> game)throws Exception{
        return (Integer)invoke(game,"a",int.class,new Class[]{});
    }
    private static void awaitScreen(Class<?> game,int id)throws Exception{
        long end=System.currentTimeMillis()+10000;
        while(screen(game)!=id && System.currentTimeMillis()<end)Thread.sleep(50);
        if(screen(game)!=id){
            org.recompile.mobile.PlatformImage lcd=Mobile.getPlatform().getLcdFrontbuffer();
            java.awt.image.BufferedImage img=new java.awt.image.BufferedImage(480,800,java.awt.image.BufferedImage.TYPE_INT_RGB);
            synchronized(lcd){img.setRGB(0,0,480,800,lcd.getDataBuffer(),0,480);}
            javax.imageio.ImageIO.write(img,"png",new java.io.File("pantalla-inesperada.png"));
            throw new AssertionError("Expected screen "+id+", got "+screen(game)+
                " F="+read(game,null,"F",int.class)+" target="+read(game,null,"fK",int.class)+
                " ai="+read(game,null,"ai",int.class)+" af="+read(game,null,"af",int.class)+
                " s/t="+read(game,null,"s",boolean.class)+"/"+read(game,null,"t",boolean.class)+
                " load="+read(game,null,"aj",int.class)+"/"+read(game,null,"ak",int.class)+
                " t/u="+read(game,null,"t",String.class)+"/"+read(game,null,"u",String.class)+
                " queue="+Arrays.toString((int[])read(game,null,"h",int[].class)));
        }
        Thread.sleep(250);
    }
    private static void control(Class<?> game,int... ids)throws Exception{
        for(int id:ids)for(int[] h:(int[][])read(game,null,"i",int[][].class))
            if(h[5]==id && h[2]>0 && h[3]>0){tap(479-h[1]-h[3]/2,h[0]+h[2]/2);return;}
        throw new AssertionError("No touch control "+Arrays.toString(ids));
    }
    private static Object mailbox(Class<?> actor)throws Exception{
        Object[] layers=(Object[])read(actor,null,"a",Array.newInstance(actor,0).getClass());
        for(int layer=0;layer<2;layer++)for(Object f=layers[layer];f!=null;f=read(actor,f,"a",actor))
            if((Integer)read(actor,f,"q",int.class)==50 && (Integer)read(actor,f,"y",int.class)==15)return f;
        throw new AssertionError("No mailbox on home farm");
    }
    static Class<?> type(String name) throws Exception {
        return Class.forName(name,true,Mobile.getPlatform().loader);
    }
    static Object read(Class<?> c,Object target,String name,Class<?> t) throws Exception {
        return MarketProbe.field(c,target,name,t);
    }
    static Object invoke(Class<?> c,String name,Class<?> result,Class<?>[] types,Object... args) throws Exception {
        return MarketProbe.method(c,name,result,types).invoke(null,args);
    }
    private static void guidePixels(boolean shown,int left,int top,int right,int bottom) throws Exception {
        Thread.sleep(230); // Capture the composited FreeJ2ME frame, not just the control flags.
        org.recompile.mobile.PlatformImage lcd=Mobile.getPlatform().getLcdFrontbuffer();
        int blue=0;
        synchronized(lcd){
            int[] pixels=lcd.getDataBuffer();
            for(int y=top;y<bottom;y++)for(int x=left;x<right;x++){
                int rgb=pixels[480*y+x]&0xffffff;
                if(rgb==0x0065e2 || rgb==0x006bf1)blue++;
            }
        }
        if((blue>25)!=shown)throw new AssertionError("Harold guide expected "+shown+", bluePixels="+blue);
    }
    static void run(String op) throws Exception {
        Class<?> game=type("a"),actor=type("f"),enc=type("GF3Neighbor");
        if (op.equals("seed")) {
            Object own=invoke(game,"a",actor,new Class[]{int.class,int.class},0,72);
            invoke(game,"a",void.class,new Class[]{actor,boolean.class},own,false);
            invoke(game,"fI",void.class,new Class[]{});
            Class<?> petNames=type("GF3PetNames");
            ((String[])read(petNames,null,"names",String[].class))[2]="Sol";
            MarketProbe.variable(petNames,"pending",actor).set(null,null);
            if(screen(game)==49)control(game,(29<<16)|10);
            if(screen(game)==19)control(game,262148,262155);
            awaitScreen(game,17);
            invoke(game,"X",void.class,new Class[]{int.class},10);
            // The mailbox belongs to the earlier quest 9002.
            int[] done=(int[])read(game,null,"cc",int[].class);
            for(int i=0;i<done.length;i++) if(done[i]==-1) {done[i]=9002;break;}
            // The APK makes this visit available after the two dog quests.
            // Otherwise the level-10 adoption interrupts the reward pickup.
            done[297]=9297;
            done[298]=9299;
            invoke(game,"f",void.class,new Class[]{int.class,int.class,boolean.class},299,0,false);
            ((int[])read(game,null,"cb",int[].class))[0]=2;
            int[][] neighbors=(int[][])read(game,null,"e",int[][].class);
            neighbors[0][5]=0;neighbors[0][2]|=16;
            long[] visitTimes=((long[][])read(game,null,"a",long[][].class))[0];
            visitTimes[0]=visitTimes[3]=System.currentTimeMillis()/1000L;
            String title=((String[])read(game,null,"i",String[].class))[0];
            if (!"Problemas con los depredadores".equals(title)) throw new AssertionError(title);
        } else if(op.equals("mail")){
            awaitScreen(game,19);
            if(!(Boolean)read(enc,null,"mailboxPrompted",boolean.class))
                throw new AssertionError("The guide did not send the player to the mailbox");
            control(game,262148,262155);
            awaitScreen(game,17);
            Thread.sleep(500);
            Object box=mailbox(actor);
            int u=(Integer)read(actor,box,"u",int.class),v=(Integer)read(actor,box,"v",int.class);
            tap(479-v+32,u);
            awaitScreen(game,38);
            guidePixels(true,320,106,389,185);
            System.out.println("HAROLD_MAIL_OK");
        } else if(op.equals("reopen")) {
            if(screen(game)==19)control(game,262148,262155);
            awaitScreen(game,17);
            Object box=mailbox(actor);
            int u=(Integer)read(actor,box,"u",int.class),v=(Integer)read(actor,box,"v",int.class);
            tap(479-v+32,u);
            awaitScreen(game,38);
            guidePixels(false,320,106,389,185);
            System.out.println("NEIGHBOR_NO_GUIDE_AFTER_REWARD");
        } else if(op.equals("regular-edwina")) {
            short[][][] panels=(short[][][])read(game,null,"a",short[][][].class);
            short[] title=panels[9][24];
            tap(479-249,title[2]+title[5]/2);
            awaitScreen(game,37);
            if((Integer)read(game,null,"eS",int.class)!=1)throw new AssertionError("Expected Edwina");
            Class<?> visits=type("GF3VisitPredators");
            if(!(Boolean)invoke(visits,"offered",boolean.class,new Class[]{int.class},1))
                throw new AssertionError("Edwina's ordinary offer was hidden");
            guidePixels(false,24,610,91,688);
            tap(479-423,388);
            awaitScreen(game,38); // Ordinary help requests still accept a real No tap.
            guidePixels(false,320,106,389,185);
            System.out.println("NEIGHBOR_ORDINARY_REQUEST_OK");
        } else if(op.equals("harold")){
            short[][][] panels=(short[][][])read(game,null,"a",short[][][].class);
            short[] title=panels[9][13];
            tap(479-249,title[2]+title[5]/2);
            awaitScreen(game,37);
            if((Integer)read(game,null,"eS",int.class)!=0)throw new AssertionError("Wrong neighbor");
            guidePixels(true,24,610,91,688);
            tap(479-423,550);
            awaitScreen(game,36);
            Thread.sleep(450);
            int energy=((int[][])read(game,null,"e",int[][].class))[0][5];
            if(energy!=0)throw new AssertionError("Guided visit changed empty energy "+energy);
            Class<?> visits=type("GF3VisitPredators");
            Object marker=read(visits,null,"petMarker",actor);
            if(marker==null || (Boolean)MarketProbe.method(actor,"a",boolean.class,int.class).invoke(marker,8))
                throw new AssertionError("Harold's pet marker was visible before the player acts");
            Object[] layers=(Object[])read(actor,null,"a",Array.newInstance(actor,0).getClass());
            for(int layer=0;layer<2;layer++)for(Object f=layers[layer];f!=null;f=read(actor,f,"a",actor))
                if((Integer)read(actor,f,"J",int.class)==2074 &&
                   (Boolean)MarketProbe.method(actor,"a",boolean.class,int.class).invoke(f,8))
                    throw new AssertionError("A wolf was visible in Harold's scripted fox encounter");
            System.out.println("HAROLD_VISIT_OK energy=0 dormantMarkersHidden=true");
        } else if (op.equals("onset")) {
            Object fox=read(enc,null,"fox",actor);
            Object marker=read(type("GF3VisitPredators"),null,"petMarker",actor);
            int dx=(Integer)read(actor,fox,"r",int.class)-(Integer)read(actor,marker,"r",int.class);
            int dy=(Integer)read(actor,fox,"s",int.class)-(Integer)read(actor,marker,"s",int.class);
            initialDistance=Math.max(Math.abs(dx),Math.abs(dy));
            attackTap=System.nanoTime();
        } else if (op.equals("fast")) {
            long deadline=attackTap+1800000000L,now=System.nanoTime();
            int step=(Integer)read(enc,null,"step",int.class);
            while(step<2 && now<deadline){
                Thread.sleep(8);step=(Integer)read(enc,null,"step",int.class);now=System.nanoTime();
            }
            int first=approachDistance(enc,actor);
            Object own=read(enc,null,"dog",actor);
            if((Integer)read(actor,own,"J",int.class)!=2072)
                throw new AssertionError("Visited farm did not use the player's shepherd");
            System.out.println("HAROLD_OWN_DOG_OK id=2072");
            if(initialDistance>180 && first>=initialDistance/2)
                throw new AssertionError("Dog did not jump toward the neighbor's fox: "+initialDistance+" -> "+first);
            while(step<3 && now<deadline){
                Thread.sleep(8);step=(Integer)read(enc,null,"step",int.class);now=System.nanoTime();
            }
            if(step!=3)throw new AssertionError("Dog did not start the fight promptly: "+step);
            System.out.println("NEIGHBOR_APPROACH_OK distance="+initialDistance+"->"+first+" ms="+((now-attackTap)/1000000));
        } else if (op.equals("wait-message")) {
            long end = System.currentTimeMillis() + 18000;
            while (((Integer)read(enc,null,"step",int.class)!=5 ||
                (Integer)invoke(game,"a",int.class,new Class[]{})!=19) && System.currentTimeMillis()<end)
                Thread.sleep(40);
            if (((Integer)read(enc,null,"step",int.class))!=5 ||
                (Integer)invoke(game,"a",int.class,new Class[]{})!=19 ||
                ((boolean[])read(game,null,"j",boolean[].class))[0])
                throw new AssertionError("Before acknowledgment: step="+read(enc,null,"step",int.class)+
                    " menu="+invoke(game,"a",int.class,new Class[]{})+
                    " objective="+((boolean[])read(game,null,"j",boolean[].class))[0]);
        } else if (op.equals("expect-done")) {
            if (!((boolean[])read(game,null,"j",boolean[].class))[0] ||
                ((int[])read(game,null,"cb",int[].class))[0]!=3)
                throw new AssertionError("Victory did not complete the objective");
            System.out.println("NEIGHBOR_OK");
        } else if (op.equals("expect-reward")) {
            if ((Integer)read(game,null,"F",int.class)!=0 ||
                (Integer)invoke(game,"a",int.class,new Class[]{})!=26 ||
                ((int[])read(game,null,"bD",int[].class))[0]!=9301)
                throw new AssertionError("Expected quest reward on the home farm");
            coinsBeforeClaim=(Integer)invoke(game,"d",int.class,new Class[]{});
            xpBeforeClaim=(Integer)invoke(game,"x",int.class,new Class[]{});
        } else if (op.equals("expect-claimed")) {
            int coins=(Integer)invoke(game,"d",int.class,new Class[]{});
            int xp=(Integer)invoke(game,"x",int.class,new Class[]{});
            if (coins-coinsBeforeClaim!=300 || xp-xpBeforeClaim!=10 ||
                    ((int[])read(game,null,"cc",int[].class))[299]!=9301 ||
                    ((int[])read(game,null,"bD",int[].class))[0]==9301)
                throw new AssertionError("Rewards/ledger "+coinsBeforeClaim+"->"+coins+
                    " XP "+xpBeforeClaim+"->"+xp);
            int energy=((int[][])read(game,null,"e",int[][].class))[0][5];
            if(energy!=0)throw new AssertionError("Guided visit spent or refilled energy "+energy);
            System.out.println("NEIGHBOR_REWARD_OK coins=300 xp=10");
        }
        StringBuilder line=new StringBuilder("NEIGHBOR ").append(op).append(" menu=")
            .append(invoke(game,"a",int.class,new Class[]{})).append(" farm=")
            .append(read(game,null,"F",int.class)).append(" step=").append(read(enc,null,"step",int.class))
            .append(" quest=").append(Arrays.toString((int[])read(game,null,"cb",int[].class)));
        for (String n:new String[]{"fox","dog"}) {
            Object pet=read(enc,null,n,actor);
            if (pet!=null) {
                line.append(" ").append(n).append("=");
                for(String part:new String[]{"D","r","s","u","v"})
                    line.append(read(actor,pet,part,int.class)).append("/");
            }
        }
        System.out.println(line);
    }
}
