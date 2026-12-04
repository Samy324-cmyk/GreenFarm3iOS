import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Paths;
import javax.microedition.media.Player;

/** Exercise the packaged WAV clock with either honest or stale MMAPI state. */
public final class AmbienceProviderProbe {
    // The compatibility probe does not start the MIDlet or its mixer thread.
    // Production GF3AudioDevice.class is extracted unchanged, only its
    // unconditional call into the native mixer is isolated here.
    private static final class Provider implements InvocationHandler {
        int state=Player.PREFETCHED, starts, stops;
        long position;
        final Player p=(Player)Proxy.newProxyInstance(Player.class.getClassLoader(),new Class<?>[]{Player.class},this);
        public Object invoke(Object target,Method method,Object[] args) {
            switch(method.getName()) {
            case "start": ++starts; state=Player.STARTED; return null;
            case "stop": ++stops; state=Player.PREFETCHED; return null;
            case "getState": return state;
            case "getMediaTime": return position;
            case "setMediaTime": return args[0];
            default: throw new AssertionError("Unexpected MMAPI call "+method);
            }
        }
    }
    public static void main(String[] args) throws Exception {
        Class<?> clock=Class.forName("GF3AudioDevice");
        Method start=clock.getDeclaredMethod("start",int.class,Player.class,byte[].class,int.class);
        Method update=clock.getDeclaredMethod("update");
        Field field=clock.getDeclaredField("ends");
        Field missed=clock.getDeclaredField("missedEnd");
        start.setAccessible(true);update.setAccessible(true);field.setAccessible(true);missed.setAccessible(true);
        byte[] wav=Files.readAllBytes(Paths.get(args[0]));
        long[] ends=(long[])field.get(null);
        Provider manic=new Provider();
        start.invoke(null,2,manic.p,wav,0);
        if(ends[2]-System.currentTimeMillis()<14800)throw new AssertionError("Not the full original recording");
        manic.position=20_000_000L;
        ends[2]=System.currentTimeMillis()-200;
        update.invoke(null);
        if(missed.getBoolean(null) || manic.starts!=2 || manic.stops!=1)
            throw new AssertionError("Ambient loop stayed silent without unrelated one-shot audio");
        Provider nativeLoop=new Provider();
        start.invoke(null,2,nativeLoop.p,wav,0);
        nativeLoop.position=158_000L; // Correct native player has already wrapped to the next cycle.
        long now=System.currentTimeMillis();
        ends[2]=now-200;
        update.invoke(null);
        if(nativeLoop.starts!=1 || nativeLoop.stops!=0 || ends[2]-now<14500)
            throw new AssertionError("A working native loop was interrupted");
        nativeLoop.state=Player.PREFETCHED; // Same as the app stopping/muting the voice.
        ends[2]=System.currentTimeMillis()-200;
        update.invoke(null);
        if(nativeLoop.starts!=1) throw new AssertionError("The stopped loop restarted");
        System.out.println("AMBIENCE_PROVIDER_OK quietReplay=true nativeLoopUnchanged=true stoppedLoopSilent=true");
    }
}

class k {
    public static void g() {}
}
