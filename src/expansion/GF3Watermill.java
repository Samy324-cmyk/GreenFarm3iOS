import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import java.io.IOException;

/** Offline fan expansion; scenery, construction and milling have distinct lifecycles. */
final class GF3Watermill {
    private static final GF3WatermillState state=new GF3WatermillState();
    private static final int NOOP=1, LETTER=2, DELIVER=3, FIRST_MILL=4,
            STORY_HONEY=5, STORY_HAL=6, STORY_FLOUR=7;
    // Original Android ledger: honey candy, restaurant proposal and preparations.
    private static final int HONEY_CANDY=9305, RESTAURANT_IDEA=9121, RESTAURANT_PREP=9148;
    private static final int STORY_FLOUR_COST=2;
    private static final int BUILD=1, TIMER=2, CONFIRM=3;
    private static int action, pressed=-1, px,py;
    private static volatile int overlay,left,top;
    private static volatile int panelCommand;
    private static volatile boolean recipeOpen;
    private static boolean selected,readySeen,openAfterLesson;
    private static long dustFlash;
    private static final int RECIPE_X=36,RECIPE_Y=278,RECIPE_W=165,RECIPE_H=165;
    private static final int WORK_X=552,WORK_Y=381;
    private static final short[] nativeControl=new short[23];
    private static int panelPress=-1,panelX,panelY,pressScreen;
    private static boolean panelCaptured;
    private static String currentTitle;
    private static boolean chromeSaved;
    private static short shopVisible,shopEnabled;
    private static final int[] button=new int[4];
    private static final int RIVER_PHASES=12;
    private static final Image[][] sprites={new Image[RIVER_PHASES],new Image[RIVER_PHASES]};
    private static final Image[] scaled=new Image[RIVER_PHASES+1];
    private static int scaledZoom;
    private static final int[] landmarks={15,9,27,15,9,27};
    private static final int[] dx={73,-60,155,-45,-170,267},dy={53,68,53,87,125,87};
    private static final int[] JUNK={8412,8413,8414,8417,8423};
    private static final String[] PARTS={"madera para la rueda","el eje de la rueda","la compuerta del molino"};
    private static final int[] crateX=new int[landmarks.length],crateY=new int[landmarks.length];
    private static final f[] result=new f[1];
    private static final String BASE="El molino del tío Hal";
    private static final int W=413,H=182,BILL=GF3WatermillState.SKIP;
    private static final int BUTTON_X=184,BUTTON_Y=122,BUTTON_W=210,BUTTON_H=47;
    private static final String[] UI={"plate","button","disabled","close","clock","bills","wheat","flour","recipe-side","recipe-info"};
    private static final Image[] ui=new Image[10],work=new Image[2],dust=new Image[4];
    private static Image chamber;
    private static String error="";

    static void load(byte[] data) {
        panelCaptured=false;panelPress=-1;chromeSaved=false;selected=false;
        state.read(data);action=0;currentTitle=null;overlay=0;panelCommand=0;pressed=-1;error="";recipeOpen=false;readySeen=false;openAfterLesson=false;dustFlash=0L;
    }
    static void save(byte[] data) {state.write(data);}
    static int stage() {return state.stage;}
    static int cratesFound() {return state.crates();}
    static long constructionTime() {return state.construction(System.currentTimeMillis());}
    static boolean restored() {return stage()>=GF3WatermillState.FIRST;}
    static boolean eligible() {return a.f()>=18 && a.h(9001) && a.h(9049) && a.h(9304);}
    static int storyCard() {
        if(stage()!=GF3WatermillState.DONE)return -1;
        switch(state.story){
            case 0:return a.h(HONEY_CANDY)?6:-1;
            case 1:return a.h(RESTAURANT_IDEA)?7:-1;
            case 2:return 7;
            case 3:return a.h(RESTAURANT_PREP)?8:-1;
            default:return -1;
        }
    }
    static boolean mailboxReady() {
        if(a.F!=0)return false;
        int scene=storyCard();
        return stage()==0 && eligible() ||
            stage()==GF3WatermillState.BREAD && state.canDeliver(a.g(0,GF3WatermillState.PAN)) ||
            scene==6 && a.g(0,GF3WatermillState.HONEY)>=1 ||
            scene==8 && a.g(0,GF3WatermillState.FLOUR)>=STORY_FLOUR_COST;
    }
    private static int zoom() {return a.B;}
    private static int scale(int n) {return n*zoom()/100;}
    private static boolean millActor(f actor) {return actor.E==184 && actor.q==50 && actor.y==27;}
    static boolean hitNewMill(f actor,int x,int y) {
        if(!replaced(actor))return false;
        int along=restored()?14:0,down=restored()?16:0;
        return inside(x,y,actor.u-scale(123+along),actor.v-scale(122)+scale(down),scale(228),scale(195));
    }
    private static boolean replaced(f actor) {return a.F==0 && millActor(actor) && (state.building!=0L || restored());}

    private static boolean show(String title,String body,int act) {
        return show(title,body,act,7);
    }

    private static boolean show(String title,String body,int act,int portrait) {
        action=act;currentTitle=title;overlay=0;GF3WatermillGuide.clear();
        // The original four-argument overload hardcodes Cindy (sheet 7).
        // The other native dialogue overload honors the supplied character.
        a.a(title,body,portrait,0,false);
        return true;
    }
    static boolean mailbox() {
        if(!mailboxReady())return false;
        if(stage()==0)return show("La carta del tío Hal",
            "¡Llegó una carta de Harold! Encontró los planos de la rueda del tío Hal. Dice que dejó tres cajas de repuestos cerca del buzón, la mansión y el molino. ¡No todas las cajas traen piezas!",LETTER);
        if(storyCard()==6)return show("Un frasco para Harold",
            "Harold mandó otra carta. Dice: «Tu pan me recordó las meriendas con Hal. Yo llevaba la miel y él ponía el pan. ¿Me guardas un frasco para la próxima?»",STORY_HONEY);
        if(storyCard()==8)return show("Harina para la mansión",
            "Humphrey necesita harina para el restaurante. Harold se ofreció a llevarle dos sacos. Si los dejas en el buzón, él los recoge.",STORY_FLOUR);
        return show("Pan para el vecino","Harold pregunta si le guardaste un pan de la primera molienda. Si ya lo horneaste, déjale uno aquí en el buzón.",DELIVER);
    }

    static boolean mill() {
        if(a.F!=0)return false;
        if(stage()==0)return eligible() && show(BASE,"Harold te dejó una carta en el buzón.",NOOP);
        if(stage()==GF3WatermillState.BRANCHES)
            return show("Repuestos para el molino","Ya encontraste "+cratesFound()+" de 3 piezas. Busca en las cajas junto al buzón, la mansión y el molino.",NOOP);
        finish(false);
        if(restored())return openRecipe();
        overlay=state.building==0L?BUILD:TIMER;
        error="";pressed=-1;GF3WatermillGuide.clear();
        return true;
    }

    private static boolean finish(boolean expedited) {
        if(!state.completeBuild(System.currentTimeMillis(),expedited))return false;
        boolean wasOpen=overlay!=0;overlay=0;
        refreshScenery();error="";a.c(53);GF3Presentation.saveNow();
        if(expedited && wasOpen)openRecipe();
        return true;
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
        }
    }

    private static void millAction() {
        long now=System.currentTimeMillis();
        if(!selected)return;
        if(state.ripe(now)) {
                if(a.b(5)+GF3WatermillState.OUTPUT<=a.c() && a.changeStock(0,GF3WatermillState.FLOUR,GF3WatermillState.OUTPUT)) {
                    state.collected(now,a.g(0,GF3WatermillState.PAN));
                    // A completed batch, not existing stock or a menu visit.
                    state.advanceStory(2);
                    error="";dustFlash=now;GF3FarmAudio.watermillCollect();GF3Presentation.saveNow();
                }else {error="Granero lleno. Harina pendiente.";a.c(56);}
        } else if(state.idle() && a.g(0,GF3WatermillState.WHEAT)>=GF3WatermillState.INPUT &&
                  a.changeStock(0,GF3WatermillState.WHEAT,-GF3WatermillState.INPUT)) {
                if(!state.start(now))a.changeStock(0,GF3WatermillState.WHEAT,GF3WatermillState.INPUT);
                else {error="";readySeen=false;GF3FarmAudio.watermillStart();GF3Presentation.saveNow();}
        }
    }

    private static boolean openRecipe() {
        if(storyCard()==7 && state.story==1){
            return show("El cuaderno de Hal",
                "En ese cuaderno apuntaba quién venía por harina. Humphrey cuenta contigo para el restaurante. Podemos volver a llenar la mesa. Muele otra tanda y recoge los sacos.",STORY_HAL,26);
        }
        if(stage()==GF3WatermillState.FIRST && state.idle() && !state.lessonSeen){
            return show("La primera molienda",
                "¡Mi vieja rueda vuelve a girar! Toca la receta de harina y muele cuatro unidades de trigo. En doce minutos podrás recoger tres sacos.",FIRST_MILL,26);
        }
        overlay=0;error="";panelCommand=0;GF3WatermillGuide.clear();
        selected=state.ready!=0L || stage()!=GF3WatermillState.FIRST;
        readySeen=state.ripe(System.currentTimeMillis());dustFlash=0L;
        recipeOpen=true;a.a(27);return true;
    }

    static boolean recipeOpen(){return recipeOpen;}

    static boolean recipeScreen(int phase) {
        if(phase==0 || phase==1)return a.gf3HomeMill(phase);
        if(phase==5){recipeOpen=false;panelCommand=0;GF3FarmAudio.watermillClose();return a.gf3HomeMill(phase);}
        if(phase==4)GF3FarmAudio.watermillClose();
        if(phase==2){
            int cmd=panelCommand;panelCommand=0;
            if(cmd==4 || g.i()==19){GF3FarmAudio.watermillClose();a.c(61);a.q(17);return true;}
            if(cmd==7){selected=true;error="";a.c(61);}
            if(cmd==5)millAction();
            long now=System.currentTimeMillis();
            boolean ready=state.ripe(now);
            GF3FarmAudio.watermillUpdate(true,state.ready!=0L && !ready);
            if(ready && !readySeen)GF3FarmAudio.watermillReady();
            readySeen=ready;
        }
        if(phase==3 && g.graphics!=null){
            try {drawRecipe(g.graphics,System.currentTimeMillis());}
            catch(IOException missing){a.q(17);}
        }
        return true;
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
        if(cmd==LETTER && state.accept((int)(System.currentTimeMillis()>>>1))) GF3Presentation.saveNow();
        else if(cmd==STORY_HONEY && storyCard()==6 &&
                a.changeStock(0,GF3WatermillState.HONEY,-1) && state.advanceStory(0)) {
            GF3Presentation.saveNow();
            show("La carta de Harold","«Gracias por la miel. Dile a Hal que todavía me acuerdo de su cuaderno del molino. Ahí anotaba los encargos de todo el pueblo. Harold»",NOOP);
        }
        else if(cmd==STORY_HAL && storyCard()==7 && state.advanceStory(1)){
            openAfterLesson=true;GF3Presentation.saveNow();
        }
        else if(cmd==STORY_FLOUR && storyCard()==8 &&
                a.changeStock(0,GF3WatermillState.FLOUR,-STORY_FLOUR_COST) && state.advanceStory(3)) {
            GF3Presentation.saveNow();
            show("De la rueda a la mesa","Humphrey recibió los sacos. Harold dejó una nota: «Antes esperaba a Hal junto al río. Ahora esperaré el pan en la mansión. Guárdenme un lugar».",NOOP);
        }
        else if(cmd==FIRST_MILL){
            state.lessonSeen=true;openAfterLesson=true;
            GF3Presentation.saveNow();
        }
        else if(cmd==DELIVER && state.canDeliver(a.g(0,GF3WatermillState.PAN)) && a.changeStock(0,GF3WatermillState.PAN,-1)) {
            state.deliver();GF3Presentation.saveNow();
            show("El molino vuelve a la vida","Parece que Harold ya recibió el pan. ¡Me alegra ver mi vieja rueda girar otra vez! Vuelve cuando quieras moler más trigo. Tu tío Hal.",NOOP,26);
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
        for(int i=0;i<landmarks.length;i++) {
            f anchor=landmark(landmarks[i]);
            crateX[i]=anchor==null?-1000:anchor.u+scale(dx[i]);
            crateY[i]=anchor==null?-1000:anchor.v+scale(dy[i]);
        }
    }
    private static boolean inside(int x,int y,int x0,int y0,int w,int h) {
        return x>=x0 && y>=y0 && x<x0+w && y<y0+h;
    }
    static boolean hasPanel() {return overlay!=0;}
    private static boolean pointerMenu(){return recipeOpen && a.a()==27;}
    private static int panelHit(int x,int y) {
        if(pointerMenu()){
            if(inside(x,y,710,6,85,86))return 4;
            if(inside(x,y,RECIPE_X,RECIPE_Y,RECIPE_W,RECIPE_H))return 7;
            if(inside(x,y,WORK_X,WORK_Y,BUTTON_W,BUTTON_H))return 5;
            return -1;
        }
        if(inside(x,y,left+W-48,top,48,45))return 4;
        if(inside(x,y,left+BUTTON_X,top+BUTTON_Y,BUTTON_W,BUTTON_H))return 5;
        return inside(x,y,left,top,W,H)?-1:6;
    }
    // The platform pointer hook owns the mill HUD, just like the dog wheel.
    // Changes to inventory and screens are deferred to the normal farm tick.
    static boolean pointer(int rawX,int rawY,int phase) {
        int x=rawY,y=479-rawX;
        if(phase==0){
            pressScreen=pointerMenu()?4:overlay;
            panelCaptured=pressScreen!=0;
            panelPress=panelCaptured?panelHit(x,y):-1;panelX=x;panelY=y;
        }
        if(!panelCaptured)return false;
        if(Math.abs(x-panelX)>14 || Math.abs(y-panelY)>14)panelPress=-1;
        if(phase==1){
            panelCaptured=false;
            if(pressScreen==(pointerMenu()?4:overlay) && panelCommand==0 &&
               panelPress>=0 && panelPress==panelHit(x,y))panelCommand=panelPress;
        }
        return true;
    }
    static boolean farmInput(boolean overHud) {
        if(a.F!=0 || a.a()!=17) {overlay=0;pressed=-1;return false;}
        if(g.ab==0 || overlay!=0)return false;
        int x=g.ac,y=g.ad,hit=-1;
        if(stage()==GF3WatermillState.BRANCHES && !overHud) {
            locateCrates();
            for(int i=0;i<landmarks.length;i++) if(!state.has(i) && GF3WatermillCrate.contains(x,y,crateX[i],crateY[i],zoom())){hit=i;break;}
        }
        // The native camera needs the initial press even when it lands
        // on a box. Only consume a confirmed tap, never the start of a pan.
        if(g.ab==1){pressed=hit;px=x;py=y;return false;}
        if(Math.abs(x-px)>14 || Math.abs(y-py)>14)pressed=-1;
        if(g.ab==2) {
            int key=pressed;pressed=-1;
            if(key>=0 && key==hit){
                int found=state.openCrate(key);
                if(found!=-1){
                    a.c(found>=0?38:61);GF3Presentation.saveNow();
                    GF3WatermillGuide.clear();
                    String item=found>=0?PARTS[found]:g.c(JUNK[(-found-2+state.variation)%JUNK.length]);
                    // The real stock search uses this compact Cindy notice.
                    a.a(g.c(154)+item,7,0);
                    return true;
                }
            }
        }
        return false;
    }

    static boolean originalUnderlay(f actor,int visibility) {
        return !replaced(actor) && actor.a(visibility);
    }
    private static Image art(String name) throws IOException {return Image.createImage("/gf3-watermill-"+name+".png");}
    private static Image atZoom(Image source,int index) {
        int z=zoom();
        if(scaledZoom!=z){
            for(int i=0;i<scaled.length;i++)scaled[i]=null;
            scaledZoom=z;
        }
        if(z<=50 || z>=100)return source;
        if(scaled[index]!=null)return scaled[index];
        int width=source.getWidth(),height=source.getHeight();
        int w=scale(width),h=scale(height);
        int[] pixels=new int[width*height];
        source.getRGB(pixels,0,width,0,0,width,height);
        // Shrink in place. Each destination precedes its source sample.
        for(int y=0;y<h;y++){
            int row=((2*y+1)*height/(2*h))*width;
            for(int x=0;x<w;x++)pixels[y*w+x]=pixels[row+(2*x+1)*width/(2*w)];
        }
        scaled[index]=Image.createRGBImage(pixels,w,h,true);
        return scaled[index];
    }
    static boolean renderOriginal(f actor,int visibility) {
        boolean visible=actor.a(visibility);
        if(!visible || !replaced(actor))return visible;
        int size=zoom()==50?1:0;
        try {
            Image im;
            boolean running=restored();
            if(running){
                int step=(int)((System.currentTimeMillis()/92L)%RIVER_PHASES);
                im=sprites[size][step];
                if(im==null)im=sprites[size][step]=art("river-"+size+"-"+(step<10?"0":"")+step);
                im=atZoom(im,step);
            } else {
                // One complete, depth-sorted worksite in the same footprint
                // as the restored mill, not decorations over the old ruin.
                im=work[size];
                if(im==null)im=work[size]=art("work-"+size);
                im=atZoom(im,RIVER_PHASES);
            }
            // Step the restored axle and wheel toward the river. The last
            // row of visible paddles is behind the animated water surface.
            int rawX=g.L-actor.v+scale(130)-im.getWidth();
            int rawY=actor.u-scale(126);
            if(running){
                // Offset in the rotated backbuffer coordinates.
                rawX-=scale(16);
                rawY-=scale(14)+scale(7);
            }
            g.graphics.drawImage(im,rawX,rawY,Graphics.TOP|Graphics.LEFT);
            return false;
        }catch(IOException missing){return true;}
    }

    private static String clock(long left) {
        int sec=(int)((left+999)/1000),part=sec%60;
        return (sec/60)+":"+(part<10?"0":"")+part;
    }

    private static void skin(Graphics gr,int idx,int x,int y)throws IOException {
        Image im=ui[idx];
        if(im==null)im=ui[idx]=Image.createImage("/gf3-watermill-ui-"+UI[idx]+".png");
        gr.drawImage(im,g.L-y-im.getWidth(),x,Graphics.TOP|Graphics.LEFT);
    }

    private static void label(String text,int x,int y,int width,int font,int palette,boolean center) {
        a.a(text,x,y,width,0,0,center?1:0,font,palette,false,false);
    }

    private static void drawHud(Graphics gr,long now)throws IOException {
        f target=landmark(27);
        left=target==null?195:Math.max(13,Math.min(377,target.u-182));
        top=target==null?76:Math.max(82,Math.min(283,target.v-scale(118)-H));
        skin(gr,0,left,top);
        skin(gr,3,left+W-45,top+6);
        String title=overlay==CONFIRM?"¿Adelantar la obra?":"Restaurar molino";
        label(title,left+21,top+13,342,2,0,false);
        String one,two,note,btn;boolean currency=false;
        if(overlay==BUILD){
            skin(gr,4,left+24,top+58);
            one="Repuestos: 3/3";two="Duración: 30 min";
            note="Sin costo";btn="Empezar obra";
        }else if(overlay==TIMER){
            skin(gr,4,left+24,top+58);
            one="Tiempo restante: "+clock(state.construction(now));two="La obra sigue al salir.";
            note="Espera gratis";btn="Adelantar "+BILL;currency=true;
        }else if(overlay==CONFIRM){
            skin(gr,5,left+26,top+59);
            one="Terminar al instante";two="Tienes "+a.e()+" billetes.";
            note="Costo: "+BILL;btn="Confirmar "+BILL;currency=true;
        }else{
            return;
        }
        if(one.length()>0)label(one,left+81,top+58,305,1,0,false);
        label(error.length()>0?error:two,left+81,top+91,317,1,0,false);
        label(note,left+19,top+138,160,1,0,false);
        skin(gr,overlay==CONFIRM && a.e()<BILL?2:1,left+BUTTON_X,top+BUTTON_Y);
        if(currency) {
            skin(gr,5,left+BUTTON_X+14,top+BUTTON_Y+5);
            label(btn,left+BUTTON_X+52,top+BUTTON_Y+13,BUTTON_W-60,1,1,true);
        } else label(btn,left+BUTTON_X,top+BUTTON_Y+13,BUTTON_W,1,1,true);
    }

    private static void originalControl(int panel,int row,int x,int y) {
        if(a.controls==null || panel>=a.controls.length || a.controls[panel]==null ||
           row>=a.controls[panel].length)return;
        short[] source=a.controls[panel][row];
        if(source==null || source.length<23)return;
        System.arraycopy(source,0,nativeControl,0,23);
        nativeControl[2]=(short)x;nativeControl[3]=(short)y;
        nativeControl[10]=1;nativeControl[18]=0;nativeControl[19]=-1;
        if(panel==6 && row==35 && !selected){
            // Clip 0 points left. Keep the full arrow in the gap beside the recipe.
            nativeControl[6]=nativeControl[7]=0;
        }
        a.gf3DrawControl(panel,nativeControl,0,0,row);
    }

    private static void chamber(Graphics gr,long now,boolean busy)throws IOException {
        if(chamber==null)chamber=Image.createImage("/gf3-watermill-interior.png");
        gr.drawImage(chamber,0,0,Graphics.TOP|Graphics.LEFT);
        // The retail farm dust sprite supplies the flour motes. Use short
        // bursts while working and after a successful collection, not UI confetti.
        long age=now-dustFlash;
        boolean pickup=dustFlash!=0L && age>=0L && age<520L;
        long cycle=now%1500L;
        if(!pickup && (!busy || cycle>=460L))return;
        int frame=Math.min(3,(int)((pickup?age:cycle)/120L));
        Image mote=dust[frame];
        if(mote==null)mote=dust[frame]=Image.createImage("/gf3-watermill-dust-"+frame+".png");
        int x=293+frame*5, y=221-frame*8;
        gr.drawImage(mote,g.L-y-mote.getWidth(),x,Graphics.TOP|Graphics.LEFT);
    }

    private static void drawRecipe(Graphics gr,long now)throws IOException {
        int wheat=a.g(0,GF3WatermillState.WHEAT);
        boolean ready=state.ripe(now), busy=state.ready!=0L && !ready;
        chamber(gr,now,busy);
        originalControl(22,87,716,10);
        skin(gr,9,365,216);                   // native confirm/details frame
        originalControl(22,96,RECIPE_X,RECIPE_Y);
        label("Molino de agua",33,25,470,2,0,false);
        label("Recetas",39,245,190,2,0,false);
        label("Harina",RECIPE_X,293,RECIPE_W,2,0,true);
        skin(gr,7,RECIPE_X+53,331);
        label("12 min",RECIPE_X,407,RECIPE_W,1,0,true);

        label("Molienda",388,235,350,2,0,false);
        skin(gr,6,387,282);skin(gr,7,575,273);
        label("Trigo "+wheat+"/4",429,287,144,1,0,false);
        label("Harina x3",643,287,123,1,0,false);
        if(busy)label("Moliendo: "+clock(state.timeLeft(now)),389,331,320,1,0,false);
        else if(ready)label("Harina lista para recoger",389,331,350,1,0,false);
        else if(wheat<GF3WatermillState.INPUT)label("Necesitas más trigo",389,331,360,1,0,false);
        else label("Duración: 12 min",389,331,360,1,0,false);
        if(error.length()>0)label(error,387,354,368,1,0,false);
        boolean can=selected && (ready || !busy && wheat>=GF3WatermillState.INPUT);
        skin(gr,can?1:2,WORK_X,WORK_Y);
        label(ready?"Recoger harina":busy?"En proceso":"Moler trigo",WORK_X,WORK_Y+13,BUTTON_W,1,1,true);
        if(stage()==GF3WatermillState.FIRST && !busy && error.length()==0){
            if(!selected)originalControl(6,35,RECIPE_X+RECIPE_W-5,RECIPE_Y+RECIPE_H/2);
            else if(can)originalControl(6,35,WORK_X+5,WORK_Y+21);
        }
    }

    private static void guide(long now) {
        int step=stage();
        if(overlay!=0 || a.F!=0 || a.a()!=17){GF3WatermillGuide.clear();return;}
        if(mailboxReady()){
            GF3WatermillGuide.point(landmark(15),0,-90);return;
        }
        if(step==GF3WatermillState.BRANCHES){
            locateCrates();
            for(int i=0;i<landmarks.length;i++)if(!state.has(i) && inside(crateX[i],crateY[i],45,82,710,320)){
                GF3WatermillGuide.pointAt(landmark(landmarks[i]),dx[i],dy[i],65);
                return;
            }
        }else if(step==GF3WatermillState.REPAIR && state.building==0L ||
                (step==GF3WatermillState.FIRST || storyCard()==7) && (state.idle() || state.ripe(now))){
            GF3WatermillGuide.point(landmark(27),0,-108);return;
        }
        GF3WatermillGuide.clear();
    }

    static void farmTick() {
        if(a.F!=0 || a.a()!=17){overlay=0;panelCommand=0;GF3WatermillGuide.clear();return;}
        if(openAfterLesson){openAfterLesson=false;openRecipe();return;}
        int cmd=panelCommand;panelCommand=0;
        if(!finish(false) && overlay!=0) {
            if(cmd==4 || cmd==6){overlay=overlay==CONFIRM?TIMER:0;error="";}
            else if(cmd==5)interact();
        }
        guide(System.currentTimeMillis());
    }
    static void drawFarm() {
        if(a.F!=0 || a.a()!=17 || g.graphics==null)return;
        Graphics gr=g.graphics;
        int cx=gr.getClipX(),cy=gr.getClipY(),cw=gr.getClipWidth(),ch=gr.getClipHeight();
        try {
            gr.setClip(0,0,480,800);
            long now=System.currentTimeMillis();
            if(stage()==GF3WatermillState.BRANCHES) {
                locateCrates();
                for(int i=0;i<landmarks.length;i++)if(!state.has(i) && inside(crateX[i],crateY[i],-45,36,890,412))
                    GF3WatermillCrate.draw(crateX[i],crateY[i],zoom(),now);
            }
            if(overlay!=0)drawHud(gr,now);
        }catch(IOException missing){
            overlay=0;
        }finally {gr.setClip(cx,cy,cw,ch);}
    }
}
