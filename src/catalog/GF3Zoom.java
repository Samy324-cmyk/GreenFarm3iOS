/** Farm camera input for standard MIDP and Nokia multipoint touch devices. */
final class GF3Zoom {
    private static boolean primary,secondary,pinch;
    private static volatile boolean multipoint;
    private static int x0,y0,x1,y1,spanX,spanY,startingZoom;
    private static volatile int requested;
    private static int centerX,centerY;
    private static boolean anchored;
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
    static synchronized void toggle() {anchored=false;requested=(requested==0?a.B:requested)==100?50:100;}
    static void update() {
        applyZoom();
        f.a();
    }
    private static synchronized void applyZoom() {
        int zoom=requested;
        if(zoom!=0 && (a.screen()==17 || a.screen()==18) && GF3Fractional.ready()) {
            requested=0;
            f.e(zoom);
            if(anchored)GF3Fractional.center(zoom,centerX,centerY);
        }
    }
    private static void clearInput(){
        head=count=0;
        gestureScreen=-1;
        cancelPending=true;
    }
    static synchronized void reset(){
        primary=secondary=pinch=false;
        if(anchored)requested=0;
        clearInput();
    }
    static synchronized void dispatch(a canvas){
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
        }else canvas.gf3ZoomDragged(x,y);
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
        String id;
        try {id=System.getProperty("com.nokia.pointer.number");}
        catch(SecurityException unavailable){id=null;}
        boolean second="1".equals(id);
        if(second) {secondary=phase!=1;x1=x;y1=y;}
        else {primary=phase!=1;x0=x;y0=y;}
        if(phase==0 && primary && secondary && a.C==-1 &&
           (a.screen()==17 || a.screen()==18) && GF3Fractional.ready()) {
            multipoint=true;
            pinch=true;
            startingZoom=requested==0?a.B:requested;
            centerX=GF3Fractional.centerX();centerY=GF3Fractional.centerY();
            anchored=true;
            spanX=Math.abs(x1-x0);spanY=Math.abs(y1-y0);
            clearInput();
        }
        if(pinch) {
            if(primary && secondary) {
                // s1.a1 scales both contact-axis deltas about one stable viewport center.
                int percent=startingZoom+(Math.abs(x1-x0)-spanX)/10+(Math.abs(y1-y0)-spanY)/10;
                requested=Math.max(50,Math.min(100,percent));
            }
            if(!primary && !secondary)pinch=false;
            return;
        }
        if(!second)queue(x,y,phase);
    }
}
