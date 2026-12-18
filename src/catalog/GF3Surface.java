import javax.microedition.lcdui.Graphics;

/** Optional native compositor. A null source reuses the last uploaded scene. */
interface GF3Surface {
    boolean init(int width,int height);
    javax.microedition.lcdui.Image atlas(int size);
    void sprites(Graphics atlas,float[] data,int length,long time);
    boolean fit(Graphics screen,Graphics source,int dx,int dy,int width,int height);
    boolean draw(Graphics screen,Graphics source,int width,int height,float x,float y,float w,float h);
}
