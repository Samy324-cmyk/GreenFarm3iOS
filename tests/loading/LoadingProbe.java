import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;
import org.recompile.mobile.MobilePlatform;
import org.recompile.mobile.PlatformImage;

/** Compare the rendered title with an actual screenshot from the unmodified APK. */
final class LoadingProbe {
    private static Method menu;
    private static volatile boolean verified, centered;
    private static BufferedImage reference;
    private static BufferedImage spanish;
    private static final int LOADING_X=342, LOADING_Y=379, OPAQUE_LOADING_PIXELS=2076;

    static void prepare(String file, String game) throws Exception {
        reference = ImageIO.read(new File(file));
        if (reference.getWidth() != 800 || reference.getHeight() != 480)
            throw new AssertionError("Unexpected reference size");
        // These RGBA digests come from an independent alpha composition of the
        // Android font frames over transparency using the original LATAM text.
        try (ZipFile jar=new ZipFile(game)) {
            spanish=originalGlyphs(jar,"cargando.png",118,27,
                "cdfbc2a909f612c734c62f52e5d18d2ce3763ad0a205ccc4e1de08423f61f3c8");
            originalGlyphs(jar,"copyright.png",218,23,
                "4708fc25853d98634c8bf74bfa947dedff3509cd043e8e683e1e98b78efdaf43");
        }
    }

    private static BufferedImage originalGlyphs(ZipFile jar,String name,int width,int height,
                                                String expected) throws Exception {
        BufferedImage art;
        try (InputStream data=jar.getInputStream(jar.getEntry(name))) {
            art=ImageIO.read(data);
        }
        if (art.getWidth()!=width || art.getHeight()!=height) throw new AssertionError(name+" bounds");
        MessageDigest hash=MessageDigest.getInstance("SHA-256");
        for (int y=0;y<height;y++) for (int x=0;x<width;x++) {
            int pixel=art.getRGB(x,y);
            hash.update((byte)(pixel>>16));
            hash.update((byte)(pixel>>8));
            hash.update((byte)pixel);
            hash.update((byte)(pixel>>24));
        }
        if (!expected.equals(HexFormat.of().formatHex(hash.digest()))) throw new AssertionError(name+" glyphs");
        return art;
    }

    private static int spanishInk(BufferedImage lcd) {
        int hits=0;
        for (int y=0;y<spanish.getHeight();y++) for (int x=0;x<spanish.getWidth();x++) {
            int glyph=spanish.getRGB(x,y);
            if ((glyph>>>24)==255 && glyph==lcd.getRGB(LOADING_X+x,LOADING_Y+y)) hits++;
        }
        return hits;
    }

    private static void observeStartupLogo(BufferedImage lcd) throws java.io.IOException {
        int left=800,top=480,right=-1,bottom=-1,white=0;
        for(int y=0;y<480;y++) for(int x=0;x<800;x++) {
            int rgb=lcd.getRGB(x,y);
            if(((rgb>>>16)&255)<175 || ((rgb>>>8)&255)<175 || (rgb&255)<175) continue;
            left=Math.min(left,x);top=Math.min(top,y);
            right=Math.max(right,x);bottom=Math.max(bottom,y);white++;
        }
        // The blue startup background is excluded. Measure the entire mark,
        // including the original word below the emblem.
        if(white<52000 || white>58000) return;
        ImageIO.write(lcd,"png",new File("gameloft.png"));
        if(Math.abs(left+right-799)<=2 && Math.abs(top+bottom-479)<=4) {
            System.out.println("GAMELOFT_CENTERED bounds="+left+","+top+".."+right+","+bottom+" white="+white);
            centered=true;
        }
    }

    static void observe(MobilePlatform platform) {
        if ((verified && centered) || platform.loader == null) return;
        try {
            if (menu == null) {
                for (Method method : Class.forName("a",false,platform.loader).getDeclaredMethods()) {
                    if (method.getName().equals("a") && method.getParameterCount()==0 && method.getReturnType()==int.class) {
                        method.setAccessible(true);
                        menu=method;
                        break;
                    }
                }
            }
            if (menu == null) return;
            int screen=(Integer)menu.invoke(null);
            if ((screen!=2 && screen!=4) || (screen==2 && centered) ||
                    (screen==4 && verified)) return;
            PlatformImage lcd=platform.getLcdFrontbuffer();
            BufferedImage result=new BufferedImage(800,480,BufferedImage.TYPE_INT_RGB);
            synchronized(lcd) {
                int[] pixels=lcd.getDataBuffer();
                for (int y=0;y<480;y++) for (int x=0;x<800;x++)
                    result.setRGB(x,y,pixels[x*480+479-y]);
            }
            if (screen==2) {observeStartupLogo(result);return;}
            // The APK's EGL surface uses 16-bit display colors. The JAR retains its
            // source texture colors. Compare positions including every edge of the logo.
            int maximum=0, footerMaximum=0;
            long error=0, footerError=0;
            for (int y=0;y<480;y++) for (int x=0;x<800;x++) {
                // The Android reference has an English status and a dynamic bar.
                if (y>=375 && y<440) continue;
                int android=reference.getRGB(x,y), midp=result.getRGB(x,y);
                for (int shift=0;shift<=16;shift+=8) {
                    int delta=Math.abs(((android>>shift)&255)-((midp>>shift)&255));
                    if (y<375) {
                        maximum=Math.max(maximum,delta);
                        error+=delta;
                    } else {
                        footerMaximum=Math.max(footerMaximum,delta);
                        footerError+=delta;
                    }
                }
            }
            int ink=spanishInk(result);
            ImageIO.write(result,"png",new File("carga.png"));
            if (maximum<=24 && error<=6L*800*375*3 && footerMaximum<=24 &&
                    footerError<=6L*800*40*3 && ink==OPAQUE_LOADING_PIXELS) {
                System.out.println("LOADING_OK pixels=332000 artMax="+maximum+
                        " artMean="+error/(3.0*800*375)+" footerMax="+footerMaximum+
                        " footerMean="+footerError/(3.0*800*40)+" spanishOpaque="+ink);
                verified=true;
            }
        } catch (ReflectiveOperationException | java.io.IOException failure) {
            throw new AssertionError(failure);
        }
    }

    static void await() throws Exception {
        long end=System.nanoTime()+45_000_000_000L;
        while ((!verified || !centered) && System.nanoTime()<end) Thread.sleep(100);
        if (!centered) throw new AssertionError("The native Gameloft logo was not centered");
        if (!verified) throw new AssertionError("The original loading artwork was not shown");
    }
}
