import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import java.io.IOException;

/** Pet-care level-up, using Android dialog controls and the resident's sprite sheet. */
final class GF3PetLevel {
    private static final int GUI=4;
    private static f pending;
    private static f active;
    private static int pendingLevel,pendingBills,level,bills;
    private static k preview, confetti;
    private static boolean entered;
    private static final Image[] icons=new Image[2];
    private static final int[] chrome={5,8,11};
    private static final int[] savedXY=new int[6];

    static void queue(f pet,int newLevel,int reward) {
        pending=pet;
        pendingLevel=newLevel;pendingBills=reward;
    }

    static boolean open() {
        if(pending==null || a.F!=0 || a.screen()!=17 || a.transition!=-1)return false;
        active=pending;pending=null;level=pendingLevel;bills=pendingBills;
        a.a(GF3PetLevelData.TEXT[0],"",7,0);
        return true;
    }

    private static void layout(boolean on) {
        short[][] controls=a.controls[GUI];
        for(int i=0;i<chrome.length;i++){
            short[] row=controls[chrome[i]];
            if(on){
                savedXY[2*i]=row[2];savedXY[2*i+1]=row[3];
                row[2]=(short)GF3PetLevelData.CHROME[2*i];
                row[3]=(short)GF3PetLevelData.CHROME[2*i+1];
            } else {
                row[2]=(short)savedXY[2*i];row[3]=(short)savedXY[2*i+1];
            }
        }
    }

    private static void drawIcons() {
        Graphics gr=g.graphics;
        if(gr==null)return;
        for(int i=0;i<icons.length;i++) {
            try {
                if(icons[i]==null)icons[i]=Image.createImage("/gf3-pet-level-"+i+".png");
                Image icon=icons[i];
                gr.drawImage(icon,480-GF3PetLevelData.ICON_XY[2*i+1]-icon.getWidth(),
                    GF3PetLevelData.ICON_XY[2*i],Graphics.TOP|Graphics.LEFT);
            } catch(IOException absent) {}
        }
    }

    static boolean dialogue(int event) {
        if(active==null && GF3Watermill.handleDialogue(event))return true;
        if(active==null && GF3KitchenQueue.dismissWatermill(event))return true;
        if(active==null) {
            if(event==3)GF3Watermill.hideMarket();
            boolean nativeResult=a.gf3PriorPetLevelDialog(event);
            if(event==1)GF3Watermill.hideMarket();
            return nativeResult;
        }
        if(event==1) {
            boolean result=a.gf3PriorPetLevelDialog(event);
            layout(true);
            a.showControl(GUI,30,false);
            a.enableControl(GUI,30,false);
            entered=true;
            if(a.art!=null && active.E>=0 && active.E<a.art.length && a.art[active.E]!=null) {
                preview=new k(a.art[active.E],GF3PetLevelData.ANCHOR[0],GF3PetLevelData.ANCHOR[1]);
                preview.b(0,1);
            }
            e effect=a.art[85];
            if(effect==null){
                // Match the ordinary farm level-up registration. The raw
                // first record is only its texture; the native loader also
                // assembles the effect's animation after loading the pack.
                a.a(0,85,15,0,24,0,-1);
                g.gf3Open("/5");
                try {a.b(0);} finally {g.l();}
                effect=a.art[85];
            }
            if(effect!=null){
                confetti=new k(effect,400,240);
                confetti.b(0,1);
            }
            return result;
        }
        if(event==2 && confetti!=null)confetti.c(g.N);
        if(event==3 && entered) {
            for(int i=0;i<GF3PetLevelData.VISIBLE.length;i++)
                a.showControl(GUI,GF3PetLevelData.VISIBLE[i],true);
            try {
                boolean result=a.gf3PriorPetLevelDialog(event);
                drawIcons();
                a.a(Integer.toString(level),GUI,GF3PetLevelData.NEW_LEVEL,0,0);
                a.a(Integer.toString(bills),GUI,GF3PetLevelData.BILLS,0,0);
                a.a(GF3PetLevelData.TEXT[1],GUI,GF3PetLevelData.REWARDS,0,0);
                a.b(GF3PetLevelData.TEXT[2],GUI,GF3PetLevelData.INSTRUCTION,0,0);
                a.a(GF3PetLevelData.TEXT[3],GUI,GF3PetLevelData.LEVEL_UP,0,0);
                if(preview!=null)preview.gf3Render();
                if(confetti!=null && !confetti.gf3Finished())confetti.gf3Render();
                return result;
            } finally {
                for(int i=0;i<GF3PetLevelData.VISIBLE.length;i++)
                    a.showControl(GUI,GF3PetLevelData.VISIBLE[i],false);
            }
        }
        if(event==5) {
            if(entered)layout(false);
            entered=false;
            preview=null;
            confetti=null;
            active=null;
        }
        return a.gf3PriorPetLevelDialog(event);
    }
}
