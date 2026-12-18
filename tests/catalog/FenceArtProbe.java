import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/** Compare both fences at a camera edge with the same pixels in a centered frame. */
final class FenceArtProbe {
    static void check(ClassLoader loader)throws Exception {
        Class<?> game=Class.forName("a",true,loader), actor=Class.forName("f",true,loader);
        Class<?> tiles=Class.forName("k",true,loader), engine=Class.forName("g",true,loader);
        Field heads=MarketProbe.variable(actor,"a",Array.newInstance(actor,0).getClass());
        Field next=MarketProbe.variable(actor,"a",actor),target=MarketProbe.variable(engine,"a",Graphics.class);
        Object camera=MarketProbe.field(game,null,"c",actor);
        Method create=MarketProbe.method(game,"a",actor,int.class,int.class);
        Method move=MarketProbe.method(actor,"c",void.class,int.class,int.class);
        Method terrain=MarketProbe.method(tiles,"a",void.class,Graphics.class,int.class,int.class,int.class);
        Class<?> renderer=Class.forName("GF3Draw",true,loader);
        Method draw=MarketProbe.method(renderer,"world",void.class);
        Method begin=MarketProbe.method(renderer,"begin",void.class,Graphics.class);
        Method stop=MarketProbe.method(renderer,"stop",void.class);
        Method match=MarketProbe.method(renderer,"match",int.class);
        Method replay=MarketProbe.method(renderer,"replay",void.class,Graphics.class,int.class,int.class);
        Method invalidate=MarketProbe.method(tiles,"f",void.class);
        Field full=MarketProbe.variable(game,"l",boolean.class);
        int[][] moves={{0,0},{17,0},{40,15},{103,0},{246,0},{425,0},{-420,0},{0,164},{0,-190}};
        synchronized(Class.forName("GF3Presentation",false,loader)) {
            Object[] old=(Object[])heads.get(null);
            Object ground=old[0];
            while(ground!=null && (Integer)MarketProbe.field(actor,ground,"q",int.class)!=10)ground=next.get(ground);
            if(ground==null)throw new AssertionError("Missing terrain actor");
            Object saved=target.get(null),following=next.get(ground);
            Object[] isolated=(Object[])Array.newInstance(actor,old.length);
            isolated[0]=ground;
            try {
                for(int zoom:new int[]{100,75,50}) {
                    MarketProbe.method(actor,"e",void.class,int.class).invoke(null,zoom);
                    for(int row=20;row<=21;row++){
                        heads.set(null,old);
                        next.set(ground,following);
                        Object pen=create.invoke(null,3,row);
                        MarketProbe.variable(actor,"r",int.class).setInt(pen,2088);
                        MarketProbe.variable(actor,"s",int.class).setInt(pen,1188);
                        MarketProbe.method(actor,"k",void.class,int.class).invoke(pen,8);
                        heads.set(null,isolated);
                        next.set(ground,pen);next.set(pen,null);
                        if(zoom==100)checkOverscan(loader,engine,camera,ground,target,row);
                        int[] reference=null;
                        if((Integer)MarketProbe.field(actor,pen,"as",int.class)!=28)
                            throw new AssertionError("12x12 placement mask missing");
                        for(int[] offset:moves){
                            int dx=offset[0],dy=offset[1];
                            int x=2088*zoom/100-400+dx,y=1188*zoom/100-140+dy;
                            move.invoke(camera,x,y);
                            dy=(Integer)MarketProbe.field(actor,camera,"s",int.class)-(1188*zoom/100-140);
                            if(reference==null)invalidate.invoke(null);
                            terrain.invoke(null,null,0,0,0);
                            full.setBoolean(null,reference==null);
                            Image lcd=Image.createImage(480,800);
                            Graphics screen=lcd.getGraphics();
                            target.set(null,screen);
                            begin.invoke(null,screen);
                            try{draw.invoke(null);}finally{stop.invoke(null);}
                            int motion=(Integer)match.invoke(null);
                            int[] rgb=new int[480*800];
                            lcd.getRGB(rgb,0,480,0,0,480,800);
                            String label="fence-"+row+"-"+zoom+"-"+dx+"-"+dy;
                            if(reference==null){
                                reference=rgb;
                                SceneCacheProbe.save(rgb,label);
                                int[] flat=SceneCacheProbe.capture(terrain);
                                int changed=0;
                                for(int i=0;i<rgb.length;i++)if(rgb[i]!=flat[i])changed++;
                                System.out.println("FENCE "+label+" ink="+changed);
                                if(changed<12000*zoom*zoom/10000 || changed>55000)throw new AssertionError("Missing fence "+label);
                            }else{
                                compare(reference,rgb,dx,dy,label);
                                if(dx==17 || dx==40){
                                    if(motion==0)throw new AssertionError("No motion to interpolate");
                                    Image mid=Image.createImage(480,800);
                                    replay.invoke(null,mid.getGraphics(),25,50);
                                    mid.getRGB(rgb,0,480,0,0,480,800);
                                    compare(reference,rgb,dx==17?9:29,dy-dy/2,label+"-mid");
                                }
                            }
                        }
                    }
                }
            }finally{
                heads.set(null,old);next.set(ground,following);target.set(null,saved);
            }
        }
        System.out.println("FENCES_OK");
    }

    // Manic draws both passes at 100% on an oversized, rotated surface, then
    // samples a different window from it at each step of a pinch or pan.
    private static void checkOverscan(ClassLoader loader,Class<?> engine,Object camera,
                                      Object ground,Field target,int row)throws Exception {
        Class<?> art=Class.forName("GF3FenceArt",true,loader),actor=camera.getClass();
        Class<?> renderer=Class.forName("GF3Camera",true,loader);
        int w=MarketProbe.variable(renderer,"W",int.class).getInt(null);
        int h=MarketProbe.variable(renderer,"H",int.class).getInt(null);
        Method far=MarketProbe.method(art,"following",actor,actor);
        Method near=MarketProbe.method(art,"overlays",actor,int.class);
        Field width=MarketProbe.variable(engine,"K",int.class),height=MarketProbe.variable(engine,"L",int.class);
        Field rotation=MarketProbe.variable(Class.forName("e",true,loader),"c",int.class);
        Field r=MarketProbe.variable(actor,"r",int.class),s=MarketProbe.variable(actor,"s",int.class);
        int savedW=width.getInt(null),savedH=height.getInt(null),savedRot=rotation.getInt(null);
        int savedX=r.getInt(camera),savedY=s.getInt(camera);
        Object saved=target.get(null);
        try {
            int[] reference=null,rgb=new int[480*800];
            Image wide=Image.createImage(h,w);
            int[][] views={{800,480,0,0},{w,h,(w-800)/2,(h-480)/2},
                           {w,h,w-800,0},{w,h,0,h-480},{w,h,w-800,h-480}};
            int failures=0;
            for(int[] view:views){
                int vw=view[0],vh=view[1],x=view[2],y=view[3];
                width.setInt(null,vw);height.setInt(null,vh);rotation.setInt(null,vh);
                r.setInt(camera,2088-400-x);s.setInt(camera,1188-140-y);
                Image frame=reference==null?Image.createImage(480,800):wide;
                Graphics gc=frame.getGraphics();
                gc.setColor(0x76ad40);gc.fillRect(0,0,vh,vw);
                target.set(null,gc);
                far.invoke(null,ground);
                near.invoke(null,0);
                frame.getRGB(rgb,0,480,vh-y-480,x,480,800);
                if(reference==null){
                    reference=rgb.clone();
                    int ink=0;
                    for(int p:rgb)if((p&0xffffff)!=0x76ad40)ink++;
                    if(ink<20000)throw new AssertionError("Missing fence on the reference display");
                    continue;
                }
                int error=0;
                for(int i=0;i<rgb.length;i++)if(rgb[i]!=reference[i])error++;
                String label="fence-"+row+"-wide-"+x+"-"+y;
                System.out.println("FENCE "+label+" diff="+error);
                if(error!=0 || x==w-800 && y==h-480)SceneCacheProbe.save(rgb,label);
                failures+=error;
            }
            if(failures!=0)throw new AssertionError("Clipped fence "+row+" in overscan: "+failures+" pixels");
        }finally{
            width.setInt(null,savedW);height.setInt(null,savedH);rotation.setInt(null,savedRot);
            r.setInt(camera,savedX);s.setInt(camera,savedY);target.set(null,saved);
        }
    }

    private static void compare(int[] reference,int[] pixels,int dx,int dy,String label)throws Exception {
        int error=0;
        for(int x=145;x<655;x++){
            if(x-dx<0 || x-dx>=800)continue;
            for(int y=0;y<480;y++){
                if(y+dy<0 || y+dy>=480)continue;
                if(reference[x*480+y]!=pixels[(x-dx)*480+y+dy])error++;
            }
        }
        System.out.println("FENCE "+label+" diff="+error);
        if(error!=0){
            SceneCacheProbe.save(pixels,label);
            throw new AssertionError("Fence projection moved at "+label+" by "+error+" pixels");
        }
    }
}
