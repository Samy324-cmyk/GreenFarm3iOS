import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import java.io.IOException;

/** New fan expansion. The original Watermill Wait dialogue remains intact. */
final class GF3Watermill {
    private static final GF3WatermillState state=new GF3WatermillState();
    private static final int NOOP=1, LETTER=2, BRANCH=3, STONE=4, WHEEL=5, START=6, COLLECT=7, DELIVER=8;
    private static int action;
    private static String currentTitle;
    private static boolean chromeSaved;
    private static short shopVisible,shopEnabled;
    private static final int[] button=new int[4];
    private static final Image[][] sprites={new Image[4],new Image[4]};
    private static final String BASE="El molino del tío Hal";

    static void load(byte[] data) {state.read(data);action=0;currentTitle=null;}
    static void save(byte[] data) {state.write(data);}
    static boolean restored() {return state.stage>=GF3WatermillState.FIRST;}
    private static boolean eligible() {return a.f()>=18 && a.h(9001) && a.h(9304);}
    static boolean mailboxReady() {return a.F==0 && ((state.stage==0 && eligible()) || state.stage==GF3WatermillState.BREAD && state.canDeliver(a.g(0,GF3WatermillState.PAN)));}

    private static boolean show(String title,String body,int act) {
        action=act;currentTitle=title;
        a.a(title,body,7,0);
        return true;
    }

    static boolean mailbox() {
        if(!mailboxReady())return false;
        if(state.stage==0)return show("La carta del tío Hal",
            "¡Encontré los planos de la rueda de tu tío! Ve al viejo molino. Te dejé repuestos junto al cauce.\n\nHarold",LETTER);
        return show("Pan para el vecino","¿Este pan salió de tu primera molienda? ¡Deja uno en el buzón para Harold!",DELIVER);
    }

    static boolean mill() {
        if(a.F!=0)return false;
        if(state.stage==0) {
            return eligible() && show(BASE,"Harold te dejó una carta en el buzón.",NOOP);
        }
        if(state.stage==1)return show("Que vuelva a correr el agua","Hay ramas entre los tablones. Pulsa la flecha para sacarlas del cauce.",BRANCH);
        if(state.stage==2)return show("Que vuelva a correr el agua","¡Una menos! Retira las piedras que atoran la compuerta.",STONE);
        if(state.stage==3)return show("La primera vuelta","Harold dejó madera y piedra de repuesto. Coloca la rueda y abre la compuerta.",WHEEL);
        long now=System.currentTimeMillis();
        if(state.ready!=0L) {
            if(state.ripe(now))return show("Harina lista","Recoge las 3 harinas de la tanda. Si el granero está lleno, el saco se queda aquí.",COLLECT);
            long min=(state.timeLeft(now)+59999L)/60000L;
            return show(BASE,"Moliendo trigo. Falta: "+min+" min.",NOOP);
        }
        if(state.stage==GF3WatermillState.BREAD && !state.canDeliver(a.g(0,GF3WatermillState.PAN)))
            return show("Pan para el vecino","Hornea un pan con la harina en la cocina de la mansión. Luego llévalo al buzón de Harold.",NOOP);
        if(state.stage==GF3WatermillState.BREAD)
            return show("Pan para el vecino","Tu pan está listo. Llévalo al buzón para Harold.",NOOP);
        if(a.g(0,GF3WatermillState.WHEAT)<GF3WatermillState.INPUT)
            return show(BASE,"Necesitas 4 trigos para poner una tanda. Producirá 3 harinas en 12 minutos.",NOOP);
        return show(BASE,"Pulsa la flecha para moler 4 trigos y obtener 3 harinas en 12 minutos.",START);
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
        int cmd=action;
        action=0;currentTitle=null;
        long now=System.currentTimeMillis();
        if(cmd>=LETTER && cmd<=WHEEL) {
            if(state.clear(cmd-LETTER) && cmd==WHEEL) {
                a.c(53);
                GF3Presentation.saveNow();
            } else GF3Presentation.saveNow();
        } else if(cmd==START && state.idle() && a.changeStock(0,GF3WatermillState.WHEAT,-GF3WatermillState.INPUT)) {
            if(!state.start(now))a.changeStock(0,GF3WatermillState.WHEAT,GF3WatermillState.INPUT);
            else GF3Presentation.saveNow();
        } else if(cmd==COLLECT && state.ripe(now)) {
            if(a.b(5)+GF3WatermillState.OUTPUT<=a.c() && a.changeStock(0,GF3WatermillState.FLOUR,GF3WatermillState.OUTPUT)) {
                state.collected(now,a.g(0,GF3WatermillState.PAN));
                a.c(38);GF3Presentation.saveNow();
            }else show("Granero lleno","Libera espacio y vuelve por tu harina. No se pierde la tanda.",NOOP);
        } else if(cmd==DELIVER && state.canDeliver(a.g(0,GF3WatermillState.PAN)) && a.changeStock(0,GF3WatermillState.PAN,-1)) {
            state.deliver();GF3Presentation.saveNow();
            show("El molino vuelve a la vida","¡Gracias por el pan! Tu tío Hal estaría orgulloso. Ya puedes moler trigo siempre que quieras.",NOOP);
        }
        if(action==0)GF3KitchenQueue.leaveWatermillDialogue();
        return true;
    }

    private static boolean newSprite(f actor) {
        return actor.E==184 && actor.q==50 && actor.y==27 && a.F==0 && restored();
    }

    static boolean originalUnderlay(f actor,int visibility) {
        return !newSprite(actor) && actor.a(visibility);
    }

    static boolean renderOriginal(f actor,int visibility) {
        boolean visible=actor.a(visibility);
        if(!visible || !newSprite(actor))
            return visible;
        int size=a.B<75?1:0;
        int step=(int)((System.currentTimeMillis()/230L)%4);
        Image im=sprites[size][step];
        try {
            if(im==null)im=sprites[size][step]=Image.createImage("/gf3-watermill-"+size+"-"+step+".png");
            g.graphics.drawImage(im,g.L-actor.v+130*a.B/100-im.getWidth(),actor.u-126*a.B/100,Graphics.TOP|Graphics.LEFT);
            return false;
        } catch(IOException missing) {return true;}
    }
}
