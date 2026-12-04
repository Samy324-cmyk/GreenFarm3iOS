import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import org.recompile.mobile.Mobile;

/** Observe real crop payouts and put only the audio pool under test load. */
final class HarvestProbe {
    private static Class<?> actor, sound, audio, game;
    private static Object lock;
    private static Field layers,next,q,x,landed;
    private static final Set<Object> items=Collections.newSetFromMap(new IdentityHashMap<Object,Boolean>());
    private static Set<Object> items() throws Exception {
        Set<Object> result=Collections.newSetFromMap(new IdentityHashMap<Object,Boolean>());
        for(Object head:(Object[])layers.get(null))
            for(Object f=head;f!=null;f=next.get(f))
                if(q.getInt(f)==47 && (x.getInt(f)==59 || x.getInt(f)==60))result.add(f);
        return result;
    }
    private static void initialize()throws Exception {
        ClassLoader loader=Mobile.getPlatform().loader;
        actor=Class.forName("f",true,loader);
        sound=Class.forName("k",true,loader);
        audio=Class.forName("GF3FarmAudio",true,loader);
        game=Class.forName("a",true,loader);
        lock=Class.forName("GF3Presentation",true,loader);
        layers=MarketProbe.variable(actor,"a",Array.newInstance(actor,0).getClass());
        next=MarketProbe.variable(actor,"a",actor);
        q=MarketProbe.variable(actor,"q",int.class);
        x=MarketProbe.variable(actor,"X",int.class);
        landed=MarketProbe.variable(actor,"e",boolean.class);
    }
    static void run(String stage)throws Exception {
        if(stage.equals("before")){
            initialize();
            synchronized(lock){
                if(!items().isEmpty())throw new AssertionError("Rewards were already on screen");
                Method load=MarketProbe.method(audio,"loadSlot",void.class,int.class);
                for(int i=15;i<20;i++)load.invoke(null,i);
            }
        }else if(stage.equals("load")){
            synchronized(lock){
                items.addAll(items());
                if(items.isEmpty())throw new AssertionError("Touch did not cut a crop and create a physical payout");
                for(Object item:items)if(landed.getBoolean(item))throw new AssertionError("Payout had already landed");
                Method play=MarketProbe.method(sound,"a",void.class,int.class,int.class,int.class,int.class,int.class);
                int volume=MarketProbe.variable(game,"at",int.class).getInt(null);
                for(int i=3;i<=7;i++)play.invoke(null,i,i+12,1,volume,2);
                System.out.println("HARVEST_PAYOUT_STARTED actualItems="+items.size());
            }
        }else if(stage.equals("landed")){
            long deadline=System.currentTimeMillis()+2500;
            do {
                synchronized(lock) {
                    for(Object item:items)if(landed.getBoolean(item)){
                        System.out.println("HARVEST_PAYOUT_LANDED kind="+x.getInt(item));
                        return;
                    }
                }
                Thread.sleep(8);
            } while (System.currentTimeMillis()<deadline);
            throw new AssertionError("No physical payout reached its landing frame");
        }else if(stage.equals("collected")){
            long deadline=System.currentTimeMillis()+5000;
            do {
                synchronized(lock) {
                    if(Collections.disjoint(items,items())){
                        System.out.println("HARVEST_PAYOUT_COLLECTED");
                        return;
                    }
                }
                Thread.sleep(12);
            } while (System.currentTimeMillis()<deadline);
            throw new AssertionError("Crop payout stayed in the world after landing");
        }
    }
}
