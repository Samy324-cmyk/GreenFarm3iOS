import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import java.io.IOException;

/** Offline fan expansion; scenery, construction and milling have distinct lifecycles. */
final class GF3Watermill {
    private static final GF3WatermillState state=new GF3WatermillState();
    private static final int NOOP=1, LETTER=2, DELIVER=3, FIRST_MILL=4,
            STORY_HONEY=5, STORY_HAL=6, STORY_FLOUR=7, STORY_SWEATER=8, STORY_SOCKS=9;
    // Original Android ledger: honey candy, restaurant proposal and preparations.
    private static final int HONEY_CANDY=9305, RESTAURANT_IDEA=9121, RESTAURANT_PREP=9148;
    private static final int STORY_FLOUR_COST=2;
    private static final int BUILD=1, TIMER=2, CONFIRM=3;
    private static int action,pressed=-1,px,py,worldCommand=-1;
    private static boolean dragging;
    private static volatile int overlay,left,top;
    private static volatile int panelCommand;
    private static volatile boolean recipeOpen;
    private static boolean selected,readySeen,openAfterLesson,breadNotice,follow;
    private static boolean waitingForBread;
    private static k hand;
    private static e handArt;
    private static int handClip=-1,clockSeconds=-1;
    private static String clockText;
    private static long handTick;
    private static long dustFlash;
    private static final int RECIPE_X=36,RECIPE_Y=278,RECIPE_W=165,RECIPE_H=165;
    private static final int CHOOSE=7;
    private static final int WORK_X=552,WORK_Y=381;
    private static final short[] nativeControl=new short[23];
    private static volatile int panelPress=-1;
    private static int panelX,panelY,pressScreen;
    private static boolean panelCaptured;
    private static String currentTitle;
    private static boolean chromeSaved;
    private static short shopVisible,shopEnabled;
    private static final int[] button=new int[4];
    private static final int RIVER_PHASES=12;
    private static final Image[][] sprites={new Image[RIVER_PHASES],new Image[RIVER_PHASES]};
    private static final Image[] scaled=new Image[RIVER_PHASES+1];
    private static int scaledZoom;
    private static final int[] landmarks={15,18,27,15,18,27};
    private static final int[] dx={73,42,155,-45,-75,267},dy={53,62,53,87,98,87};
    private static final int[] JUNK={8412,8413,8414,8417,8423};
    private static final String[] PARTS={"madera para la rueda","el eje de la rueda","la compuerta del molino"};
    private static final int[] crateX=new int[landmarks.length],crateY=new int[landmarks.length];
    private static final f[] result=new f[1];
    private static final String BASE="El molino del tío Hal";
    private static final int W=413,H=182,BILL=GF3WatermillState.SKIP;
    private static final int BUTTON_X=184,BUTTON_Y=122,BUTTON_W=206,BUTTON_H=40;
    private static final int PLATE=0,CLOCK=1,BILLS=2,WHEAT=3,FLOUR=4,INFO=5,TRACK=6,FILL=7,CAP=8;
    private static final int WOOL=9,FABRIC=10,SWEATER=11,SOCKS=12,CHECK=13,NEXT=14;
    private static final String[] UI={"plate","clock","bills","wheat","flour","recipe-info","track","fill","cap",
                                      "wool","fabric","sweater","socks","check","next"};
    private static final int[] SOURCE_ICON={WHEAT,WOOL,FABRIC,FABRIC}, RESULT_ICON={FLOUR,FABRIC,SWEATER,SOCKS};
    private static final String[] PRODUCTS={"Harina","Tela refinada","Suéter","Calcetines"};
    private static final String[] INGREDIENTS={"trigo","lana","tela refinada","tela refinada"};
    private static final String[] REQUIRED={"unidades de trigo","ovillos de lana","piezas de tela refinada","pieza de tela refinada"};
    private static final String[] ACTIONS={"Moler trigo","Tejer tela","Hacer suéter","Tejer un par"};
    private static final Image[] ui=new Image[UI.length],work=new Image[2],dust=new Image[4];
    private static Image chamber;
    private static String error="";

    static void load(byte[] data) {
        panelCaptured=false;panelPress=-1;chromeSaved=false;selected=false;
        worldCommand=-1;dragging=false;
        follow=breadNotice=waitingForBread=false;hand=null;handArt=null;handClip=clockSeconds=-1;
        GF3WatermillGuide.clear();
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
            case GF3WatermillState.LOOM:return 9;
            case GF3WatermillState.WALT:return 10;
            case GF3WatermillState.HAROLD:return 11;
            default:return -1;
        }
    }
    static boolean mailboxReady() {
        if(a.F!=0)return false;
        int scene=storyCard();
        return stage()==0 && eligible() ||
            stage()==GF3WatermillState.BREAD && state.canDeliver(a.g(0,GF3WatermillState.PAN)) ||
            scene==6 && a.g(0,GF3WatermillState.HONEY)>=1 ||
            scene==8 && a.g(0,GF3WatermillState.FLOUR)>=STORY_FLOUR_COST ||
            scene==10 && a.g(0,GF3WatermillState.SWEATER)>=1 ||
            scene==11 && a.g(0,GF3WatermillState.SOCKS)>=1;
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
        if(act==LETTER || act==FIRST_MILL)GF3FarmAudio.watermillTheme(false);
        else if(act==DELIVER || act==STORY_HAL)GF3FarmAudio.watermillTheme(true);
        if(act==LETTER || act==STORY_HONEY || act==STORY_FLOUR || act==STORY_SWEATER || act==STORY_SOCKS)GF3FarmAudio.watermillLetter();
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
        if(storyCard()==10)return show("Un suéter para Walt",
            "Walt se levanta de madrugada para revisar la rueda. ¡Y hace un frío junto al río! ¿Le dejamos un suéter en el buzón?",STORY_SWEATER);
        if(storyCard()==11)return show("Pies calientitos",
            "Harold nos escribió desde la otra orilla. Se le mojaron los pies al cruzar el río. ¿Le mandamos un par de calcetines?",STORY_SOCKS);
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
        error="";pressed=-1;GF3WatermillGuide.clear();a.c(61);
        return true;
    }

    private static boolean finish(boolean expedited) {
        if(!state.completeBuild(System.currentTimeMillis(),expedited))return false;
        boolean wasOpen=overlay!=0;overlay=0;
        refreshScenery();error="";GF3FarmAudio.watermillBuild(true);GF3Presentation.saveNow();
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
            if(state.build(now)) {refreshScenery();overlay=TIMER;GF3FarmAudio.watermillBuild(false);GF3Presentation.saveNow();}
        } else if(overlay==TIMER) {
            if(!finish(false)) {overlay=CONFIRM;error="";a.c(61);}
        } else if(overlay==CONFIRM) {
            if(finish(false))return;
            if(a.e()<BILL || !a.f(BILL)) {error="No tienes suficientes billetes.";a.c(56);return;}
            if(!finish(true))a.wmRefund(BILL);
        }
    }

    private static void millAction() {
        long now=System.currentTimeMillis();
        if(!recipeEnabled(now))return;
        if(state.ripe(now)) {
            int count=state.yieldCount();
            if(a.b(5)+count<=a.c() && a.changeStock(0,state.product(),count)) {
                if(stage()==GF3WatermillState.FIRST)breadNotice=true;
                state.collected(now,a.g(0,GF3WatermillState.PAN));
                error="";dustFlash=now;GF3FarmAudio.watermillCollect();GF3Presentation.saveNow();
            }else {error="Granero lleno. Haz espacio.";a.c(56);}
        } else if(a.changeStock(0,state.ingredient(),-state.cost())) {
            if(!state.start(now))a.changeStock(0,state.ingredient(),state.cost());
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
        if(state.idle()){
            int card=storyCard();
            if(card==7)state.select(GF3WatermillState.MILL_FLOUR);
            else if(card>=9 && !mailboxReady()){
                int fabric=a.g(0,GF3WatermillState.FABRIC);
                state.select(card==10 && fabric>=2?GF3WatermillState.KNIT_SWEATER:
                    card==11 && fabric>=1?GF3WatermillState.KNIT_SOCKS:GF3WatermillState.WEAVE);
            }
        }
        selected=state.ready!=0L || stage()!=GF3WatermillState.FIRST;
        readySeen=state.ripe(System.currentTimeMillis());dustFlash=0L;
        recipeOpen=true;a.a(27);return true;
    }

    static boolean recipeOpen(){return recipeOpen;}

    static boolean recipeScreen(int phase) {
        if(phase==0 || phase==1)return a.gf3HomeMill(phase);
        if(phase==5){panelPress=-1;recipeOpen=false;panelCommand=0;GF3FarmAudio.watermillClose();return a.gf3HomeMill(phase);}
        if(phase==4)GF3FarmAudio.watermillClose();
        if(phase==2){
            int cmd=panelCommand;panelCommand=0;
            if(cmd==4 || g.i()==19){GF3FarmAudio.watermillClose();a.c(61);a.q(17);return true;}
            if(cmd>=CHOOSE && !breadNotice && state.select(cmd-CHOOSE)){selected=true;error="";dustFlash=0L;a.c(61);}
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
        if(cmd==LETTER && state.accept((int)(System.currentTimeMillis()>>>1))) {follow=true;GF3Presentation.saveNow();}
        else if(cmd==STORY_HONEY && storyCard()==6 &&
                a.changeStock(0,GF3WatermillState.HONEY,-1) && state.advanceStory(0)) {
            GF3FarmAudio.watermillDelivered();
            GF3Presentation.saveNow();
            show("La carta de Harold","«Gracias por la miel. Dile a Hal que todavía me acuerdo de su cuaderno del molino. Ahí anotaba los encargos de todo el pueblo. Harold»",NOOP);
        }
        else if(cmd==STORY_HAL && storyCard()==7 && state.advanceStory(1)){
            openAfterLesson=true;GF3Presentation.saveNow();
        }
        else if(cmd==STORY_FLOUR && storyCard()==8 &&
                a.changeStock(0,GF3WatermillState.FLOUR,-STORY_FLOUR_COST) && state.advanceStory(3)) {
            GF3FarmAudio.watermillDelivered();
            GF3Presentation.saveNow();
            show("De la rueda a la mesa","Humphrey recibió los sacos. Harold dejó una nota: «Antes esperaba a Hal junto al río. Ahora esperaré el pan en la mansión. Guárdenme un lugar».",NOOP);
        }
        else if(cmd==STORY_SWEATER && storyCard()==10 &&
                a.changeStock(0,GF3WatermillState.SWEATER,-1) && state.advanceStory(GF3WatermillState.WALT)){
            GF3FarmAudio.watermillDelivered();GF3Presentation.saveNow();
            show("Una nota de Walt","«¡Me quedó a la medida! Mañana voy a estrenar mi suéter en el molino. Gracias por acordarte de mí».",NOOP);
        }
        else if(cmd==STORY_SOCKS && storyCard()==11 &&
                a.changeStock(0,GF3WatermillState.SOCKS,-1) && state.advanceStory(GF3WatermillState.HAROLD)){
            GF3FarmAudio.watermillDelivered();GF3Presentation.saveNow();
            show("Una carta de Harold","«¡Qué suaves están los calcetines! Hal decía que su rueda podía vestir a todo el pueblo. Ya veo que tenía razón».",NOOP);
        }
        else if(cmd==FIRST_MILL){
            state.lessonSeen=true;openAfterLesson=true;
            GF3Presentation.saveNow();
        }
        else if(cmd==DELIVER && state.canDeliver(a.g(0,GF3WatermillState.PAN)) && a.changeStock(0,GF3WatermillState.PAN,-1)) {
            state.deliver();GF3FarmAudio.watermillDelivered();GF3Presentation.saveNow();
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
    private static boolean firstLesson() {return stage()==GF3WatermillState.FIRST || breadNotice;}
    private static int cardX(int i) {return firstLesson()?RECIPE_X:23+171*(i%2);}
    private static int cardY(int i) {return RECIPE_Y-171*(i/2);}
    private static boolean recipeEnabled(long now) {
        return !breadNotice && selected && (state.ripe(now) || state.idle() && a.g(0,state.ingredient())>=state.cost());
    }
    private static int panelHit(int x,int y) {
        if(pointerMenu()){
            if(inside(x,y,710,6,85,86))return 4;
            if(state.idle() && !breadNotice){
                for(int i=0;i<(firstLesson()?1:GF3WatermillState.RECIPES);i++)
                    if(inside(x,y,cardX(i),cardY(i),RECIPE_W,RECIPE_H))return CHOOSE+i;
            }
            if(inside(x,y,WORK_X,WORK_Y,BUTTON_W,BUTTON_H) && recipeEnabled(System.currentTimeMillis()))return 5;
            return -1;
        }
        if(inside(x,y,left+W-48,top,48,45))return 4;
        if(inside(x,y,left+BUTTON_X,top+BUTTON_Y,BUTTON_W,BUTTON_H) && (overlay!=CONFIRM || a.e()>=BILL))return 5;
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
            panelPress=-1;
        }
        return true;
    }
    private static int worldHit(int x,int y) {
        if(stage()==GF3WatermillState.BRANCHES){
            for(int i=0;i<landmarks.length;i++)
                if(!state.has(i) && GF3WatermillCrate.contains(x,y,crateX[i],crateY[i],zoom()))return i;
        }
        if(timerVisible(System.currentTimeMillis()) && timerPosition() &&
                inside(x,y,meterX,meterY-31,171,57))return GF3WatermillState.CRATES;
        return -1;
    }

    // The native farm also resolves objects on press (event 8). Waiting
    // until release can harvest a crop or open the manor behind a crate.
    // Take both edges on the game thread, after multipoint arbitration.
    static boolean worldPointer(int x,int y,int phase,boolean enabled) {
        if(phase<0){pressed=worldCommand=-1;dragging=false;return false;}
        if(phase==0){
            dragging=false;
            pressed=enabled && overlay==0?worldHit(x,y):-1;
            px=x;py=y;
            return pressed>=0;
        }
        if(pressed<0)return false;
        int key=pressed;
        if(phase==1)pressed=-1;
        if(Math.abs(x-px)>14 || Math.abs(y-py)>14)dragging=true;
        if(dragging){
            if(a.camera!=null && a.a()==17 && a.F==0){
                a.camera.c(a.camera.r+px-x,a.camera.s+py-y);
            }
            px=x;py=y;
        }else if(phase==1 && enabled && overlay==0 && key==worldHit(x,y)){
            worldCommand=key;
        }
        return true;
    }

    private static boolean openTarget(int key) {
        if(key==GF3WatermillState.CRATES)return mill();
        int found=state.openCrate(key);
        if(found==-1)return false;
        GF3FarmAudio.watermillFind(found>=0);GF3Presentation.saveNow();
        follow=true;GF3WatermillGuide.clear();
        String item=found>=0?PARTS[found]:g.c(JUNK[(-found-2+state.variation)%JUNK.length]);
        a.a(g.c(154)+item,7,0);
        return true;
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
        GF3Filter.shrink(pixels,width,height,w,h);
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
        int sec=(int)((left+999L)/1000L);
        if(sec!=clockSeconds){
            clockText=a.wmClock(sec);
            clockSeconds=sec;
        }
        return clockText;
    }

    private static void progress(Graphics gr,int x,int y,long left,long total)throws IOException {
        skin(gr,TRACK,x,y);
        int fill=GF3WatermillState.progress(left,total,147);
        if(fill<=0)return;
        int cx=gr.getClipX(),cy=gr.getClipY(),cw=gr.getClipWidth(),ch=gr.getClipHeight();
        try {
            // MIDP's 480 x 800 framebuffer is rotated relative to the HUD.
            gr.clipRect(g.L-y-17,x+12,14,fill);
            skin(gr,FILL,x+12,y+3);
            skin(gr,CAP,x+12,y+3);
        }finally {gr.setClip(cx,cy,cw,ch);}
    }

    private static int meterX,meterY;
    private static boolean timerVisible(long now) {
        return a.C==-1 && (state.building>now || state.ready>now);
    }
    private static boolean timerPosition() {
        f target=landmark(27);
        if(target==null || !inside(target.u,target.v,45,78,710,396))return false;
        meterX=Math.min(616,Math.max(13,target.u-85));
        meterY=Math.max(108,target.v-scale(124));
        return true;
    }
    private static void farmClock(Graphics gr,long now)throws IOException {
        if(!timerVisible(now) || !timerPosition())return;
        boolean build=state.building!=0L;
        long left=build?state.construction(now):state.timeLeft(now);
        progress(gr,meterX,meterY,left,build?GF3WatermillState.BUILD_MS:state.duration());
        label(clock(left),meterX,meterY-30,171,2,0,true);
    }

    private static Image icon(int idx)throws IOException {
        Image im=ui[idx];
        if(im==null)im=ui[idx]=Image.createImage("/gf3-watermill-ui-"+UI[idx]+".png");
        return im;
    }
    private static void skin(Graphics gr,int idx,int x,int y)throws IOException {
        Image im=icon(idx);
        gr.drawImage(im,g.L-y-im.getWidth(),x,Graphics.TOP|Graphics.LEFT);
    }
    private static void centered(Graphics gr,int idx,int x,int y)throws IOException {
        gr.drawImage(icon(idx),g.L-y,x,Graphics.VCENTER|Graphics.HCENTER);
    }

    private static void label(String text,int x,int y,int width,int font,int palette,boolean center) {
        a.a(text,x,y,width,0,0,center?1:0,font,palette,false,false);
    }

    // Use the MIDlet's own controls and pressed-state renderer without
    // modifying the shared templates or taking over another screen's input.
    private static void control(int panel,int row,int x,int y,int frame,int command,boolean enabled) {
        short[] c=nativeControl;
        if(a.controls==null || panel>=a.controls.length || a.controls[panel]==null ||
                row>=a.controls[panel].length || a.controls[panel][row]==null ||
                a.controls[panel][row].length<c.length)return;
        System.arraycopy(a.controls[panel][row],0,c,0,c.length);
        c[2]=(short)x;c[3]=(short)y;
        if(frame>=0){
            c[5]=20;c[6]=(short)frame;c[7]=255;c[8]=c[9]=0;
            c[17]=-1;c[21]=(short)(command==5?1:0);c[22]=0;
        }
        c[10]=1;c[18]=c[20]=(short)(enabled?1:0);c[19]=-1;
        int saved=a.bH;
        try {
            a.bH=enabled && panelPress==command?(panel<<16)|row:-1;
            a.gf3DrawControl(panel,c,0,0,row);
        }finally {a.bH=saved;}
    }
    private static void actionButton(Graphics gr,int x,int y,String caption,boolean enabled,boolean cost)throws IOException {
        control(recipeOpen?22:1,recipeOpen?96:92,x,y,enabled?54:55,5,enabled);
        int inset=cost?46:0;
        if(cost)skin(gr,BILLS,x+11,y+1);
        label(caption,x+inset,y+9,BUTTON_W-inset,1,1,true);
    }
    private static void arrow(int clip,int x,int y,long now) {
        e sheet=a.uiArt[3];
        if(sheet==null)return;
        if(handArt!=sheet || hand==null){
            handArt=sheet;hand=new k(sheet,0,0);handClip=-1;
        }
        if(handClip!=clip){hand.b(clip,-1);handClip=clip;}
        else if(now>handTick && now-handTick<250L)hand.c((int)(now-handTick));
        handTick=now;
        hand.a(x,y);hand.c();
    }

    private static void drawHud(Graphics gr,long now)throws IOException {
        f target=landmark(27);
        left=target==null?195:Math.max(13,Math.min(377,target.u-182));
        top=target==null?76:Math.max(82,Math.min(283,target.v-scale(118)-H));
        skin(gr,PLATE,left,top);
        control(1,92,left+W-45,top+6,142,4,true);
        String title=overlay==CONFIRM?"¿Adelantar la obra?":overlay==TIMER?"Obra del molino":"Restaurar molino";
        label(title,left+21,top+13,342,2,0,false);
        String one,two,note,btn;
        if(overlay==BUILD){
            skin(gr,CLOCK,left+24,top+58);
            one="Repuestos: 3/3";two="Duración: 30 min";
            note="Gratis";btn="Empezar obra";
        }else if(overlay==TIMER){
            skin(gr,CLOCK,left+24,top+58);
            long remain=state.construction(now);
            one=clock(remain);two="La obra sigue al salir.";
            progress(gr,left+211,top+62,remain,GF3WatermillState.BUILD_MS);
            note="Espera gratis";btn="Adelantar "+BILL;
        }else if(overlay==CONFIRM){
            skin(gr,BILLS,left+26,top+59);
            one="Terminar al instante";two="Tienes "+a.e()+" billetes.";
            note="Costo: "+BILL;btn="Confirmar "+BILL;
        }else return;
        label(one,left+81,top+58,305,1,0,false);
        label(error.length()>0?error:two,left+81,top+91,317,1,0,false);
        label(note,left+19,top+132,160,1,0,false);
        actionButton(gr,left+BUTTON_X,top+BUTTON_Y,btn,overlay!=CONFIRM || a.e()>=BILL,overlay!=BUILD);
        if(overlay==BUILD)arrow(2,left+BUTTON_X-4,top+BUTTON_Y+20,now);
        else if(overlay==TIMER)arrow(2,left+W-49,top+30,now);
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
        int x=(firstLesson()?293:386)+frame*5, y=(firstLesson()?221:184)-frame*8;
        gr.drawImage(mote,g.L-y-mote.getWidth(),x,Graphics.TOP|Graphics.LEFT);
    }

    private static void drawCard(Graphics gr,int i)throws IOException {
        int x=cardX(i),y=cardY(i);
        control(22,96,x,y,-1,CHOOSE+i,state.idle() && !breadNotice);
        label(PRODUCTS[i],x,y+15,RECIPE_W,firstLesson()?2:1,0,true);
        centered(gr,RESULT_ICON[i],x+RECIPE_W/2,y+85);
        label(GF3WatermillState.minutes(i)+" min",x,y+127,RECIPE_W,1,0,true);
        if(selected && state.recipe==i)skin(gr,CHECK,x+115,y+87);
    }

    private static void drawRecipe(Graphics gr,long now)throws IOException {
        int item=state.recipe,stock=a.g(0,state.ingredient());
        boolean ready=state.ripe(now), busy=state.ready!=0L && !ready;
        chamber(gr,now,busy);
        control(22,87,716,10,-1,4,true);
        skin(gr,INFO,365,216);                   // native confirm/details frame
        label("Molino de agua",33,25,470,2,0,false);
        label("Recetas",firstLesson()?39:26,firstLesson()?245:69,190,2,0,false);
        for(int i=0;i<(firstLesson()?1:GF3WatermillState.RECIPES);i++)drawCard(gr,i);
        if(firstLesson()){
            label("Molienda",388,235,350,2,0,false);
            skin(gr,WHEAT,387,282);skin(gr,FLOUR,575,273);
            label("Trigo "+stock+"/4",429,287,144,1,0,false);
            label("Harina x3",643,287,123,1,0,false);
        }else{
            label(PRODUCTS[item],388,235,350,2,0,false);
            centered(gr,SOURCE_ICON[item],415,298);
            label(stock+"/"+state.cost(),454,287,104,1,0,false);
            centered(gr,NEXT,567,298);
            centered(gr,RESULT_ICON[item],628,298);
            label("x"+state.yieldCount(),673,287,81,1,0,false);
        }
        if(busy){
            long remain=state.timeLeft(now);
            label(clock(remain),389,331,165,1,0,false);
            progress(gr,564,331,remain,state.duration());
        }
        else if(breadNotice)label("¡Recogiste 3 sacos de harina!",389,331,360,1,0,false);
        else if(ready)label("¡Tu pedido está listo!",389,331,360,1,0,false);
        else if(!selected)label("Toca la receta de harina",389,331,360,1,0,false);
        else if(now>=dustFlash && now-dustFlash<1600L)label("¡Guardado en el granero!",389,331,360,1,0,false);
        else if(stock<state.cost())label("Necesitas más "+INGREDIENTS[item],389,331,360,1,0,false);
        else if(firstLesson())label("Duración: 12 min",389,331,360,1,0,false);
        else label("Usa "+state.cost()+" "+REQUIRED[item],389,331,360,1,0,false);
        if(error.length()>0)label(error,387,354,368,1,0,false);
        boolean can=recipeEnabled(now);
        actionButton(gr,WORK_X,WORK_Y,ready?(firstLesson()?"Recoger harina":"Recoger"):busy?"En proceso":ACTIONS[item],can,false);
        if(breadNotice)arrow(2,712,46,now);
        else if(stage()==GF3WatermillState.FIRST && error.length()==0){
            if(!selected)arrow(0,RECIPE_X+RECIPE_W+4,RECIPE_Y+RECIPE_H/2,now);
            else if(can)arrow(2,WORK_X-4,WORK_Y+20,now);
            else if(busy)arrow(2,712,46,now);
        }
    }

    private static void focus(f target,boolean pointed) {
        // Only follow a step the player just advanced. Panning after that
        // remains manual, and the game's existing tutorial always wins.
        if(follow && pointed && a.camera!=null && g.ab==0 && pressed<0){
            a.camera.a(target.r,target.s,500);
            follow=false;
        }
    }
    private static void guide(long now) {
        int step=stage();
        if(overlay!=0 || a.F!=0 || a.C!=-1 || a.a()!=17){GF3WatermillGuide.clear();return;}
        f target;
        if(mailboxReady()){
            if(step==GF3WatermillState.BREAD && waitingForBread){follow=true;waitingForBread=false;}
            target=landmark(15);focus(target,GF3WatermillGuide.point(target,0,-90));return;
        }
        if(step==GF3WatermillState.BRANCHES){
            // Search a pair together, without giving away which box holds
            // the part. Never direct the player back to a completed pair.
            for(int i=0;i<GF3WatermillState.PARTS;i++)if((state.materials&(1<<i))==0){
                int site=state.has(i)?i+GF3WatermillState.PARTS:i;
                target=landmark(landmarks[site]);
                focus(target,GF3WatermillGuide.pointAt(target,dx[site],dy[site],65));
                return;
            }
        }else if(step==GF3WatermillState.REPAIR && state.building==0L ||
                (step==GF3WatermillState.FIRST || storyCard()==7 || storyCard()>=9) && (state.idle() || state.ripe(now))){
            target=landmark(27);focus(target,GF3WatermillGuide.point(target,0,-108));return;
        }else if(step==GF3WatermillState.BREAD){
            waitingForBread=true;target=landmark(18);focus(target,GF3WatermillGuide.point(target,0,-50));return;
        }
        GF3WatermillGuide.clear();
    }

    static void farmTick() {
        int target=worldCommand;worldCommand=-1;
        if(a.F!=0 || a.a()!=17){overlay=0;panelCommand=0;GF3WatermillGuide.clear();return;}
        if(target>=0 && overlay==0 && openTarget(target))return;
        if(openAfterLesson){openAfterLesson=false;openRecipe();return;}
        if(breadNotice && stage()==GF3WatermillState.BREAD && a.C==-1){
            breadNotice=false;follow=true;GF3WatermillGuide.clear();
            GF3FarmAudio.watermillTheme(true);
            a.a("En la cocina de la mansión, usa 2 de harina y 2 de leche para hacer pan. ¡Deja uno en el buzón para Harold!",7,0);
            return;
        }
        int cmd=panelCommand;panelCommand=0;
        if(!finish(false) && overlay!=0) {
            if(cmd==4 || cmd==6){overlay=overlay==CONFIRM?TIMER:0;error="";a.c(61);}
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
            else farmClock(gr,now);
        }catch(IOException missing){
            overlay=0;
        }finally {gr.setClip(cx,cy,cw,ch);}
    }
}
