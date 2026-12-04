import java.lang.reflect.Method;
import java.lang.reflect.Array;
import org.recompile.mobile.Mobile;
import org.recompile.mobile.MobilePlatform;
import org.recompile.mobile.PlatformImage;

/** Seed an owned beagle, then feed it through the live touchscreen. */
final class CareProbe {
    private static Class<?> game,actor,dogs,animation;
    private static Object dog;
    private static int initialXp,feedType,cost;
    private static Method method(Class<?> cls,String name,Class<?> result,Class<?>...params) {
        return MarketProbe.method(cls,name,result,params);
    }
    private static Object get(Object obj,String field,Class<?> kind)throws Exception {
        return MarketProbe.field(actor,obj,field,kind);
    }
    private static int stat(Object obj,String field)throws Exception {return (Integer)get(obj,field,int.class);}
    private static boolean flag(Object obj,int n)throws Exception {
        return (Boolean)method(actor,"a",boolean.class,int.class).invoke(obj,n);
    }
    private static void set(Object obj,int n)throws Exception {
        method(actor,"k",void.class,int.class).invoke(obj,n);
    }
    private static int clip(Object obj)throws Exception {
        return (Integer)method(animation,"a",int.class).invoke(get(obj,"a",animation));
    }
    private static int moodFrame(Object pet)throws Exception {
        Object bubble=get(pet,"c",actor);
        return bubble==null || stat(bubble,"q")==-1 ? -1:stat(bubble,"F");
    }
    private static int count(int type)throws Exception {
        return (Integer)method(game,"c",int.class,int.class).invoke(null,type);
    }
    private static void put(int type,int amount)throws Exception {
        method(game,"q",void.class,int.class,int.class).invoke(null,type,amount);
    }
    private static void remove(int type,int amount)throws Exception {
        if(amount>0)method(game,"b",boolean.class,int.class,int.class).invoke(null,amount,type);
    }
    private static Object place(int row)throws Exception {
        Object animal=method(game,"a",actor,int.class,int.class).invoke(null,0,row);
        if(!(Boolean)method(game,"a",boolean.class,actor,int[].class,int.class,int.class)
                .invoke(null,animal,new int[2],2100,820))
            throw new AssertionError("Fixture animal cannot be placed");
        set(animal,8);set(animal,512);
        return animal;
    }
    private static void frame(Object pet,int value)throws Exception {
        method(animation,"b",void.class,int.class,int.class).invoke(get(pet,"a",animation),value,25);
    }
    private static void state(Object pet,int value)throws Exception {
        method(actor,"i",void.class,int.class).invoke(pet,value);
    }
    private static void camera(Object pet)throws Exception {
        Object camera=MarketProbe.field(game,null,"c",actor);
        method(actor,"a",void.class,int.class,int.class,int.class).invoke(camera,stat(pet,"r"),stat(pet,"s"),0);
    }
    private static void tap(int x,int y)throws Exception {
        MobilePlatform.pointerPressed(x,y);Thread.sleep(100);
        MobilePlatform.pointerReleased(x,y);Thread.sleep(160);
    }
    private static void tapPet(Object pet)throws Exception {
        Class<?> sheet=Class.forName("e",true,Mobile.getPlatform().loader);
        Object pose=get(pet,"a",animation);
        Object[] art=(Object[])MarketProbe.field(game,null,"b",Array.newInstance(sheet,0).getClass());
        int[] rect=new int[4];
        method(sheet,"a",void.class,int[].class,int.class,int.class,int.class,int.class,int.class)
            .invoke(art[stat(pet,"E")],rect,clip(pet),
                    method(animation,"b",int.class).invoke(pose),0,0,
                    MarketProbe.field(animation,pose,"a",int.class));
        int zoom=(Integer)MarketProbe.field(game,null,"B",int.class);
        int x=479-stat(pet,"v")-(rect[1]+rect[3])*zoom/200,y=stat(pet,"u")+(rect[0]+rect[2])*zoom/200;
        System.out.println("CARE ground tap "+x+","+y+" D="+stat(pet,"D")+" state="+clip(pet)+" hunger="+flag(pet,4)+" dirty="+flag(pet,256));
        tap(x,y);
    }
    private static java.awt.image.BufferedImage capture(String label)throws Exception {
        PlatformImage lcd=Mobile.getPlatform().getLcdFrontbuffer();
        java.awt.image.BufferedImage frame=new java.awt.image.BufferedImage(480,800,java.awt.image.BufferedImage.TYPE_INT_RGB);
        synchronized(lcd){frame.setRGB(0,0,480,800,lcd.getDataBuffer(),0,480);}
        javax.imageio.ImageIO.write(frame,"png",new java.io.File(label+".png"));
        return frame;
    }
    private static int[] foodPixels(Object pet,String label)throws Exception {
        Class<?> sprite=Class.forName("e",false,Mobile.getPlatform().loader);
        javax.microedition.lcdui.Image ref=javax.microedition.lcdui.Image.createImage(480,800);
        javax.microedition.lcdui.Graphics g=ref.getGraphics();
        Object bank=Array.get(MarketProbe.field(game,null,"a",Array.newInstance(sprite,0).getClass()),1);
        Method draw=method(sprite,"a",void.class,javax.microedition.lcdui.Graphics.class,
                           int.class,int.class,int.class,int.class);
        if(!MarketProbe.field(game,null,"B",int.class).equals(100))throw new AssertionError("Need 100% zoom");
        int px=stat(pet,"u")+stat(pet,"h"),py=stat(pet,"v")+stat(pet,"i");
        java.awt.image.BufferedImage actual=capture(label);
        int[] scores=new int[2];
        for(int n=0;n<2;n++) {
            g.setColor(0xFF00FF);g.fillRect(0,0,480,800);
            draw.invoke(bank,g,n==0?34:75,px,py,0);
            int[] mask=new int[480*800];
            ref.getRGB(mask,0,480,0,0,480,800);
            int seen=0,matches=0;
            for(int i=0;i<mask.length;i++){
                int col=mask[i]&0xffffff;
                if(col==0xff00ff)continue;
                seen++;
                int pixel=actual.getRGB(i%480,i/480)&0xffffff;
                if(Math.abs((pixel&255)-(col&255))<=2 && Math.abs((pixel>>8&255)-(col>>8&255))<=2 &&
                   Math.abs((pixel>>16)-(col>>16))<=2)matches++;
            }
            if(seen<30)throw new AssertionError("No reference food pixels at "+px+","+py);
            scores[n]=matches*100/seen;
        }
        System.out.println("CARE food "+label+" grain="+scores[0]+" chow="+scores[1]);
        return scores;
    }
    private static Object nearby(int row,int x,int y)throws Exception {
        Object animal=method(game,"a",actor,int.class,int.class).invoke(null,0,row);
        if(!(Boolean)method(game,"a",boolean.class,actor,int[].class,int.class,int.class)
                .invoke(null,animal,new int[2],x,y))throw new AssertionError("No fixture tile: "+row);
        set(animal,8);set(animal,512);return animal;
    }
    private static void ground(String stage,ClassLoader loader)throws Exception {
        Class<?> presentation=Class.forName("GF3Presentation",false,loader);
        Class<?> toys=Class.forName("GF3DogToys",false,loader);
        Method visible=method(toys,"ribbonActive",boolean.class);
        if(stage.equals("ground-setup")) {
            synchronized(presentation) {
                dog=place(70);camera(dog);
                method(dogs,"setStats",void.class,actor,int.class,int.class,int.class)
                      .invoke(null,dog,initialXp,4,0);
            }
            Thread.sleep(420);
        } else if(stage.equals("ground-wheel")) {
            capture("before-tap");
            for(int i=0;i<3 && !(Boolean)visible.invoke(null);i++){tapPet(dog);Thread.sleep(700);}
            if(!(Boolean)visible.invoke(null))throw new AssertionError("Live dog tap did not open wheel");
            synchronized(presentation) {frame(dog,2);}
            Thread.sleep(180);
            if(clip(dog)!=2 || stat(dog,"D")!=0)throw new AssertionError("Not idle clip 2");
            int[] food=foodPixels(dog,"wheel-dog-idle");
            if(food[0]>25 || food[1]>25)throw new AssertionError("Ground pile on adult idle while toy wheel is open");
            tap(70,760);
            if((Boolean)visible.invoke(null))throw new AssertionError("Tap outside did not close the wheel");
            System.out.println("CARE_GROUND_WHEEL_OK liveTap=yes groundPile=no");
        } else if(stage.equals("ground-puppy")) {
            Object puppy;
            synchronized(presentation) {
                puppy=nearby(69,2100,680);camera(puppy);
                if(!flag(puppy,32))throw new AssertionError("Not a puppy");
                state(puppy,0);frame(puppy,7);
            }
            Thread.sleep(310);
            if(clip(puppy)!=7 || stat(puppy,"D")!=0)throw new AssertionError("Not idle clip 7");
            int[] food=foodPixels(puppy,"puppy-idle");
            if(food[0]>25 || food[1]>25)throw new AssertionError("Ground pile on idle puppy");
            System.out.println("CARE_GROUND_PUPPY_OK groundPile=no");
        } else if(stage.equals("ground-meal")) {
            synchronized(presentation) {
                camera(dog);
                method(dogs,"productionDue",void.class,actor,int.class).invoke(null,dog,16);
                feedType=((Short)get(dog,"a",short.class)).intValue();
                cost=stat(dog,"f");
                remove(feedType,count(feedType));put(feedType,cost);
            }
            Thread.sleep(380);
            tapPet(dog);
            long end=System.currentTimeMillis()+12000;
            while(stat(dog,"D")!=3 && System.currentTimeMillis()<end)Thread.sleep(35);
            if(stat(dog,"D")!=3 || count(feedType)!=0)throw new AssertionError("Real meal was not triggered by tap");
            Thread.sleep(160);
            int[] food=foodPixels(dog,"dog-meal");
            if(food[0]>25 || food[1]<65)throw new AssertionError("Real dog meal does not draw native chow");
            System.out.println("CARE_GROUND_MEAL_OK liveTap=yes originalChow=yes siloDebit="+cost);
        } else if(stage.equals("ground-grain")) {
            Object chicken;
            synchronized(presentation) {
                chicken=nearby(5,2190,730);camera(chicken);
                method(actor,"j",void.class,int.class).invoke(chicken,4);
                int type=((Short)get(chicken,"a",short.class)).intValue(),amount=stat(chicken,"f");
                put(type,amount);
            }
            Thread.sleep(410);
            tapPet(chicken);
            long end=System.currentTimeMillis()+12000;
            while(stat(chicken,"D")!=3 && System.currentTimeMillis()<end)Thread.sleep(35);
            if(stat(chicken,"D")!=3)throw new AssertionError("Normal feeding was not triggered by tap");
            Thread.sleep(160);
            int[] food=foodPixels(chicken,"livestock-meal");
            if(food[0]<65 || food[1]>25)throw new AssertionError("Normal meal changed");
            System.out.println("CARE_GROUND_GRAIN_OK liveTap=yes originalGrain=yes");
        }
    }

    private static void petLevelIcon(Class<?> popup,java.awt.image.BufferedImage screenshot,int i,int x,int y) throws Exception {
        try(java.io.InputStream stream=popup.getResourceAsStream("/gf3-pet-level-"+i+".png")){
            if(stream==null)throw new AssertionError("Missing original pet level icon "+i);
            java.awt.image.BufferedImage icon=javax.imageio.ImageIO.read(stream);
            int matching=0,opaque=0;
            for(int py=0;py<icon.getHeight();py++)for(int px=0;px<icon.getWidth();px++){
                int q=icon.getRGB(px,py),p=screenshot.getRGB(x+px,y+py);
                if((q>>>24)!=255)continue;
                opaque++;
                if(Math.abs((q&255)-(p&255))<=2 &&
                        Math.abs((q>>8&255)-(p>>8&255))<=2 &&
                        Math.abs((q>>16&255)-(p>>16&255))<=2)matching++;
            }
            if(opaque==0 || matching*3<opaque*2)
                throw new AssertionError("Original pet level icon "+i+" visible pixels "+matching+"/"+opaque);
            System.out.println("HOME_PET_LEVEL_ICON index="+i+" pixels="+matching+"/"+opaque);
        }
    }

    static void run(String stage)throws Exception {
        ClassLoader loader=Mobile.getPlatform().loader;
        game=Class.forName("a",true,loader);actor=Class.forName("f",true,loader);
        dogs=Class.forName("GF3Dogs",true,loader);animation=Class.forName("k",true,loader);
        if(stage.startsWith("ground-")) {ground(stage,loader);return;}
        if(stage.equals("tired")) {
            synchronized(Class.forName("GF3Presentation",false,loader)) {
                dog=place(70);
                initialXp=(Integer)method(dogs,"xp",int.class,actor).invoke(null,dog);
                method(dogs,"setStats",void.class,actor,int.class,int.class,int.class)
                    .invoke(null,dog,initialXp,3,1);
                method(dogs,"refreshMood",void.class,actor).invoke(null,dog);
                if(!flag(dog,131072) || clip(dog)!=24 || moodFrame(dog)!=21)
                    throw new AssertionError("tired flag/clip/cloud "+flag(dog,131072)+"/"+clip(dog)+"/"+moodFrame(dog));
                Object camera=MarketProbe.field(game,null,"c",actor);
                method(actor,"a",void.class,int.class,int.class,int.class).invoke(camera,stat(dog,"r"),stat(dog,"s"),0);
                System.out.println("CARE_TIRED_OK clip=24 cloud=21");
            }
        } else if(stage.equals("hungry")) {
            synchronized(Class.forName("GF3Presentation",false,loader)) {
                method(dogs,"productionDue",void.class,actor,int.class).invoke(null,dog,16);
                if(!flag(dog,4) || clip(dog)!=24 || moodFrame(dog)!=19)
                    throw new AssertionError("dog hunger/clip/cloud "+flag(dog,4)+"/"+clip(dog)+"/"+moodFrame(dog));
                feedType=((Short)get(dog,"a",short.class)).intValue();
                cost=stat(dog,"f");
                if(cost<1 || feedType!=6)throw new AssertionError("dog feed "+feedType+"/"+cost);
                remove(feedType,count(feedType));
                method(actor,"t",void.class).invoke(dog);
                if(stat(dog,"D")==3 || !flag(dog,4) || count(feedType)!=0)
                    throw new AssertionError("Missing food incorrectly entered chew");
                put(feedType,cost);
                if(count(feedType)!=cost)throw new AssertionError("No dog feed in the silo");
                System.out.println("CARE_HUNGER_OK cloud=19 emptySiloNoChew=true");
            }
        } else if(stage.equals("feed") || stage.equals("feed-level2")) {
            boolean level2=stage.equals("feed-level2");
            if(level2){
                initialXp=26;
                synchronized(Class.forName("GF3Presentation",false,loader)) {
                    method(dogs,"setStats",void.class,actor,int.class,int.class,int.class).invoke(null,dog,26,3,1);
                }
            }
            long end=System.currentTimeMillis()+18000;
            for(int attempt=0;attempt<3 && flag(dog,4);attempt++) {
                Class<?> sheet=Class.forName("e",true,loader);
                Object pose=get(dog,"a",animation);
                Object[] art=(Object[])MarketProbe.field(game,null,"b",Array.newInstance(sheet,0).getClass());
                int[] rect=new int[4];
                method(sheet,"a",void.class,int[].class,int.class,int.class,int.class,int.class,int.class)
                    .invoke(art[stat(dog,"E")],rect,clip(dog),
                            method(animation,"b",int.class).invoke(pose),0,0,
                            MarketProbe.field(animation,pose,"a",int.class));
                int zoom=(Integer)MarketProbe.field(game,null,"B",int.class);
                int x=479-stat(dog,"v")-(rect[1]+rect[3])*zoom/200;
                int y=stat(dog,"u")+(rect[0]+rect[2])*zoom/200;
                System.out.println("CARE touch "+x+","+y+" state="+stat(dog,"D"));
                MobilePlatform.pointerPressed(x,y);Thread.sleep(110);
                MobilePlatform.pointerReleased(x,y);Thread.sleep(900);
            }
            boolean ate=false;
            while(System.currentTimeMillis()<end){
                if(stat(dog,"D")==3)ate=true;
                if(!flag(dog,4) && stat(dog,"D")==0 && (level2 || moodFrame(dog)==21) && (Integer)method(dogs,"xp",int.class,actor).invoke(null,dog)>initialXp)break;
                Thread.sleep(45);
            }
            if(!ate || flag(dog,4) || count(feedType)!=0 || clip(dog)!=24 || (!level2 && moodFrame(dog)!=21))
                throw new AssertionError("touch feed "+ate+" hunger="+flag(dog,4)+" stock="+count(feedType)
                                         +" clip="+clip(dog)+" cloud="+moodFrame(dog));
            System.out.println("CARE_TOUCH_FEED_OK clip=24 toyCloud=21 debit="+cost);
            if(level2){
                Class<?> popup=Class.forName("GF3PetLevel",false,loader);
                long timeout=System.currentTimeMillis()+5000;
                while((MarketProbe.field(popup,null,"active",actor)!=dog ||
                       !(Boolean)MarketProbe.field(popup,null,"entered",boolean.class)) &&
                      System.currentTimeMillis()<timeout) Thread.sleep(35);
                if(MarketProbe.field(popup,null,"active",actor)!=dog ||
                        !(Boolean)MarketProbe.field(popup,null,"entered",boolean.class) ||
                        (Integer)MarketProbe.field(popup,null,"level",int.class)!=2 ||
                        (Integer)MarketProbe.field(popup,null,"bills",int.class)!=3 ||
                        (Integer)method(dogs,"xp",int.class,actor).invoke(null,dog)!=36)
                    throw new AssertionError("Native level 2 popup missing or wrong reward");
                Thread.sleep(230);
                PlatformImage lcd=Mobile.getPlatform().getLcdFrontbuffer();
                java.awt.image.BufferedImage frame=new java.awt.image.BufferedImage(480,800,java.awt.image.BufferedImage.TYPE_INT_RGB);
                synchronized(lcd){frame.setRGB(0,0,480,800,lcd.getDataBuffer(),0,480);}
                javax.imageio.ImageIO.write(frame,"png",new java.io.File("mascota-nivel-2.png"));
                petLevelIcon(popup,frame,0,249,561);
                petLevelIcon(popup,frame,1,217,535);
                Thread.sleep(650);
                MobilePlatform.pointerPressed(68,563);Thread.sleep(110);MobilePlatform.pointerReleased(68,563);
                while(MarketProbe.field(popup,null,"active",actor)!=null && System.currentTimeMillis()<timeout)
                    Thread.sleep(35);
                if(MarketProbe.field(popup,null,"active",actor)!=null ||
                        (Integer)method(game,"a",int.class).invoke(null)!=17)
                    throw new AssertionError("Native pet upgrade modal did not return to farm");
                System.out.println("CARE_LEVEL2_OK xp=36 bills=3 originalPixels=yes");
            }
        } else if(stage.equals("roam")) {
            if(dog==null)dog=place(70);
            int sx,sy;
            synchronized(Class.forName("GF3Presentation",false,loader)) {
                method(dogs,"setStats",void.class,actor,int.class,int.class,int.class)
                    .invoke(null,dog,initialXp,9,1);
                method(dogs,"refreshMood",void.class,actor).invoke(null,dog);
                Method idle=method(dogs,"idleMotion",int.class,actor);
                Method state=method(dogs,"state",void.class,actor,int.class);
                int queued=0;
                for(int i=0;i<2000;i++) {
                    state.invoke(null,dog,0);
                    int result=(Integer)idle.invoke(null,dog);
                    if(result==50) {
                        queued++;
                        if((Integer)idle.invoke(null,dog)!=0)throw new AssertionError("Idle walk queued twice");
                    }
                }
                if(queued<300 || queued>500)throw new AssertionError("Wrong frequency of idle walk " + queued);
                sx=stat(dog,"r");sy=stat(dog,"s");
                // Start on a naturally selected walk roll to avoid waiting
                // for several full idle animation cycles in the smoke test.
                for(int attempt=0;attempt<80 && !(Boolean)get(dog,"gf3PetRoam",boolean.class);attempt++)
                    method(actor,"i",void.class,int.class).invoke(dog,0);
                if(!(Boolean)get(dog,"gf3PetRoam",boolean.class))
                    throw new AssertionError("No idle walk scheduled");
                System.out.println("CARE_ANDROID_IDLE_ROLL_OK queued="+queued+"/2000");

            }
            long end=System.currentTimeMillis()+55000;
            while(System.currentTimeMillis()<end) {
                if(stat(dog,"D")==1 && (sx!=stat(dog,"r") || sy!=stat(dog,"s"))
                        && (clip(dog)==3 || clip(dog)==4)) {
                    System.out.println("CARE_ROAM_OK x="+sx+"->"+stat(dog,"r")+" y="+sy+"->"+stat(dog,"s")
                                        +" clip="+clip(dog));
                    return;
                }
                Thread.sleep(40);
            }
            throw new AssertionError("Owned dog did not naturally walk with its compass clip");
        } else if(stage.equals("livestock")) {
            synchronized(Class.forName("GF3Presentation",false,loader)) {
                Object chicken=place(5);
                int type=((Short)get(chicken,"a",short.class)).intValue(),amount=stat(chicken,"f");
                method(actor,"j",void.class,int.class).invoke(chicken,4);
                if(moodFrame(chicken)!=14 || amount<1)throw new AssertionError("normal feed cloud");
                int old=count(type);put(type,amount);
                method(actor,"t",void.class).invoke(chicken);
                if(stat(chicken,"D")!=3 || count(type)!=old || flag(chicken,4))
                    throw new AssertionError("ordinary livestock food changed");
                System.out.println("CARE_LIVESTOCK_OK cloud=14 foodConsumed="+amount);
            }
        }
    }
}
