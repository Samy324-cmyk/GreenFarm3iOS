import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

/** The original 50-ms updates run once. MIDP presentations subdivide their idle time. */
final class GF3Presentation {
    private static final int PERIOD=50;
    private static int rate;
    static int fps(){
        if(rate!=0)return rate;
        rate=60;
        javax.microedition.rms.RecordStore store=null;
        try{
            store=javax.microedition.rms.RecordStore.openRecordStore("GF3-FPS",false);
            byte[] saved=store.getRecord(1);
            if(saved.length==1 && saved[0]==120)rate=120;
        }catch(javax.microedition.rms.RecordStoreException unavailable){}
        finally{closeRate(store);}
        return rate;
    }
    private static void closeRate(javax.microedition.rms.RecordStore store){
        if(store!=null)try{store.closeRecordStore();}catch(javax.microedition.rms.RecordStoreException ignored){}
    }
    static void toggleRate(){
        rate=fps()==60?120:60;
        javax.microedition.rms.RecordStore store=null;
        try{
            store=javax.microedition.rms.RecordStore.openRecordStore("GF3-FPS",true);
            byte[] data={(byte)rate};
            if(store.getNumRecords()==0)store.addRecord(data,0,1);else store.setRecord(1,data,0,1);
        }catch(javax.microedition.rms.RecordStoreException unavailable){}
        finally{closeRate(store);}
    }
    private static volatile g canvas;
    private static volatile boolean nativePending;
    private static int lastRemaining;
    private static long tickStart, nextDeadline, nextFrame, nextRefresh;
    private static Image game;
    private static volatile int moving;
    private static long lastNative;
    private static Graphics gameGraphics;
    private static Image composed;
    private static Graphics composedGraphics;
    private static int screenId=-1;
    private static long lastSave;
    private static volatile long lastTouch;
    static void touch(){lastTouch=System.currentTimeMillis();}
    private static boolean saving;

    static synchronized void saveNow(){
        if(saving || !a.gf3SaveReady() || a.f()<3)return;
        saving=true;
        try{a.c(true);lastSave=System.currentTimeMillis();}
        catch(Exception failure){System.out.println("GF3 save failed: "+failure);}
        finally{saving=false;}
    }
    private static void autosave(){
        long now=System.currentTimeMillis();
        if(a.a()!=17 || !a.gf3SaveReady() || a.f()<3){lastSave=0;return;}
        if(lastSave==0){lastSave=now;return;}
        // RMS serialises both farm records synchronously. Prefer a short
        // pause between touches, with a hard deadline even on a long drag.
        // Explicit pause and quit snapshots always call saveNow directly.
        long age=now-lastSave;
        if(age<0 || age>=20000L || age>=15000L &&
           (now<lastTouch || now-lastTouch>=750L))saveNow();
    }
    private static volatile int nativeCost,betweenCost;
    public static int ticks, presentations, interpolated, matchedSprites;

    static void requestNative(g owner) {
        boolean waiting=nativePending;
        nativePending=true;
        // Coalesce a logic tick with the display-synchronised touch repaint.
        // A held finger or missing event must never starve the simulation.
        if(waiting || screenId!=17 || g.o || g.M>=0 || !GF3Camera.enabled())owner.repaint();
    }

    static synchronized void paint(g owner,Graphics screen) {
        boolean intermediate=!nativePending;
        if(screenId==17 && !g.o && g.M<0 && GF3Camera.enabled()){
            long now=System.currentTimeMillis();
            if(nextFrame==0 || now<nextFrame-100 || now>nextFrame+PERIOD)nextFrame=now;
            intermediate=now+5<nextFrame;
            if(!intermediate)nextFrame+=PERIOD;
            nativePending=false;
            // On high-refresh displays honour the saved 60/120 preference.
            // Use scaled milliseconds to avoid rounding 16.67 ms to 17.
            int target=fps();
            long clock=now*target;
            if(intermediate && nextRefresh-clock>target*4 && nextRefresh-clock<=1000){
                owner.repaint();
                return;
            }
            if(nextRefresh<clock-target*6 || nextRefresh>clock+target*4)nextRefresh=clock;
            nextRefresh+=1000;
        }else nextFrame=nextRefresh=0;
        if(!intermediate)nativePending=false;
        canvas=owner;
        int width=owner.getWidth(),height=owner.getHeight();
        if(width<=0 || height<=0) return;
        int w=GF3Viewport.WIDTH,h=GF3Viewport.HEIGHT;
        Graphics lcd=screen;
        boolean fit=width!=w || height!=h;
        Image physicalSource=null;
        if(fit) screen=GF3Viewport.begin(width,height);
        if(g.o) {
            if(!intermediate) {owner.gf3OriginalPaint(screen);if(fit) GF3Viewport.present(lcd);}
            return;
        }
        if(game==null || w!=game.getWidth() || h!=game.getHeight()) {
            game=Image.createImage(w,h);
            gameGraphics=game.getGraphics();
            composed=Image.createImage(w,h);
            composedGraphics=composed.getGraphics();
            moving=0;
        }
        long paintStart=System.currentTimeMillis();
        // serviceRepaints may return before the asynchronous LCD paint.
        // Do not let extra repaint callbacks advance the original simulation.
        if(!intermediate) {
            lastNative=paintStart;
            long previousTick=tickStart;
            tickStart=System.currentTimeMillis();
            Graphics original=gameGraphics;
            original.setClip(0,0,w,h);
            GF3Zoom.dispatch((a)owner);
            // Do not record or snapshot the market, mansion or other menus.
            // Their native composition is already complete and must not be
            // paired with any preceding farm pose.
            if(screenId==17) {
                GF3Draw.begin(original);
                try {owner.gf3OriginalPaint(original);}
                finally {GF3Draw.stop();}
            }else{
                GF3Draw.invalidate();
                owner.gf3OriginalPaint(original);
            }
            lastRemaining=PERIOD;
            int nextScreen=a.a();
            moving=g.M<0 && screenId==17 && nextScreen==17 && tickStart>=previousTick && tickStart-previousTick<2*PERIOD ? GF3Draw.match() : 0;
            screenId=nextScreen;
            ticks++;
            matchedSprites+=moving;
            autosave();
        }
        long elapsed=System.currentTimeMillis()-tickStart;
        screen.setClip(0,0,w,h);
        int remaining=Math.min(lastRemaining,Math.max(0,PERIOD-(int)elapsed));
        composedGraphics.setClip(0,0,w,h);
        if(intermediate && screenId==17 && GF3Draw.preview(composedGraphics)){
            interpolated++;
            if(fit)physicalSource=composed;
            else screen.drawImage(composed,0,0,Graphics.TOP|Graphics.LEFT);
        }else if(moving!=0 && GF3Draw.valid && elapsed>=0 && remaining>0 && GF3Draw.canReplay(remaining,PERIOD)) {
            lastRemaining=remaining;
            // Never replay primitives onto the device LCD. Manic may expose
            // a partially painted canvas during native calls. Compose offscreen
            // and submit exactly one complete image, even when clipping changes.
            composedGraphics.setClip(0,0,w,h);
            GF3Draw.replay(composedGraphics,remaining,PERIOD);
            if(intermediate) interpolated++;
            if(fit) physicalSource=composed;
            else screen.drawImage(composed,0,0,Graphics.TOP|Graphics.LEFT);
        } else {
            moving=0;lastRemaining=0;
            if(fit)physicalSource=game;
            else screen.drawImage(game,0,0,Graphics.TOP|Graphics.LEFT);
        }
        if(fit) GF3Viewport.present(lcd,physicalSource);
        int cost=(int)Math.max(0,Math.min(PERIOD,System.currentTimeMillis()-paintStart));
        if(intermediate) betweenCost=(betweenCost*3+cost+2)/4;
        else nativeCost=(nativeCost*3+cost+2)/4;
        presentations++;
        // Manic commits repaints on the next display refresh. Keep that
        // cadence on devices that send fewer drag events than LCD frames.
        if(screenId==17 && g.M<0 && GF3Camera.enabled())owner.repaint();
    }
    static void waitForTick(long millis) throws InterruptedException {
        long now=System.currentTimeMillis(), end=now+millis;
        if(nextDeadline!=0) {
            long ideal=nextDeadline+PERIOD;
            // Recover timer rounding on a healthy device. Long stalls rebase immediately.
            if(ideal>now && Math.abs(ideal-end)<6) end=ideal;
        }
        nextDeadline=end;
        g owner=canvas;
        // Only fill actual idle time. A slow renderer never causes extra simulation updates.
        if(screenId==17 && GF3Camera.enabled()){
            if(millis>0)Thread.sleep(millis);
            return;
        }
        int target=fps();
        for(int step=1;owner!=null && step<target/20 && !GF3Zoom.moving();step++) {
            // A simulation frame takes longer to draw than an intermediate
            // frame. Align completed presentations, not just repaint calls.
            int compensation=Math.max(0,Math.min(7,nativeCost-betweenCost));
            long due=end-PERIOD+(step*1000+target/2)/target+compensation;
            long delay=due-System.currentTimeMillis();
            if(due>=end || delay< -4 || owner!=canvas || g.o) continue;
            if(delay>0) Thread.sleep(delay);
            if(System.currentTimeMillis()>=end) break;
            // Native repaint requests are marked at the game-loop entry.
            // An asynchronous/coalesced paint cannot advance logic twice.
            owner.repaint();owner.serviceRepaints();
        }
        long left=end-System.currentTimeMillis();
        if(left>0 && left<=millis+6) Thread.sleep(left);
    }
}
