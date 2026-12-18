import javax.microedition.rms.RecordStore;
import javax.microedition.rms.RecordStoreException;

/** Farm camera input for standard MIDP and Nokia multipoint touch devices. */
final class GF3Zoom {
    private static boolean primary,secondary,pinch,gesture;
    private static volatile boolean multipoint;
    private static int x0,y0,x1,y1,startingZoom,originX,originY,targetX,targetY;
    private static double span;
    private static float liveLevel,liveLeft,liveTop;
    private static int dispatchedX,dispatchedY,stepX,stepY;
    private static boolean dragging,panning;
    private static volatile int requested;
    private static boolean anchored,saveLevel;
    private static long lastSample,firstSample;
    private static volatile long lastMotion;
    private static int preferred=-1;
    static a listenerCanvas;
    // The original engine latches just one pair of coordinates for all three
    // pointer flags. Keep edges separate, collapsing only consecutive moves.
    private static final int CAPACITY=16;
    private static final int[] phases=new int[CAPACITY],xs=new int[CAPACITY],ys=new int[CAPACITY];
    private static int head,count,gestureScreen=-1;
    private static boolean cancelPending;

    static void hide(int panel,int index,boolean ignored) {
        a.a(panel,index,false);
        a.b(panel,index,false);
    }
    static boolean onePointer() {return !multipoint;}
    static String choice() {
        return (requested==0?a.B:requested)==100?"Alejar":"Acercar";
    }
    static synchronized void toggle() {
        anchored=false;requested=(requested==0?a.B:requested)==100?50:100;
        saveLevel=true;
    }
    // The native save format has no room for fractional camera settings.
    // Only write once after release, never for each input sample.
    private static int preference(int level) {
        RecordStore store=null;
        try {
            store=RecordStore.openRecordStore("GF3-Zoom",level!=0);
            if(level==0){
                byte[] b=store.getRecord(1);
                if(b!=null && b.length==1 && b[0]>=50 && b[0]<=100)return b[0];
            }else{
                byte[] b={(byte)level};
                if(store.getNumRecords()==0)store.addRecord(b,0,1);
                else store.setRecord(1,b,0,1);
            }
        }catch(RecordStoreException unavailable){}
        finally{if(store!=null)try{store.closeRecordStore();}catch(RecordStoreException ignored){}}
        return level;
    }
    static void update() {
        applyZoom();
        f.a();
    }
    private static synchronized void applyZoom() {
        if((a.screen()!=17 && a.screen()!=18) || !GF3Fractional.ready())return;
        if(GF3Fractional.useSheets)GF3Camera.start();
        if(preferred<0){
            preferred=preference(0);
            if(requested==0 && preferred!=0 && !pinch && !gesture)requested=preferred;
        }
        int zoom=requested;
        if(zoom!=0) {
            // A new scale rebuilds the visible sprite set. Manic queues
            // gestures on the same VM as paint. Combine a burst before
            // invalidating, but keep showing progress on a long gesture.
            if(gesture && zoom!=a.B && !GF3Camera.enabled()){
                long now=System.currentTimeMillis();
                if(now>=lastSample && now-lastSample<140 && now-firstSample<480)return;
                firstSample=now;
            }
            requested=0;
            f.e(zoom);
            if(anchored)GF3Fractional.move(targetX,targetY);
        }
        if(saveLevel && !pinch && !gesture){
            saveLevel=false;
            if(preferred!=a.B)preferred=preference(a.B);
        }
    }
    private static boolean canZoom(){
        return a.C==-1 && (a.screen()==17 || a.screen()==18) && GF3Fractional.ready();
    }
    private static void begin(int x,int y){
        multipoint=true;
        startingZoom=requested==0?GF3Camera.level():requested;
        // Preserve a sub-tick movement when the next pinch follows immediately.
        originX=(requested!=0 && anchored?targetX:GF3Camera.x())+x;
        originY=(requested!=0 && anchored?targetY:GF3Camera.y())+y;
        anchored=true;
        clearInput();
    }
    private static void project(double ratio,int x,int y){
        liveLevel=(float)Math.max(50,Math.min(100,startingZoom*ratio));
        liveLeft=originX*liveLevel/startingZoom-x;
        liveTop=originY*liveLevel/startingZoom-y;
        int z=Math.max(50,Math.min(100,(int)(startingZoom*ratio+0.5)));
        targetX=(originX*z+startingZoom/2)/startingZoom-x;
        targetY=(originY*z+startingZoom/2)/startingZoom-y;
        requested=z;
        if(GF3Camera.enabled()){
            lastMotion=System.currentTimeMillis();
            listenerCanvas.repaint();
        }
    }
    static boolean moving(){
        return (gesture || pinch || panning) && System.currentTimeMillis()-lastMotion<40;
    }
    static synchronized void onCamera(int x,int y,int dx,int dy,int z){
        if(dragging && primary && (dx!=0 || dy!=0))panning=true;
        if(panning){liveLevel=z;liveLeft=x;liveTop=y;}
    }
    static synchronized boolean preview(javax.microedition.lcdui.Graphics dest){
        if(!canZoom())return false;
        if(gesture || pinch)return GF3Camera.crop(dest,liveLevel,liveLeft,liveTop);
        if(panning){
            // A drag may arrive every other refresh. Spread only the last
            // few pixels over one frame without extrapolating past the pen.
            long age=System.currentTimeMillis()-lastMotion;
            float tail=age<0 || age>=16?0:(16-age)/32f;
            return GF3Camera.crop(dest,liveLevel,liveLeft+dispatchedY-y0+stepY*tail,
                                  liveTop+x0-dispatchedX-stepX*tail);
        }
        if(saveLevel && anchored && requested!=0)
            return GF3Camera.crop(dest,requested,targetX,targetY);
        return false;
    }
    static synchronized boolean pinchEvent(float factor,int x,int y,int dx,int dy){
        if(!primary || secondary || pinch || !canZoom() || !(factor>0))return false;
        GF3Presentation.touch();
        lastSample=System.currentTimeMillis();
        if(!gesture){
            begin(x-dx,y-dy);
            firstSample=lastSample;
            gesture=true;
        }
        project(factor,x,y);
        return true;
    }
    private static void clearInput(){
        dragging=panning=false;
        head=count=0;
        gestureScreen=-1;
        cancelPending=true;
    }
    static synchronized void reset(){
        if(pinch || gesture){requested=0;saveLevel=true;}
        primary=secondary=pinch=gesture=false;
        clearInput();
    }
    static synchronized void dispatch(a canvas){
        if(listenerCanvas!=canvas){
            listenerCanvas=canvas;
            // Keep the Nokia interface out of the verifier on stock MIDP.
            try{
                Class.forName("com.nokia.mid.ui.gestures.GestureRegistrationManager");
                Class.forName("GF3NokiaPinch").newInstance();
            }catch(Exception unavailable){}
            catch(Error unsupported){}
        }
        if(gestureScreen>=0 && gestureScreen!=a.screen())clearInput();
        if(cancelPending){
            // A first contact may already have armed a HUD button or actor.
            // Clear the hit on the game thread without firing a release.
            GF3HomePredator.watermillPointer(0,0,-1);
            g.cancelZoomPress();
            a.bH=a.bK=-1;
            a.m=null;
            cancelPending=false;
        }
        if(count==0)return;
        int phase=phases[head],x=xs[head],y=ys[head];
        head=(head+1)%CAPACITY;
        count--;
        if(a.screen()==17 && GF3HomePredator.watermillPointer(x,y,phase)){
            if(phase==1 && count==0)gestureScreen=-1;
            return;
        }
        if(phase==0)canvas.gf3ZoomPressed(x,y);
        else if(phase==1){
            canvas.gf3ZoomReleased(x,y);
            if(count==0)gestureScreen=-1;
        }else {
            dragging=true;dispatchedX=x;dispatchedY=y;
            canvas.gf3ZoomDragged(x,y);
        }
    }
    private static void queue(int x,int y,int phase){
        int screen=a.screen();
        if(screen<0)return;
        if(gestureScreen!=screen){
            if(gestureScreen>=0)clearInput();
            if(phase!=0)return;
            gestureScreen=screen;
        }
        int tail=(head+count)%CAPACITY;
        int last=(tail+CAPACITY-1)%CAPACITY;
        if(count>0 && phase==2 && phases[last]==2)tail=last;
        else{
            if(count==CAPACITY){clearInput();return;}
            count++;
        }
        phases[tail]=phase;xs[tail]=x;ys[tail]=y;
    }
    static synchronized void pointer(a canvas,int x,int y,int phase) {
        GF3Presentation.touch();
        String id;
        try {id=System.getProperty("com.nokia.pointer.number");}
        catch(SecurityException unavailable){id=null;}
        boolean second="1".equals(id);
        if(second) {secondary=phase!=1;x1=x;y1=y;}
        else {
            stepX=Math.max(-6,Math.min(6,x-x0));
            stepY=Math.max(-6,Math.min(6,y-y0));
            primary=phase!=1;x0=x;y0=y;
        }
        if(gesture){
            if(!primary){gesture=false;saveLevel=true;}
            return;
        }
        if(phase==0 && primary && secondary && canZoom()) {
            begin((y0+y1)/2,479-(x0+x1)/2);
            pinch=true;
            span=distance();
        }
        if(pinch) {
            if(primary && secondary && canZoom()) {
                double d=distance();
                if(span<4 && d>=4)span=d;
                if(span>=4)project(d/span,(y0+y1)/2,479-(x0+x1)/2);
            }
            if(!primary && !secondary){pinch=false;saveLevel=true;}
            return;
        }
        if(!second){
            if(phase!=2)dragging=panning=false;
            else if(panning && GF3Camera.enabled()){
                lastMotion=System.currentTimeMillis();
                canvas.repaint();
            }
            queue(x,y,phase);
        }
    }
    private static double distance(){
        double dx=x1-x0,dy=y1-y0;
        return Math.sqrt(dx*dx+dy*dy);
    }
}
