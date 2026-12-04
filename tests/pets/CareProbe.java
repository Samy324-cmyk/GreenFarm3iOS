import java.lang.reflect.Method;
import java.lang.reflect.Array;
import org.recompile.mobile.Mobile;
import org.recompile.mobile.MobilePlatform;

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
    static void run(String stage)throws Exception {
        ClassLoader loader=Mobile.getPlatform().loader;
        game=Class.forName("a",true,loader);actor=Class.forName("f",true,loader);
        dogs=Class.forName("GF3Dogs",true,loader);animation=Class.forName("k",true,loader);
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
        } else if(stage.equals("feed")) {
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
                if(!flag(dog,4) && stat(dog,"D")==0 && moodFrame(dog)==21 && (Integer)method(dogs,"xp",int.class,actor).invoke(null,dog)>initialXp)break;
                Thread.sleep(45);
            }
            if(!ate || flag(dog,4) || count(feedType)!=0 || clip(dog)!=24 || moodFrame(dog)!=21)
                throw new AssertionError("touch feed "+ate+" hunger="+flag(dog,4)+" stock="+count(feedType)
                                         +" clip="+clip(dog)+" cloud="+moodFrame(dog));
            System.out.println("CARE_TOUCH_FEED_OK clip=24 toyCloud=21 debit="+cost);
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
