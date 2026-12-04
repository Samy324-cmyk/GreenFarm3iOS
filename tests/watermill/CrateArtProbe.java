import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import org.recompile.mobile.Mobile;

/** Compare the bridge's actual game pixels with an independent native animation. */
final class CrateArtProbe {
    static final int X=400,Y=240,W=480,H=800,BG=0x26382a;

    private static int[] pixels(Image image) {
        int[] rgb=new int[W*H];image.getRGB(rgb,0,W,0,0,W,H);return rgb;
    }

    private static void clear(Image image) {
        Graphics g=image.getGraphics();g.setColor(BG);g.fillRect(0,0,W,H);
    }

    static void run() throws Exception {
        ClassLoader loader=Mobile.getPlatform().loader;
        Class<?> game=Class.forName("a",true,loader), g=Class.forName("g",true,loader);
        Class<?> sheet=Class.forName("e",true,loader), sprite=Class.forName("k",true,loader);
        Class<?> crate=Class.forName("GF3WatermillCrate",true,loader);
        Class<?> lock=Class.forName("GF3Presentation",true,loader);
        synchronized(lock) {
            if((Integer)MarketProbe.method(game,"a",int.class).invoke(null)!=17)
                throw new AssertionError("Expected a live farm");
            Field graphics=MarketProbe.variable(g,"a",Graphics.class);
            Field flags=MarketProbe.variable(g,"W",int.class);
            Graphics before=(Graphics)graphics.get(null);int f=flags.getInt(null);
            Method draw=MarketProbe.method(crate,"draw",void.class,int.class,int.class,int.class,long.class);
            Method blend=MarketProbe.method(sprite,"c",void.class);
            Method tick=MarketProbe.method(sprite,"c",void.class,int.class);
            Method zoom=MarketProbe.method(sprite,"d",void.class,int.class);
            Constructor<?> constructor=sprite.getDeclaredConstructor(sheet,int.class,int.class);
            constructor.setAccessible(true);
            Object loaded=sheet.getDeclaredConstructor().newInstance();
            byte[] src=Files.readAllBytes(Paths.get("source-search-crate.aspr"));
            MarketProbe.method(sheet,"a",void.class,byte[].class,int.class).invoke(loaded,Arrays.copyOfRange(src,1,src.length),0);
            Object nativeAnimation=constructor.newInstance(loaded,X,Y);
            MarketProbe.method(sprite,"b",void.class,int.class,int.class).invoke(nativeAnimation,0,-1);
            Image actual=Image.createImage(W,H), expected=Image.createImage(W,H);
            int[] previous=null;
            int distinct=0;
            try {
                for(int i=0;i<12;i++) {
                    int scale=i<8?100:60;
                    clear(actual);clear(expected);
                    flags.setInt(null,0);
                    graphics.set(null,actual.getGraphics());
                    draw.invoke(null,X,Y,scale,1000L+i*60L);
                    flags.setInt(null,0);
                    graphics.set(null,expected.getGraphics());
                    if(i>0)tick.invoke(nativeAnimation,60);
                    zoom.invoke(nativeAnimation,scale);
                    blend.invoke(nativeAnimation);
                    int[] a=pixels(actual), b=pixels(expected);
                    if(!Arrays.equals(a,b))throw new AssertionError("Crate pixels differed frame "+i+" at zoom "+scale);
                    int drawn=0;
                    for(int px:a)if((px&0xffffff)!=BG)drawn++;
                    if(drawn<500)throw new AssertionError("Crate did not visibly draw at zoom "+scale+": "+drawn);
                    if(!Arrays.equals(previous,a))distinct++;
                    previous=a;
                }
            }finally {graphics.set(null,before);flags.setInt(null,f);}
            if(distinct<4)throw new AssertionError("Original animation never advanced");
            System.out.println("SEARCH_CRATE_PIXELS_OK sheet=144 clip=0 zoom=100,60 distinct="+distinct);
        }
    }
}
