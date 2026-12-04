import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import org.recompile.mobile.Mobile;

/** Force the next native dispatch in a real farm frame; observe PCM, not queue calls. */
final class WildlifeProbe {
    private static Class<?> game,actor,sound,audio,clock,raid;
    private static Object splashingPond;
    private static Field timer;
    private static Method call(Class<?> c,String name,Class<?> result,Class<?>... args){
        return MarketProbe.method(c,name,result,args);
    }
    private static Field field(Class<?> c,String name,Class<?> type)throws Exception{
        return MarketProbe.variable(c,name,type);
    }
    private static int stat(Object obj,String name)throws Exception{
        return field(actor,name,int.class).getInt(obj);
    }
    private static int active()throws Exception {
        int count=0;
        for(int i=3;i<=7;i++)if((Boolean)call(sound,"b",boolean.class,int.class).invoke(null,i))count++;
        return count;
    }
    private static void fill()throws Exception{
        call(audio,"stop",void.class).invoke(null);
        Thread.sleep(120);
        Method load=call(audio,"loadSlot",void.class,int.class);
        Method effect=call(audio,"effect",void.class,int.class);
        for(int i=15;i<20;i++)load.invoke(null,i);
        for(int i=15;i<20;i++)effect.invoke(null,i);
        long end=System.currentTimeMillis()+500;
        while(active()<5 && System.currentTimeMillis()<end)Thread.sleep(5);
        if(active()!=5)throw new AssertionError("Five livestock voices were not active");
    }
    static void pond()throws Exception {
        ClassLoader loader=Mobile.getPlatform().loader;
        game=Class.forName("a",true,loader);
        sound=Class.forName("k",true,loader);
        audio=Class.forName("GF3FarmAudio",true,loader);
        field(game,"R",boolean.class).setBoolean(null,true);
        field(game,"S",boolean.class).setBoolean(null,true);
        field(game,"T",boolean.class).setBoolean(null,true);
        PondProbe.checkAudio(loader,number -> {
            synchronized(Class.forName("GF3Presentation",true,loader)){
                fill();
                System.out.println("WILDLIFE_POND_"+number+" voices="+active());
            }
        });
    }
    static void run(String stage)throws Exception {
        ClassLoader loader=Mobile.getPlatform().loader;
        game=Class.forName("a",true,loader);
        actor=Class.forName("f",true,loader);
        sound=Class.forName("k",true,loader);
        audio=Class.forName("GF3FarmAudio",true,loader);
        clock=Class.forName("GF3ThiefClock",true,loader);
        raid=Class.forName("GF3HomePredator",true,loader);
        timer=field(actor,"T",int.class);
        Class<?> lock=Class.forName("GF3Presentation",true,loader);
        synchronized(lock) {
            if((Integer)call(game,"a",int.class).invoke(null)!=17)
                throw new AssertionError("Not a live farm");
            if(stage.equals("prepare")) {
                Object[] layers=(Object[])field(actor,"a",Array.newInstance(actor,0).getClass()).get(null);
                Method visible=call(actor,"l",boolean.class);
                for(Object head:layers){
                    for(Object f=head;f!=null;f=field(actor,"a",actor).get(f)){
                        if(stat(f,"q")==50 && stat(f,"y")==17){
                            if(splashingPond==null)splashingPond=f;
                            if((Boolean)visible.invoke(f)){splashingPond=f;break;}
                        }
                    }
                }
                if(splashingPond==null)throw new AssertionError("Pond actor missing");
                if(!(Boolean)visible.invoke(splashingPond)) {
                    Object camera=field(game,"c",actor).get(null);
                    // Place the existing pond marker at the camera anchor
                    // instead of changing the player's map in a test fixture.
                    field(actor,"r",int.class).setInt(splashingPond,stat(camera,"r"));
                    field(actor,"s",int.class).setInt(splashingPond,stat(camera,"s"));
                }
                if(!(Boolean)visible.invoke(splashingPond))throw new AssertionError("Pond is off camera");
                timer.setInt(splashingPond,30000);
                field(game,"R",boolean.class).setBoolean(null,true);
                field(game,"S",boolean.class).setBoolean(null,true);
                field(game,"T",boolean.class).setBoolean(null,true);
                System.out.println("WILDLIFE_READY pond="+stat(splashingPond,"r")+","+stat(splashingPond,"s"));
                return;
            }
            if(stage.equals("mute")){
                field(game,"S",boolean.class).setBoolean(null,false);
                call(audio,"stop",void.class).invoke(null);
            }else{
                fill();
            }
            System.out.println("WILDLIFE_"+stage.toUpperCase()+" voices="+active());
            if(stage.equals("airborne")){
                Object[] layers=(Object[])field(actor,"a",Array.newInstance(actor,0).getClass()).get(null);
                Object flock=null;
                for(Object head:layers)
                    for(Object f=head;f!=null;f=field(actor,"a",actor).get(f))
                        if(stat(f,"q")==34 && stat(f,"y")==2 && stat(f,"E")==157)flock=f;
                if(flock==null)throw new AssertionError("Airborne duck actor missing");
                Object camera=field(game,"c",actor).get(null);
                for(String position:new String[]{"r","s"})
                    field(actor,position,int.class).setInt(flock,stat(camera,position)+120);
                field(actor,"D",int.class).setInt(flock,0); // Freeze within this one-frame mixer stress test.
                field(actor,"o",boolean.class).setBoolean(flock,false);
                field(game,"c",boolean.class).setBoolean(null,false);
                timer.setInt(splashingPond,0);
                Method tick=call(actor,"a",void.class);
                for(int i=0;i<3;i++)tick.invoke(null);
                if(!field(actor,"o",boolean.class).getBoolean(flock) || timer.getInt(splashingPond)>=0)
                    throw new AssertionError("One of the two native wildlife actors didn't dispatch");
                long end=System.currentTimeMillis()+650;
                Method playing=call(sound,"b",boolean.class,int.class);
                while((!(Boolean)playing.invoke(null,8) || !(Boolean)playing.invoke(null,12)) &&
                        System.currentTimeMillis()<end)Thread.sleep(5);
                if(!(Boolean)playing.invoke(null,8) || !(Boolean)playing.invoke(null,12))
                    throw new AssertionError("Visible ducks and fish splash did not overlap");
                System.out.println("WILDLIFE_CHANNEL 12");
                System.out.println("WILDLIFE_OVERLAP channels=8,12");
                return;
            }
            if(stage.equals("wolf") || stage.equals("fox")){
                int row=stage.equals("wolf")?74:73;
                field(clock,"row",int.class).setInt(null,row);
                field(clock,"x",int.class).setInt(null,stat(splashingPond,"r"));
                field(clock,"y",int.class).setInt(null,stat(splashingPond,"s"));
                call(raid,"farm",boolean.class,int.class).invoke(null,2);
                Object enemy=field(raid,"fox",actor).get(null);
                if(enemy==null || stat(enemy,"J")!=2000+row)
                    throw new AssertionError("Native raid did not reveal actor "+row);
                System.out.println("WILDLIFE_RAID_ACTOR "+stat(enemy,"J"));
                // Reset only the seeded encounter in this disposable profile.
                call(raid,"reset",void.class).invoke(null);
                call(clock,"clearEncounter",void.class).invoke(null);
            }else{
                timer.setInt(splashingPond,0);
                // Same world-tick entry point that runs on all normal frames.
                call(actor,"a",void.class).invoke(null);
                if(timer.getInt(splashingPond)>=0)throw new AssertionError("Native pond animation did not start");
            }
            int channel=stage.equals("duck")?8:10;
            Method playing=call(sound,"b",boolean.class,int.class);
            if(!stage.equals("mute")) {
                long end=System.currentTimeMillis()+650;
                while(!(Boolean)playing.invoke(null,channel) && System.currentTimeMillis()<end)Thread.sleep(5);
                if(!(Boolean)playing.invoke(null,channel))
                    throw new AssertionError("Dedicated channel not playing: "+channel);
                System.out.println("WILDLIFE_CHANNEL "+channel);
                if(stage.equals("wolf")) {
                    // The MIDlet's hide-notify and exit use the same stop route.
                    call(audio,"stop",void.class).invoke(null);
                    end=System.currentTimeMillis()+450;
                    while((Boolean)playing.invoke(null,channel) && System.currentTimeMillis()<end)Thread.sleep(5);
                    if((Boolean)playing.invoke(null,channel))throw new AssertionError("Wolf channel survived stop");
                    System.out.println("WILDLIFE_STOP channel="+channel);
                }
            }else if((Boolean)playing.invoke(null,8) || (Boolean)playing.invoke(null,10) ||
                     (Boolean)playing.invoke(null,12))
                throw new AssertionError("Wildlife audible after disabling effects");
        }
    }
}
