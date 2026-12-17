import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.game.Sprite;

/** Present the 480 by 800 touch edition on the physical LCD, including landscape LCDs. */
final class GF3Viewport {
    static final int WIDTH=480, HEIGHT=800;
    private static int deviceWidth,deviceHeight,left,top,width,height;
    private static boolean landscape;
    private static int captured,owner;
    private static boolean pinching;
    private static int midX,midY,remainderX,remainderY;
    private static long handoff;
    private static final int FARM=0,MILL=1,SHOP=2,TOYS=3;
    private static Image portrait, presented;
    private static int[] source,output,columns;

    private static int fit(int limit,int other,int sourceLimit,int sourceOther) {
        return Math.max(1,Math.min(limit,(int)((long)other*sourceLimit/sourceOther)));
    }

    private static void configure(int w,int h) {
        if(w==deviceWidth && h==deviceHeight) return;
        deviceWidth=w;deviceHeight=h;landscape=w>h;
        int sw=landscape?HEIGHT:WIDTH,sh=landscape?WIDTH:HEIGHT;
        width=fit(w,h,sw,sh);height=fit(h,w,sh,sw);
        left=(w-width)/2;top=(h-height)/2;
        if(width==sw && height==sh) {columns=null;output=null;return;}
        columns=new int[width];
        for(int x=0;x<width;x++) {
            int column=x*sw/width;
            columns[x]=landscape?column*WIDTH:column;
        }
        output=new int[width*height];
    }

    static Graphics begin(int w,int h) {
        configure(w,h);
        if(portrait==null) portrait=Image.createImage(WIDTH,HEIGHT);
        return portrait.getGraphics();
    }

    static void present(Graphics screen) {
        present(screen,null);
    }

    static void present(Graphics screen,Image nativePose) {
        Image frame=nativePose==null?portrait:nativePose;
        presented=frame;
        screen.setClip(0,0,deviceWidth,deviceHeight);
        screen.setColor(0);
        if(left>0) screen.fillRect(0,0,left,deviceHeight);
        if(top>0) screen.fillRect(0,0,deviceWidth,top);
        if(left+width<deviceWidth) screen.fillRect(left+width,0,deviceWidth-left-width,deviceHeight);
        if(top+height<deviceHeight) screen.fillRect(0,top+height,deviceWidth,deviceHeight-top-height);
        if(columns==null) {
            screen.drawRegion(frame,0,0,WIDTH,HEIGHT,landscape?Sprite.TRANS_ROT270:Sprite.TRANS_NONE,
                    left,top,Graphics.TOP|Graphics.LEFT);
            return;
        }
        // A legacy Manic screen uses a 192x320 viewport with side bars.
        // Keep its exact pixel mapping without copying 384,000 pixels to Java.
        if(!landscape && width==192 && height==320 &&
           GF3Camera.fit(screen,frame,left,top,width,height))return;
        if(source==null) source=new int[WIDTH*HEIGHT];
        frame.getRGB(source,0,WIDTH,0,0,WIDTH,HEIGHT);
        int sh=landscape?WIDTH:HEIGHT;
        boolean twoFifths=width*5==(landscape?HEIGHT:WIDTH)*2 && height*5==sh*2;
        int step=landscape?WIDTH:1;
        int last=-1;
        for(int y=0;y<height;y++) {
            int row=y*sh/height,dest=y*width;
            int offset=landscape?WIDTH-1-row:row*WIDTH;
            if(offset==last) System.arraycopy(output,dest-width,output,dest,width);
            else if(twoFifths) {
                // An inherited 240×320 LCD uses two samples per five source pixels.
                // Consume pairs directly so the VM needs no column lookup per pixel.
                int end=dest+width,index=offset;
                while(dest<end) {
                    output[dest++]=source[index];
                    output[dest++]=source[index+2*step];
                    index+=5*step;
                }
            } else for(int x=0;x<width;x++) output[dest+x]=source[offset+columns[x]];
            last=offset;
        }
        screen.drawRGB(output,0,width,left,top,width,height,false);
    }

    static synchronized void resetInput(){
        captured=0;
        owner=FARM;
        pinching=false;handoff=0;
        GF3Zoom.reset();
    }
    static synchronized void pinch(a canvas,float ratio,int x,int y,int dx,int dy){
        if(captured!=1 || owner!=FARM || g.o)return;
        int w=canvas.getWidth(),h=canvas.getHeight();
        if(w<=0 || h<=0)return;
        boolean horizontal=w>h;
        int sw=horizontal?HEIGHT:WIDTH,sh=horizontal?WIDTH:HEIGHT;
        int dw=fit(w,h,sw,sh),dh=fit(h,w,sh,sw);
        int u=(x-(w-dw)/2)*sw/dw,v=(y-(h-dh)/2)*sh/dh;
        int du=dx*sw/dw,dv=dy*sh/dh;
        if(GF3Zoom.pinchEvent(ratio,horizontal?u:v,horizontal?v:WIDTH-1-u,
                             horizontal?du:dv,horizontal?dv:-du)){
            pinching=true;midX=x;midY=y;
        }
    }
    static synchronized void pointer(a canvas,int x,int y,int phase) {
        int w=canvas.getWidth(),h=canvas.getHeight();
        if(w<=0 || h<=0 || g.o)return;
        String contact;
        try {contact=System.getProperty("com.nokia.pointer.number");}
        catch(SecurityException unavailable){contact=null;}
        boolean second="1".equals(contact);
        if(contact!=null && !second && !"0".equals(contact))return;
        int mask=second?2:1;
        // Compute the current viewport without modifying the paint buffers.
        boolean horizontal=w>h;
        int sw=horizontal?HEIGHT:WIDTH,sh=horizontal?WIDTH:HEIGHT;
        int dw=fit(w,h,sw,sh),dh=fit(h,w,sh,sw);
        int localX=x-(w-dw)/2,localY=y-(h-dh)/2;
        if(phase==0){
            // Manic promotes the remaining contact to a new primary press.
            // Only suppress that immediate press at the opposite fingertip.
            if(!second && handoff!=0){
                long dt=System.currentTimeMillis()-handoff;
                handoff=0;
                if(dt>=0 && dt<100 && Math.abs(x-remainderX)<=dw/12 && Math.abs(y-remainderY)<=dh/12)return;
            }
            if((captured&mask)!=0)resetInput();
            if(localX<0 || localX>=dw || localY<0 || localY>=dh)return;
            if(second && owner!=FARM)return;
            captured|=mask;
        }
        if((captured&mask)==0)return;
        if(phase==1){
            captured&=~mask;
            if(!second && pinching){
                pinching=false;handoff=System.currentTimeMillis();
                remainderX=2*midX-x;remainderY=2*midY-y;
            }
        }
        int u=localX*sw/dw,v=localY*sh/dh;
        x=horizontal?WIDTH-1-v:u;
        y=horizontal?u:v;
        // A menu opening or closing mid-gesture must not redirect its release
        // to a different control. Only the farm receives a second contact.
        if(!second && phase==0){
            if(GF3Watermill.pointer(x,y,phase))owner=MILL;
            else if(GF3Wheel.resourcePointer(x,y,phase))owner=SHOP;
            else if(GF3DogToys.pointer(x,y,phase))owner=TOYS;
            else owner=FARM;
            if(owner!=FARM)return;
        }else if(!second && owner!=FARM){
            if(owner==MILL)GF3Watermill.pointer(x,y,phase);
            else if(owner==SHOP)GF3Wheel.resourcePointer(x,y,phase);
            else GF3DogToys.pointer(x,y,phase);
            if(phase==1)owner=FARM;
            return;
        }
        if(phase==0) canvas.gf3PointerPressed(x,y);
        else if(phase==1) canvas.gf3PointerReleased(x,y);
        else canvas.gf3PointerDragged(x,y);
    }
}
