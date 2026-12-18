import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/** Keep one full-resolution world in Manic. Only the camera window is filtered.
 * Game state, hit testing and the interface always use the logical viewport. */
final class GF3Camera {
    // Extra margin at 50% lets the same full-size texture follow a drag.
    static final int W=1728,H=1040;
    private static GF3Surface surface;
    private static Image scene;
    private static Graphics buffer;
    private static boolean attempted;
    private static int[] map;
    private static int left,top;
    private static int lastX,lastY,lastZoom;
    private static volatile int projecting;
    private static GF3Sprites sprites;
    static Graphics batch;
    private static boolean cached,clean;
    private static boolean ready,resident;
    private static long poseTime;
    private static f[] actors=new f[256];
    private static int[] pose=new int[512];
    private static int count;

    static boolean enabled(){return surface!=null;}
    static boolean fit(Graphics screen,Image src,int dx,int dy,int width,int height){
        return surface!=null && surface.fit(screen,src.getGraphics(),dx,dy,width,height);
    }
    static int level(){return projecting!=0?lastZoom:a.B;}
    static int x(){return projecting!=0?lastX:a.camera.r;}
    static int y(){return projecting!=0?lastY:a.camera.s;}
    static void start(){
        if(attempted || a.B==50)return;
        attempted=true;
        try{
            Class.forName("pl.zb3.freej2me.bridge.gles2.GLES2");
            GF3Surface gpu=(GF3Surface)Class.forName("GF3Gles").newInstance();
            if(!gpu.init(480,800))return;
            scene=Image.createImage(H,W);
            buffer=scene.getGraphics();
            sprites=new GF3Sprites(gpu);
            surface=gpu;
        }catch(Exception unavailable){}
        catch(Error unsupported){}
    }
    static void prepare(Graphics gc,int x,int y,int layer){
        if(!enabled())k.a(gc,x,y,layer);
    }
    private static void project(){
        count=0;
        for(int i=0;i<5;i++){
            for(f p=f.actors[i];p!=null;p=p.next){
                if(p.q==10 || p.q==13 || p==a.camera)continue;
                // Leave remote actors in logical coordinates. Allow a wide
                // margin for tall sprites whose anchor lies outside the view.
                if(p.r<left-640 || p.r>left+W+640 || p.s<top-640 || p.s>top+H+640)continue;
                if(count==actors.length){
                    f[] more=new f[count*2];
                    int[] xy=new int[count*4];
                    System.arraycopy(actors,0,more,0,count);
                    System.arraycopy(pose,0,xy,0,count*2);
                    actors=more;pose=xy;
                }
                actors[count]=p;
                pose[2*count]=p.u;pose[2*count+1]=p.v;
                count++;
                p.f();
            }
        }
    }
    private static void restore(){
        while(count>0){
            f p=actors[--count];
            p.u=pose[2*count];p.v=pose[2*count+1];
            actors[count]=null;
        }
    }
    private static int origin(int previous,float camera,float width,int full,int limit,boolean reset){
        if(!reset && camera>=previous && camera+width<=previous+full)return previous;
        return Math.max(0,Math.min(limit-full-1,(int)(camera+(width-full)*.5f)));
    }
    static boolean crop(Graphics dest,float level,float x,float y){
        if(!ready || surface==null || level<50 || map!=k.state[0])return false;
        float s=100f/level,w=800*s,h=480*s;
        float u=Math.max(0,Math.min(map[2]*72-w,x*s))-left;
        float v=Math.max(0,Math.min(map[3]*36-h,y*s))-top;
        if(u< -1 || u+w>W+1 || v< -1 || v+h>H+1)return false;
        return show(dest,H-v-h,u,h,w);
    }
    private static boolean show(Graphics dest,float x,float y,float w,float h){
        // At native scale a region copy is pixel-exact and needs no GPU upload.
        if(!cached && w==480 && h==800 && x>=0 && y>=0 && x+w<=H && y+h<=W){
            dest.drawRegion(scene,(int)(x+.5f),(int)(y+.5f),480,800,0,0,0,Graphics.TOP|Graphics.LEFT);
            return true;
        }
        resident=surface.draw(dest,resident?null:buffer,H,W,x,y,w,h);
        return resident;
    }
    static boolean preview(Graphics dest){
        if(!enabled() || !ready || projecting!=0 || !GF3Fractional.ready())return false;
        return GF3Zoom.preview(dest) || crop(dest,a.B,a.camera.r,a.camera.s);
    }
    // The first two passes of f.b draw only the permanent tile layer.
    // Keep every actor in the simulation, but skip those passes if the
    // previous terrain texture is still current.
    private static boolean fixed(){
        return projecting!=0 && clean && !a.l && k.s==0;
    }
    static f firstActor(int group){
        return fixed()?null:GF3Horizon.firstActor(group);
    }
    static f background(int group){
        return fixed()?null:f.actors[group];
    }
    static f front(int group){return visible(f.actors[group]);}
    static f following(f p){return visible(GF3FenceArt.following(p));}
    // Static scenery shares frame geometry (trees, fences and fields).
    // Cache only the local rectangle. Translation and occlusion must be
    // recomputed for each actor, including the entire overscan area.
    private static final e[] sheet=new e[256];
    private static final int[] frame=new int[256];
    private static final int[][] bounds=new int[256][4];
    private static f visible(f p){
        if(projecting==0)return p;
        while(p!=null){
            if(p.q==10 || p.placing)return p;
            if((p.C&8)!=0){
                if((p.C&16777216)==0 || p.animation!=null || p.q==47 || p.q==54 || p.E==184)return p;
                if(f.ay!=0 && p.E>=0 && p.F>=0){
                    int id=p.E&32767,slot=(id*31+p.F)&255;
                    e art=(p.E&32768)==0?a.b[id]:a.ui[id];
                    int[] b=bounds[slot];
                    if(sheet[slot]!=art || frame[slot]!=p.F){
                        art.a(b,p.F,0,0);
                        sheet[slot]=art;frame[slot]=p.F;
                    }
                    int x1=b[0]+p.r,y1=b[1]+p.s,x2=b[2]+p.r,y2=b[3]+p.s;
                    for(int j=0;j<f.ay;j++){
                        int[] rect=f.damage[j];
                        if(x2>=rect[0] && x1<=rect[2] && y2>=rect[1] && y1<=rect[3])return p;
                    }
                }
            }
            p=p.next;
        }
        return null;
    }
    static f nextEffect(f p){return effect(p.next);}
    private static f effect(f p){
        if(projecting!=0){
            while(p!=null && p.b==null)p=p.next;
            if(batch!=null)sprites.actor(p);
        }
        return p;
    }
    static boolean renderOriginal(f p,int mask){
        if(batch!=null)sprites.actor(p);
        return GF3Watermill.renderOriginal(p,mask);
    }
    static f overlays(int group){
        if(batch!=null)sprites.actor(null);
        return effect(GF3FenceArt.overlays(group));
    }
    static boolean image(Image src,int sx,int sy,int w,int h,int transform,int x,int y,int anchor){
        if(sprites.add(buffer,src,sx,sy,w,h,transform,x,y,anchor))return true;
        flush();
        return false;
    }
    static void flush(){
        batch=null;
        sprites.flush(buffer);
        cached=resident=false;
    }
    static boolean reuse(Graphics gc){
        return gc==buffer && projecting!=0 && clean && !a.l && k.s==0;
    }
    static void sky(Graphics gc){
        // The first six tile rows are flat sky in atlas 79. A dirty ground
        // block can overwrite these rows where the wide ring wraps. Paint
        // them after the terrain blit and before any moving sprites.
        if(gc!=buffer || projecting==0)return;
        if(!reuse(gc)){
            resident=false;
            if(top<216)paintSky(gc);
        }
        batch=gc;
    }
    private static void paintSky(Graphics gc){
        int x=gc.getClipX(),y=gc.getClipY(),w=gc.getClipWidth(),h=gc.getClipHeight(),rgb=gc.getColor();
        gc.setClip(0,0,H,W);
        gc.setColor(0x10b5f2);
        gc.fillRect(H-216+top,0,216-top,W);
        gc.setColor(rgb);
        gc.setClip(x,y,w,h);
    }
    static boolean world(){
        if(!enabled() || !GF3Fractional.ready())return false;
        int[] m=k.state[0];
        int x=a.camera.r,y=a.camera.s,z=a.B,width=g.K,height=g.L,rot=e.c;
        int vw=k.p[0],vh=k.p[1],mw=m[5],mh=m[6],cx=m[13],cy=m[14],sw=m[18],sh=m[19];
        float scale=100f/z,px=x*scale,py=y*scale,w=800*scale,h=480*scale;
        Graphics dest=g.lcd;
        boolean reset=map!=m || m[7]<W || m[8]<H;
        GF3Zoom.onCamera(x,y,z==lastZoom?x-lastX:0,z==lastZoom?y-lastY:0,z);
        lastX=x;lastY=y;lastZoom=z;
        long now=System.currentTimeMillis();
        // During a gesture, only reuse a pose if it is still stationary.
        // The GPU continues the idle animations on every LCD refresh. Any
        // actor movement, map edit, release or uncovered edge forces a draw.
        if(!reset && cached && resident && !a.l && k.s==0 && f.ay==0 &&
           now>=poseTime && now-poseTime<125 && GF3Zoom.moving() &&
           sprites.stationary() && GF3Zoom.preview(dest))return true;
        ready=false;
        int oldLeft=left,oldTop=top;
        projecting=1;
        try{
            g.K=k.p[0]=m[18]=W;
            g.L=e.c=k.p[1]=m[19]=H;
            a.B=100;
            m[5]=m[2]*72;m[6]=m[3]*36;
            if(reset){
                for(int i=0;i<sheet.length;i++)sheet[i]=null;
                k.e();k.invalidate();a.l=true;map=m;
            }
            left=origin(left,px,w,W,m[5],reset);
            top=origin(top,py,h,H,m[6],reset);
            a.camera.r=m[13]=left;a.camera.s=m[14]=top;
            g.lcd=buffer;
            buffer.setClip(0,0,H,W);
            project();
            clean=cached && !reset && !a.l && f.ay==0 && oldLeft==left && oldTop==top;
            k.a(null,0,0,0);
            sprites.begin(reset);
            f.b();
            cached=batch!=null;
            if(cached)sprites.submit(now);
        }finally{
            batch=null;
            restore();
            g.lcd=dest;g.K=width;g.L=height;e.c=rot;
            a.B=z;a.camera.r=x;a.camera.s=y;
            k.p[0]=vw;k.p[1]=vh;
            m[5]=mw;m[6]=mh;m[13]=cx;m[14]=cy;m[18]=sw;m[19]=sh;
            projecting=0;
        }
        ready=true;
        poseTime=now;
        if(GF3Zoom.preview(dest) || show(dest,H-(py-top)-h,px-left,h,w)){
            return true;
        }
        ready=false;surface=null;map=null;buffer=null;scene=null;sprites=null;
        if(z==50)GF3Fractional.loadMap();
        else {k.e();k.invalidate();}
        a.l=true;k.a(null,0,0,0);
        return false;
    }
}
