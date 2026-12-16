import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import java.lang.reflect.Array;
import org.recompile.mobile.Mobile;
import org.recompile.mobile.PlatformImage;

/** Focused in-engine shoreline regression. The campaign is tested separately. */
final class WatermillRiverProbe {
    private static void snap(String file) throws Exception {
        BufferedImage im=new BufferedImage(800,480,BufferedImage.TYPE_INT_RGB);
        PlatformImage lcd=Mobile.getPlatform().getLcdFrontbuffer();
        synchronized(lcd) {
            int[] pixels=lcd.getDataBuffer();
            for(int y=0;y<480;y++)for(int x=0;x<800;x++)im.setRGB(x,y,pixels[x*480+479-y]);
        }
        ImageIO.write(im,"png",new File(file+".png"));
    }
    static void run() throws Exception {
        WatermillGameplay.init();
        Class<?> game=WatermillGameplay.game, helper=WatermillGameplay.helper, actor=WatermillGameplay.actor;
        Object mill=WatermillGameplay.mill, state=WatermillGameplay.state;
        for(int zoom:new int[]{100,50,75}){
            if(zoom==50)ZoomProbe.toggle(game);
            if(zoom==75){
                synchronized(WatermillGameplay.lock){
                    WatermillGameplay.method(actor,"e",void.class,int.class).invoke(null,zoom);
                }
            }
            WatermillGameplay.waitScreen(17);
            WatermillGameplay.check(WatermillGameplay.i(game,null,"B")==zoom,"Expected zoom "+zoom);
            WatermillGameplay.focus(mill);
            synchronized(WatermillGameplay.lock){
                WatermillGameplay.vf(WatermillGameplay.engine,"stage",int.class).setInt(state,0);
                WatermillGameplay.method(helper,"refreshScenery",void.class).invoke(null);
            }
            Thread.sleep(450);snap("river-before-"+zoom);
            synchronized(WatermillGameplay.lock){
                WatermillGameplay.vf(WatermillGameplay.engine,"stage",int.class).setInt(state,6);
                WatermillGameplay.method(helper,"refreshScenery",void.class).invoke(null);
            }
            Thread.sleep(450);
            int u=WatermillGameplay.i(actor,mill,"u"),v=WatermillGameplay.i(actor,mill,"v");
            System.out.println("MILL_ORIGIN "+zoom+" "+u+" "+v);
            for(int n=0;n<16;n++){snap("river-"+zoom+"-"+n);Thread.sleep(93);}
            Class<?> im=Class.forName("javax.microedition.lcdui.Image");
            Object[][] frames=(Object[][])WatermillGameplay.vf(helper,"sprites",Array.newInstance(im,0,0).getClass()).get(null);
            Object[] current=frames[zoom==50?1:0];
            if(zoom==75)current=(Object[])WatermillGameplay.vf(helper,"scaled",Array.newInstance(im,0).getClass()).get(null);
            int ready=0;
            for(Object picture:current)if(picture!=null){
                if((Integer)im.getMethod("getWidth").invoke(picture)!=220*zoom/100 ||
                   (Integer)im.getMethod("getHeight").invoke(picture)!=246*zoom/100)
                    throw new AssertionError("Wrong wheel size at "+zoom);
                ready++;
            }
            WatermillGameplay.check(ready>=10,"Expected most splash phases at zoom "+zoom+" got "+ready);
            WatermillGameplay.vf(helper,"openAfterLesson",boolean.class).setBoolean(null,false);
            WatermillGameplay.vf(WatermillGameplay.engine,"lessonSeen",boolean.class).setBoolean(state,true);
            int tx=u-68*zoom/100,ty=v-34*zoom/100;
            WatermillGameplay.tap(479-ty,tx);
            WatermillGameplay.waitScreen(27);
            WatermillGameplay.recipeClose();
            System.out.println("WATERMILL_RIVER_OK zoom="+zoom+" loaded="+ready);
        }
    }
}
