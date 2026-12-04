import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.game.Sprite;
import java.io.IOException;

/** Offline fan expansion; scenery, construction and milling have distinct lifecycles. */
final class GF3Watermill {
    private static final GF3WatermillState state=new GF3WatermillState();
    private static final int NOOP=1, LETTER=2, DELIVER=3;
    private static final int BUILD=1, TIMER=2, CONFIRM=3, MILL=4;
    private static int action, pressed=-1, px,py;
    private static volatile int overlay,left,top;
    private static volatile int panelCommand;
    private static int panelPress=-1,panelX,panelY;
    private static boolean panelCaptured;
    private static String currentTitle;
    private static boolean chromeSaved;
    private static short shopVisible,shopEnabled;
    private static final int[] button=new int[4];
    private static final Image[][] sprites={new Image[4],new Image[4]};
    private static final Image[] sites=new Image[2],boxes=new Image[2];
    private static final int[] landmarks={15,9,27}, dx={73,-60,155},dy={53,68,53};
    private static final int[] crateX=new int[3],crateY=new int[3];
    private static final f[] result=new f[1];
    private static final String BASE="El molino del tío Hal";
    private static final int W=410,H=176,BILL=GF3WatermillState.SKIP;
    private static Image hud,badge;
    private static int cachedMode=-1,cachedWheat=-1,cachedStage=-1;
    private static String cachedTime="",error="";
    private static long feedbackUntil;
    private static int lastCrate=-1;

    static void load(byte[] data) {
        state.read(data);action=0;currentTitle=null;overlay=0;panelCommand=0;pressed=-1;lastCrate=-1;feedbackUntil=0;error="";
    }
    static void save(byte[] data) {state.write(data);}
    static int stage() {return state.stage;}
    static int cratesFound() {return state.crates();}
    static long constructionTime() {return state.construction(System.currentTimeMillis());}
    static boolean restored() {return stage()>=GF3WatermillState.FIRST;}
    static boolean eligible() {return a.f()>=18 && a.h(9001) && a.h(9304);}
    static boolean mailboxReady() {return a.F==0 && ((stage()==0 && eligible()) ||
        stage()==GF3WatermillState.BREAD && state.canDeliver(a.g(0,GF3WatermillState.PAN)));}
    private static int zoom() {return a.B;}
    private static int scale(int n) {return n*zoom()/100;}
    private static boolean millActor(f actor) {return actor.E==184 && actor.q==50 && actor.y==27;}
    static boolean hitNewMill(f actor,int x,int y) {
        if(!replaced(actor))return false;
        return inside(x,y,actor.u-scale(123),actor.v-scale(122),scale(228),scale(195));
    }
    private static boolean replaced(f actor) {return a.F==0 && millActor(actor) && (restored() || state.building!=0L);}

    private static boolean show(String title,String body,int act) {
        action=act;currentTitle=title;overlay=0;
        a.a(title,body,7,0);
        return true;
    }
    static boolean mailbox() {
        if(!mailboxReady())return false;
        if(stage()==0)return show("La carta del tío Hal",
            "¡Encontré los planos de la rueda de tu tío! Busca tres cajas de repuestos por tu granja: cerca del buzón, la mansión y el molino.\n\nHarold",LETTER);
        return show("Pan para el vecino","¿Este pan salió de tu primera molienda? ¡Deja uno en el buzón para Harold!",DELIVER);
    }

    static boolean mill() {
        if(a.F!=0)return false;
        if(stage()==0)return eligible() && show(BASE,"Harold te dejó una carta en el buzón.",NOOP);
        if(stage()==GF3WatermillState.BRANCHES)
            return show("Repuestos para el molino","Faltan cajas de materiales: "+cratesFound()+"/3. Búscalas en la granja y consulta el diario.",NOOP);
        finish(false);
        overlay=restored()?MILL:state.building==0L?BUILD:TIMER;
        error="";pressed=-1;
        return true;
    }

    private static boolean finish(boolean expedited) {
        if(!state.completeBuild(System.currentTimeMillis(),expedited))return false;
        if(overlay!=0)overlay=MILL;
        refreshScenery();error="";a.c(53);GF3Presentation.saveNow();return true;
    }

    private static void refreshScenery() {
        // Static ruins may already be baked into the rotating terrain cache.
        // Clearing their later draw hooks alone leaves the old pixels alive.
        k.f();a.redrawWatermill=true;
    }

    private static void interact() {
        long now=System.currentTimeMillis();
        if(overlay==BUILD) {
            if(state.build(now)) {refreshScenery();overlay=TIMER;a.c(53);GF3Presentation.saveNow();}
        } else if(overlay==TIMER) {
            if(!finish(false)) {overlay=CONFIRM;error="";}
        } else if(overlay==CONFIRM) {
            if(finish(false))return;
            if(a.e()<BILL || !a.f(BILL)) {error="No tienes suficientes billetes.";a.c(56);return;}
            if(!finish(true))a.wmRefund(BILL);
        } else if(overlay==MILL) {
            if(state.ripe(now)) {
                if(a.b(5)+GF3WatermillState.OUTPUT<=a.c() && a.changeStock(0,GF3WatermillState.FLOUR,GF3WatermillState.OUTPUT)) {
                    state.collected(now,a.g(0,GF3WatermillState.PAN));
                    error="";a.c(38);GF3Presentation.saveNow();
                }else {error="Granero lleno. Tu harina sigue aquí.";a.c(56);}
            } else if(state.idle() && a.changeStock(0,GF3WatermillState.WHEAT,-GF3WatermillState.INPUT)) {
                if(!state.start(now))a.changeStock(0,GF3WatermillState.WHEAT,GF3WatermillState.INPUT);
                else {error="";a.c(53);GF3Presentation.saveNow();}
            }
        }
    }

    static void hideMarket() {
        if(action==0 || a.a()!=19)return;
        short[] shop=a.controls[4][30];
        if(!chromeSaved){shopVisible=shop[10];shopEnabled=shop[18];chromeSaved=true;}
        shop[10]=0;shop[18]=0;
    }
    static boolean handleDialogue(int event) {
        if(event==5) {
            if(chromeSaved) {
                short[] shop=a.controls[4][30];shop[10]=shopVisible;shop[18]=shopEnabled;
                chromeSaved=false;
            }
            action=0;currentTitle=null;return false;
        }
        if(action==0 || event!=2 || g.ab!=2 || a.a()!=19 || !currentTitle.equals(a.o))return false;
        short[] arrow=a.controls[4][11];
        if(arrow[10]==0 || arrow[18]==0 || arrow[5]<0)return false;
        e art=a.uiArt[arrow[5]];
        if(art==null)return false;
        art.a(arrow[6],0,button,0);
        int x=arrow[2]+button[0],y=arrow[3]+button[1];
        if(g.ac<x || g.ac>=x+button[2] || g.ad<y || g.ad>=y+button[3])return false;
        int cmd=action;action=0;currentTitle=null;
        if(cmd==LETTER && state.accept()) GF3Presentation.saveNow();
        else if(cmd==DELIVER && state.canDeliver(a.g(0,GF3WatermillState.PAN)) && a.changeStock(0,GF3WatermillState.PAN,-1)) {
            state.deliver();GF3Presentation.saveNow();
            show("El molino vuelve a la vida","¡Gracias por el pan! Tu tío Hal estaría orgulloso. Ya puedes moler trigo siempre que quieras.",NOOP);
        }
        if(action==0)GF3KitchenQueue.leaveWatermillDialogue();
        return true;
    }

    private static f landmark(int row) {
        result[0]=null;
        for(int layer=0;layer<5;layer++) {
            if(f.a(layer,50,row,result,1)>0)return result[0];
        }
        return null;
    }

    // The crates use stationary landmarks in the native world, follow camera
    // and zoom, and neither consume placement tiles nor resemble reward drops.
    private static void locateCrates() {
        for(int i=0;i<3;i++) {
            f anchor=landmark(landmarks[i]);
            crateX[i]=anchor==null?-1000:anchor.u+scale(dx[i]);
            crateY[i]=anchor==null?-1000:anchor.v+scale(dy[i]);
        }
    }
    private static boolean inside(int x,int y,int x0,int y0,int w,int h) {
        return x>=x0 && y>=y0 && x<x0+w && y<y0+h;
    }
    static boolean hasPanel() {return overlay!=0;}
    private static int panelHit(int x,int y) {
        if(inside(x,y,left+W-48,top,48,45))return 4;
        if(inside(x,y,left+196,top+119,198,47))return 5;
        return inside(x,y,left,top,W,H)?-1:6;
    }
    // The platform pointer hook owns the mill HUD, just like the dog wheel.
    // Changes to inventory and screens are deferred to the normal farm tick.
    static boolean pointer(int rawX,int rawY,int phase) {
        int x=rawY,y=479-rawX;
        if(phase==0){
            panelCaptured=overlay!=0;
            panelPress=panelCaptured?panelHit(x,y):-1;panelX=x;panelY=y;
        }
        if(!panelCaptured)return false;
        if(Math.abs(x-panelX)>14 || Math.abs(y-panelY)>14)panelPress=-1;
        if(phase==1){
            panelCaptured=false;
            if(overlay!=0 && panelPress>=0 && panelPress==panelHit(x,y))panelCommand=panelPress;
        }
        return true;
    }
    static boolean farmInput(boolean overHud) {
        if(a.F!=0 || a.a()!=17) {overlay=0;pressed=-1;return false;}
        if(g.ab==0 || overlay!=0)return false;
        int x=g.ac,y=g.ad,hit=-1;
        if(stage()==GF3WatermillState.BRANCHES && !overHud) {
            locateCrates();
            for(int i=0;i<3;i++) if(!state.has(i) && inside(x,y,crateX[i]-28,crateY[i]-40,56,59)){hit=i;break;}
        }
        if(g.ab==1){pressed=hit;px=x;py=y;return hit>=0;}
        boolean consumed=pressed>=0;
        if(Math.abs(x-px)>14 || Math.abs(y-py)>14)pressed=-1;
        if(g.ab==2) {
            int key=pressed;pressed=-1;
            if(key>=0 && key==hit && state.collectCrate(key)){
                lastCrate=key;feedbackUntil=System.currentTimeMillis()+1650L;
                a.c(38);GF3Presentation.saveNow();
            }
        }
        return consumed;
    }

    static boolean originalUnderlay(f actor,int visibility) {
        return !replaced(actor) && actor.a(visibility);
    }
    private static Image art(String name) throws IOException {return Image.createImage("/gf3-watermill-"+name+".png");}
    static boolean renderOriginal(f actor,int visibility) {
        boolean visible=actor.a(visibility);
        if(!visible || !replaced(actor))return visible;
        int size=zoom()<75?1:0;
        try {
            Image im;
            if(restored()) {
                int step=(int)((System.currentTimeMillis()/230L)%4);
                im=sprites[size][step];
                if(im==null)im=sprites[size][step]=art(size+"-"+step);
            }else{
                im=sites[size];if(im==null)im=sites[size]=art("site-"+size);
            }
            g.graphics.drawImage(im,g.L-actor.v+scale(130)-im.getWidth(),actor.u-scale(126),Graphics.TOP|Graphics.LEFT);
            return false;
        }catch(IOException missing){return true;}
    }

    private static void plaque(Graphics gr,int x,int y,int w,int h,int color) {
        gr.setColor(color);gr.fillRoundRect(x,y,w,h,14,14);
    }
    private static void text(Graphics gr,String s,int x,int y,int color,int size) {
        gr.setFont(Font.getFont(Font.FACE_SYSTEM,Font.STYLE_BOLD,size));
        gr.setColor(color);gr.drawString(s,x,y,Graphics.TOP|Graphics.LEFT);
    }
    private static int shade(int value){return value==0?0x244c6e:0x8b361f;}
    private static String clock(long left) {
        int sec=(int)((left+999)/1000),part=sec%60;
        return (sec/60)+":"+(part<10?"0":"")+part;
    }

    private static void makeHud(long now,int wheat) throws IOException {
        if(hud==null)hud=Image.createImage(W,H);
        Graphics gr=hud.getGraphics();
        gr.setColor(0x71451e);gr.fillRect(0,0,W,H);
        gr.setColor(0xffd382);gr.fillRect(3,3,W-6,H-6);
        gr.setColor(0xfff4d7);gr.fillRect(7,8,W-14,H-16);
        gr.setColor(0x145685);gr.fillRect(7,7,W-14,34);
        gr.setColor(0x327cb0);gr.fillRect(7,7,W-14,20);
        String title=overlay==MILL?"Molino de agua":overlay==CONFIRM?"¿Adelantar la obra?":"Restauración del molino";
        text(gr,title,18,10,0xffffff,Font.SIZE_MEDIUM);
        plaque(gr,W-42,9,30,27,0x165078);
        text(gr,"X",W-33,11,0xffffff,Font.SIZE_MEDIUM);
        if(badge==null)badge=art("badge");
        gr.drawRegion(badge,0,0,badge.getWidth(),badge.getHeight(),Sprite.TRANS_ROT270,9,49,Graphics.TOP|Graphics.LEFT);
        int tx=84;String one,two,note,btn;boolean enabled=true;
        if(overlay==BUILD){
            one="Repuestos reunidos: 3/3";two="La construcción tarda 30 min.";
            note="La obra sigue al salir.";btn="Empezar obra";
        }else if(overlay==TIMER){
            one="Tiempo restante: "+clock(state.construction(now));two="La obra sigue al cerrar el juego.";
            note="O espera gratis.";btn="Adelantar · "+BILL+" billetes";
        }else if(overlay==CONFIRM){
            one="Construcción al instante";two="Se descontarán "+BILL+" billetes de tu granja.";
            note="X para volver.";btn="Confirmar · "+BILL+" billetes";
        }else{
            one="Trigo "+wheat+"/4     >     Harina ×3";
            if(state.ripe(now)){
                two="Tu tanda ya está lista.";btn="Recoger harina";
                note=stage()==4?"PASO 3/3: Recoge":"Saco listo";
            }else if(state.ready!=0L){
                two="Moliendo... "+clock(state.timeLeft(now));btn="En proceso";
                note=stage()==4?"PASO 2/3: Espera":"Sigue al salir";enabled=false;
            }else{
                two=stage()==5?"Lleva un pan al buzón de Harold.":"Una tanda tarda 12 minutos.";
                note=stage()==4?"PASO 1/3: Pon trigo":stage()==5?"Hornea en la cocina":"Una tanda por vez";
                btn="Moler 4 trigos";enabled=wheat>=4;
            }
        }
        text(gr,one,tx,54,0x235272,Font.SIZE_MEDIUM);
        text(gr,two,tx,83,0x664224,Font.SIZE_SMALL);
        gr.setColor(0xf1d6a5);gr.fillRect(14,113,W-28,2);
        text(gr,error.length()==0?note:error,17,error.length()==0?134:107,shade(error.length()),Font.SIZE_SMALL);
        plaque(gr,196,121,198,42,enabled?0x406a23:0x8c8678);
        plaque(gr,198,122,194,35,enabled?0x6ca930:0xa5a294);
        text(gr,btn,207,131,0xffffff,Font.SIZE_SMALL);
        if(overlay==MILL && stage()==4 && (enabled || state.ready>0)){
            gr.setColor(0xffd04a);gr.drawRoundRect(194,119,201,46,14,14);
        }
    }

    private static Image lastTag;
    private static String lastLabel="";
    private static void drawTag(Graphics gr,String label,int x,int y) {
        if(lastTag==null || !lastLabel.equals(label)) {
            lastLabel=label;lastTag=Image.createImage(202,26);
            Graphics t=lastTag.getGraphics();t.setColor(0x245d85);t.fillRect(0,0,202,26);
            text(t,label,8,4,0xffffff,Font.SIZE_SMALL);
        }
        gr.drawRegion(lastTag,0,0,202,26,Sprite.TRANS_ROT90,g.L-y-26,x,Graphics.TOP|Graphics.LEFT);
    }

    static void farmTick() {
        if(a.F!=0 || a.a()!=17){overlay=0;panelCommand=0;return;}
        int cmd=panelCommand;panelCommand=0;
        if(finish(false) || overlay==0)return;
        if(cmd==4 || cmd==6){overlay=overlay==CONFIRM?TIMER:0;error="";}
        else if(cmd==5)interact();
    }
    static void drawFarm() {
        if(a.F!=0 || a.a()!=17 || g.graphics==null)return;
        Graphics gr=g.graphics;
        int cx=gr.getClipX(),cy=gr.getClipY(),cw=gr.getClipWidth(),ch=gr.getClipHeight();
        try {
            gr.setClip(0,0,480,800);
            long now=System.currentTimeMillis();
            if(stage()==GF3WatermillState.BRANCHES || feedbackUntil>now) {
                locateCrates();
                int size=zoom()<75?1:0;
                if(boxes[size]==null)boxes[size]=art("crate-"+size);
                Image box=boxes[size];
                for(int i=0;i<3;i++) {
                    if(!state.has(i) && inside(crateX[i],crateY[i],-40,36,880,399))
                        gr.drawImage(box,g.L-crateY[i],crateX[i]-box.getHeight()/2,Graphics.TOP|Graphics.LEFT);
                }
                if(feedbackUntil>now && lastCrate>=0)
                    drawTag(gr,cratesFound()==3?"¡Repuestos completos!":cratesFound()+"/3 cajas recolectadas",
                            Math.max(5,Math.min(592,crateX[lastCrate]-94)),Math.max(66,Math.min(385,crateY[lastCrate]-66)));
            }
            if(overlay==0) {
                if(stage()==GF3WatermillState.FIRST && (state.idle() || state.ripe(now))){
                    f guide=landmark(27);
                    if(guide!=null) {
                        int hx=guide.u-12,hy=guide.v-scale(114)-18+(int)((now/120L)%8);
                        if(inside(hx,hy,25,61,740,350)){
                            gr.setColor(0x8d5227);gr.fillTriangle(g.L-hy,hx-17,g.L-hy,hx+17,g.L-hy-23,hx);
                            gr.setColor(0xffdd59);gr.fillTriangle(g.L-hy-3,hx-12,g.L-hy-3,hx+12,g.L-hy-18,hx);
                        }
                    }
                }
                return;
            }
            f target=landmark(27);
            left=target==null?195:Math.max(12,Math.min(377,target.u-182));
            top=target==null?76:Math.max(67,Math.min(285,target.v-scale(125)-H));
            int wheat=a.g(0,GF3WatermillState.WHEAT);
            String key=(overlay==TIMER?clock(state.construction(now)):overlay==MILL?clock(state.timeLeft(now)):"")+"/"+error;
            if(hud==null || cachedMode!=overlay || cachedWheat!=wheat || cachedStage!=stage() || !cachedTime.equals(key)){
                makeHud(now,wheat);cachedMode=overlay;cachedWheat=wheat;cachedStage=stage();cachedTime=key;
            }
            gr.drawRegion(hud,0,0,W,H,Sprite.TRANS_ROT90,g.L-top-H,left,Graphics.TOP|Graphics.LEFT);
        }catch(IOException missing){
            // Keep the farm usable if a graphics resource is unavailable.
            overlay=0;
        }finally {gr.setClip(cx,cy,cw,ch);}
    }
}
