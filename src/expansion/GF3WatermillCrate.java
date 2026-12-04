import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;

/** Original type-22 search crate art, without native campaign ownership or rewards. */
final class GF3WatermillCrate {
    private static final int SHEET_BYTES=54695;
    private static k animation;
    private static long lastFrame;
    private static boolean unavailable;

    private GF3WatermillCrate() {}

    private static k load() {
        InputStream stream=new GF3WatermillCrate().getClass().getResourceAsStream("/gf3-watermill-crate.aspr");
        if(stream==null)return null;
        DataInputStream input=new DataInputStream(stream);
        try {
            // The archive entry type (02) is stripped by g.read before e sees it.
            if(input.readUnsignedByte()!=2)return null;
            byte[] bytes=new byte[SHEET_BYTES];
            input.readFully(bytes);
            e sheet=new e();
            sheet.a(bytes,0);
            // Native type-22 constructor uses a.b[144], animation 0, repeat -1.
            k sprite=new k(sheet,0,0);
            sprite.b(0,-1);
            return sprite;
        }catch(IOException missing){return null;}
        finally {try {input.close();}catch(IOException ignored){}}
    }

    static void draw(int x,int y,int zoom,long frameTime) {
        if(unavailable)return;
        if(animation==null) {
            animation=load();
            if(animation==null) {unavailable=true;return;}
            lastFrame=frameTime;
        }
        if(frameTime>lastFrame) {
            long elapsed=frameTime-lastFrame;
            // The farm may have been hidden behind a panel or briefly backgrounded.
            if(elapsed<250L)animation.c((int)elapsed);
            lastFrame=frameTime;
        }
        animation.a(x,y);
        animation.d(zoom);
        animation.c();
    }

    static boolean contains(int px,int py,int x,int y,int zoom) {
        // Closed crate's painted dimensions, no hit region in the blue flare.
        return px>=x-41*zoom/100 && px<x+56*zoom/100 &&
               py>=y-51*zoom/100 && py<y+25*zoom/100;
    }
}
