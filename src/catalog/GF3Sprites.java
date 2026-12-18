import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/** Immutable, unscaled MIDP modules in native painter order. The GPU can
 * replay a whole pose while the world is between two simulation ticks. */
final class GF3Sprites {
    private static final int SIDE=1024,LIMIT=1024;
    private final GF3Surface gpu;
    private Image page;
    private Graphics ink;
    private final Image[] keys=new Image[LIMIT];
    private final int[] hash=new int[256],next=new int[LIMIT];
    private final int[] region=new int[LIMIT],dimensions=new int[LIMIT],positions=new int[LIMIT];
    private final int[] rowX=new int[11],rowY=new int[11];
    private final float[] vertices=new float[LIMIT*48];
    private final f[][] tracked=new f[2][LIMIT];
    private final int[][] px=new int[2][LIMIT],py=new int[2][LIMIT];
    private int total,used,height,side,prior,active,dx,dy;
    private f owner,last;
    private boolean changed,renew;
    private int kind,foot,retry,mode;
    private boolean walking,stretch;
    // The same geometry can follow the fingers while actors are resting.
    // Use native world positions here: screen coordinates change with zoom.
    boolean stationary(){
        if(walking || renew)return false;
        for(int i=0;i<active;i++){
            f p=tracked[side][i];
            if(p.r!=py[side][i] || p.s!=px[side][i])return false;
        }
        return true;
    }

    GF3Sprites(GF3Surface surface){
        gpu=surface;
        reset();
    }
    private void reset(){
        Image replacement=gpu.atlas(SIDE);
        ink=replacement.getGraphics();
        page=replacement;
        for(int i=0;i<total;i++)keys[i]=null;
        for(int i=0;i<hash.length;i++)hash[i]=0;
        for(int i=0;i<rowX.length;i++)rowX[i]=0;
        total=height=0;
        renew=false;
        changed=true;
    }
    void begin(boolean cut){
        // A crowded view can overflow even a freshly built atlas. Keep
        // drawing through MIDP and bound the cost of retries to one page
        // every two seconds instead of allocating 4 MiB per logic tick.
        if(retry>0)retry--;
        if(renew && retry==0){
            retry=40;
            try{reset();}catch(OutOfMemoryError full){retry=200;}
        }
        side=1-side;
        prior=cut?0:active;
        for(int i=0;i<tracked[side].length && tracked[side][i]!=null;i++)tracked[side][i]=null;
        used=active=0;
        dx=dy=0;
        owner=last=null;kind=0;walking=false;
    }
    void actor(f p){owner=p;}
    private void motion(){
        dx=dy=0;
        last=owner;
        kind=owner==null?0:owner.q;
        foot=owner==null?0:GF3Camera.H-owner.v;
        if(owner==null || active==LIMIT)return;
        // Rotate the two world axes into the portrait framebuffer. Match
        // identities, never artwork: a herd shares the same sprite sheet.
        int x=owner.s,y=owner.r;
        int prev=1-side;
        for(int j=0;j<prior;j++){
            if(tracked[prev][j]!=owner)continue;
            int a=x-px[prev][j],b=py[prev][j]-y;
            if(a!=0 || b!=0){
                walking=true;
                // Walking continues after the user lifts their finger.
                // Leave the same quiet interval after the farmer arrives.
                if(kind==42)GF3Presentation.touch();
            }
            if(a>=-48 && a<=48 && b>=-48 && b<=48){dx=a;dy=b;}
            break;
        }
        tracked[side][active]=owner;
        px[side][active]=x;py[side][active]=y;
        active++;
    }
    private int module(Image src,int sx,int sy,int w,int h,int transform,int width,int tall){
        int dim=(w<<16)|h,srcPos=(sx<<16)|sy;
        int slot=(w*29+h*11+transform+sx*3+sy)&255;
        for(int i=hash[slot]-1;i>=0;i=next[i]-1){
            if(keys[i]==src && dimensions[i]==dim && region[i]==srcPos)return positions[i];
        }
        if(width+2>SIDE || tall+2>SIDE || src.isMutable())return -1;
        int row=0;
        while((1<<row)<tall+2)row++;
        // A transparent texel on all sides keeps the next module out of
        // the linear filter, including mirrored and clipped pieces.
        if(rowX[row]==0 || rowX[row]+width+2>SIDE){
            if(height+(1<<row)>SIDE){renew=true;return -1;}
            rowX[row]=1;rowY[row]=height+1;height+=1<<row;
        }
        if(total>=LIMIT){renew=true;return -1;}
        int x=rowX[row],y=rowY[row];
        ink.drawRegion(src,sx,sy,w,h,transform,x,y,Graphics.LEFT|Graphics.TOP);
        rowX[row]+=width+2;
        changed=true;
        int i=total++;
        keys[i]=src;dimensions[i]=dim;region[i]=srcPos;
        next[i]=hash[slot];hash[slot]=i+1;
        return positions[i]=(x<<16)|y;
    }
    private int point(int i,int x,int y,int u,int v){
        vertices[i++]=x;vertices[i++]=y;vertices[i++]=u;vertices[i++]=v;
        vertices[i++]=dx;vertices[i++]=dy;
        // Preserve the foot contact line. The whole rig shares a single
        // displacement field, so modules never separate at the joints.
        vertices[i++]=stretch?x-foot:0;
        vertices[i++]=mode;
        return i;
    }
    boolean add(Graphics target,Image src,int sx,int sy,int w,int h,int t,int x,int y,int anchor){
        if(anchor!=20 && anchor!=0 || used>=vertices.length)return false;
        int width=(t&4)==0?w:h,tall=(t&4)==0?h:w;
        int cx=target.getClipX(),cy=target.getClipY();
        int x1=Math.max(cx,x),y1=Math.max(cy,y);
        int x2=Math.min(x+width,cx+target.getClipWidth()),y2=Math.min(y+tall,cy+target.getClipHeight());
        if(x2<=x1 || y2<=y1)return true;
        int loc=module(src,sx,sy,w,h,t,width,tall);
        if(loc<0)return false;
        if(last!=owner)motion();
        stretch=dx==0 && dy==0 && (kind==42 || kind==54);
        // Only the small square glints above a ripe plot float. Keep
        // the actual plants, furrows and their shadows on the ground.
        mode=kind==33?3:kind==42?1:kind==54?2:kind==49 && w==h && w<=15?4:0;
        int u=(loc>>>16)-x,v=(loc&65535)-y;
        int i=point(used,x1,y1,u+x1,v+y1);
        i=point(i,x2,y1,u+x2,v+y1);
        i=point(i,x1,y2,u+x1,v+y2);
        i=point(i,x2,y1,u+x2,v+y1);
        i=point(i,x2,y2,u+x2,v+y2);
        used=point(i,x1,y2,u+x1,v+y2);
        return true;
    }
    void submit(long time){
        gpu.sprites(changed?ink:null,vertices,used,time);
        changed=false;
    }
    void flush(Graphics gc){
        // Unusual primitives, mutable sources and a full atlas retain
        // the reference MIDP draw path, including all preceding operations.
        int x=gc.getClipX(),y=gc.getClipY(),w=gc.getClipWidth(),h=gc.getClipHeight();
        gc.setClip(0,0,GF3Camera.H,GF3Camera.W);
        for(int i=0;i<used;i+=48){
            int a=(int)vertices[i],b=(int)vertices[i+1];
            gc.drawRegion(page,(int)vertices[i+2],(int)vertices[i+3],
                          (int)vertices[i+8]-a,(int)vertices[i+17]-b,0,a,b,20);
        }
        gc.setClip(x,y,w,h);
        gpu.sprites(null,null,0,0);
    }
}
