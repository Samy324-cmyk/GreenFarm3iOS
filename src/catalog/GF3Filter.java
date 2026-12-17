import javax.microedition.lcdui.Graphics;

/** Scale original farm modules once, then reuse their native MIDP images. */
final class GF3Filter {
    private static final int LIMIT=512;
    private static final l[] originals=new l[LIMIT],filtered=new l[LIMIT];
    private static int hand,zoom;
    private static final int[] transform={0,2,1,3,5,7,4,6};
    private static int[] columns=new int[128];
    // Interpolate in premultiplied alpha so transparent pixels don't bleed
    // black or magenta into the outline of a fence or animal.
    private static int mix(int a,int b,int weight){
        if(a==b || weight==0)return a;
        int aa=a>>>24,ab=b>>>24,alpha=aa;
        if(aa!=ab){
            int wa=aa*(256-weight),wb=ab*weight;
            alpha=(wa+wb+128)>>>8;
            if(alpha==0)return 0;
            if(wa==0)return (alpha<<24)|(b&0xffffff);
            if(wb==0)return (alpha<<24)|(a&0xffffff);
            weight=(wb<<8)/(wa+wb);
        }
        int rb=(((a&0xff00ff)*(256-weight)+(b&0xff00ff)*weight+0x800080)>>>8)&0xff00ff;
        int green=(((a&0xff00)*(256-weight)+(b&0xff00)*weight+0x8000)>>>8)&0xff00;
        return (alpha<<24)|rb|green;
    }
    static void shrink(int[] pixels,int width,int height,int w,int h){
        // Destination precedes or equals the top-left sample in both axes.
        if(columns.length<w)columns=new int[w];
        for(int x=0;x<w;x++)columns[x]=((x*256+128)*width)/w-128;
        int out=0;
        for(int y=0;y<h;y++){
            int fy=((y*256+128)*height)/h-128,wy=fy&255;
            int row=(fy>>8)*width;
            for(int x=0;x<w;x++){
                int fx=columns[x],wx=fx&255,i=row+(fx>>8);
                int top=wx==0?pixels[i]:mix(pixels[i],pixels[i+1],wx);
                if(wy!=0){
                    i+=width;
                    int bottom=wx==0?pixels[i]:mix(pixels[i],pixels[i+1],wx);
                    top=mix(top,bottom,wy);
                }
                pixels[out++]=top;
            }
        }
    }
    static int[] module(Graphics gc,l source,int[] scratch,int x,int y,int w,int h,int flags,boolean alpha,boolean draw){
        int z=a.B;
        if(zoom!=z){
            for(int i=0;i<LIMIT;i++)originals[i]=filtered[i]=null;
            zoom=z;hand=0;
        }
        if(z>50 && z<100 && draw && g.W==8192 && g.a[13][2]<0 && g.a[13][6]==0 &&
           g.l()==z && g.m()==z && w==source.a.getWidth() && h==source.a.getHeight() && !source.a.isMutable()){
            int dw=(w*z+99)/100,dh=(h*z+99)/100;
            // A single integer on the source lets us check a bounded ring
            // in constant time. Eviction never retains the old scaled image.
            int slot=source.gf3Slot;
            l sprite=originals[slot]==source?filtered[slot]:null;
            if(sprite==null){
                g.a(source,scratch,0,w,0,0,w,h);
                shrink(scratch,w,h,dw,dh);
                sprite=l.a(scratch,dw,dh,alpha);
                slot=hand;hand=(hand+1)%LIMIT;
                source.gf3Slot=slot;
                originals[slot]=source;filtered[slot]=sprite;
            }
            // e.a subtracts floor(height*z) when rotating the landscape
            // origin into the LCD. The module is ceil(height*z) wide.
            // Keep its top edge fixed, including at joints between panels.
            if(((flags&4)==0?w:h)*z%100!=0)x--;
            g.a(gc,sprite,0,0,dw,dh,transform[flags&7],x,y,20,false);
            return null;
        }
        g.a(source,scratch,0,w,0,0,w,h);
        return g.a(gc,scratch,x,y,w,h,flags,alpha,false,draw);
    }
}
