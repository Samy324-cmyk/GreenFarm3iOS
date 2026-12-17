import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import javax.imageio.ImageIO;
import org.recompile.mobile.Mobile;
import org.recompile.mobile.PlatformImage;

/** Check actual MIDlet menu taps, products and timers on an isolated farm.
 * Only seed the restored mill and pantry, then advance each verified deadline. */
final class WatermillRecipesProbe {
    private record Recipe(String name, int x, int y, int input, int cost, int output, int count, int minutes) {}
    private static final Recipe[] recipes = {
        new Recipe("harina", 106,359, 9,4,28,3,12),
        new Recipe("tela", 276,359, 3,3,141,2,12),
        new Recipe("sueter", 106,188, 141,2,142,1,20),
        new Recipe("calcetines", 276,188, 141,1,143,1,8)
    };
    private static final int[] products = {9,28,3,141,142,143};
    private static final Path save = Path.of("batch.txt");
    private static Class<?> game, lock, engine;
    private static Object state;

    private static void init() throws Exception {
        WatermillGameplay.init();
        game=WatermillGameplay.game; lock=WatermillGameplay.lock;
        engine=WatermillGameplay.engine; state=WatermillGameplay.state;
    }
    private static void check(boolean ok,String why){WatermillGameplay.check(ok,why);}
    private static long deadline() throws Exception {
        return WatermillGameplay.vf(engine,"ready",long.class).getLong(state);
    }
    private static int[] inventory() throws Exception {
        int[] stock=new int[products.length+1];
        for(int i=0;i<products.length;i++)stock[i]=WatermillGameplay.stock(products[i]);
        stock[products.length]=WatermillGameplay.bills();
        return stock;
    }
    private static void verify(int[] expected,int product,int delta) throws Exception {
        for(int i=0;i<products.length;i++)if(products[i]==product)expected[i]+=delta;
        int[] actual=inventory();
        check(Arrays.equals(actual,expected),"Expected "+Arrays.toString(expected)+" got "+Arrays.toString(actual));
    }
    static void shot(String name) throws Exception {
        PlatformImage lcd=Mobile.getPlatform().getLcdFrontbuffer();
        BufferedImage image=new BufferedImage(800,480,BufferedImage.TYPE_INT_RGB);
        int[] pixels;
        synchronized(lcd){pixels=lcd.getDataBuffer().clone();}
        for(int x=0;x<800;x++)for(int y=0;y<480;y++)image.setRGB(x,y,pixels[x*480+479-y]);
        ImageIO.write(image,"png",new File(name+".png"));
    }
    private static void touch(int index) throws Exception {
        Recipe r=recipes[index];
        WatermillGameplay.tap(479-r.y,r.x);
        WatermillGameplay.waitScreen(27);
    }
    private static void start(int index) throws Exception {
        Recipe r=recipes[index];
        int[] before=inventory();
        touch(index);
        shot(r.name);
        verify(before,0,0);
        long delay=r.minutes*60000L, now=System.currentTimeMillis();
        WatermillGameplay.recipeAction();
        long end=deadline();
        check(now+delay<=end && end<=System.currentTimeMillis()+delay,"Wrong duration: "+r.name);
        verify(before,r.input,-r.cost);
        touch((index+1)%recipes.length);
        WatermillGameplay.recipeAction();
        check(deadline()==end && WatermillGameplay.i(engine,state,"recipe")==index,
                "A running batch was replaced: "+r.name);
        verify(before,0,0);
    }
    private static void collect(int index) throws Exception {
        Recipe r=recipes[index];
        int[] before=inventory();
        synchronized(lock){
            WatermillGameplay.vf(engine,"ready",long.class).setLong(state,System.currentTimeMillis()-1L);
        }
        Thread.sleep(450);
        if(index==3)shot("lista");
        WatermillGameplay.recipeAction();
        check(deadline()==0L && WatermillGameplay.stage()==5,"Expected bread mission after "+r.name);
        verify(before,r.output,r.count);
        System.out.println("MILL_RECIPE_OK "+r.name+" "+r.minutes+" min");
    }
    private static String batch() throws Exception {
        return WatermillGameplay.i(engine,state,"recipe")+" "+deadline()+" "+Arrays.toString(inventory());
    }
    static void play() throws Exception {
        init();
        synchronized(lock){
            int[] cc=(int[])WatermillGameplay.vf(game,"cc",int[].class).get(null);
            cc[1]=9001;cc[49]=9049;cc[303]=-1;
            int[] prior={9297,9299,9301,9302,9303,9304};
            System.arraycopy(prior,0,cc,297,prior.length);
            WatermillGameplay.method(game,"X",void.class,int.class).invoke(null,28);
            WatermillGameplay.vf(game,"C",int.class).setInt(null,-1);
            WatermillGameplay.vf(engine,"stage",int.class).setInt(state,4);
            WatermillGameplay.vf(engine,"materials",int.class).setInt(state,7);
            for(int id : new int[]{141,142,143})check(WatermillGameplay.stock(id)==0,"New stock on old save");
            check(WatermillGameplay.change(9,4),"Seed wheat");
            check(WatermillGameplay.change(3,6),"Seed wool");
        }
        TextileSalesProbe.orders(false);
        Thread.sleep(600);
        WatermillGameplay.millTouch();WatermillGameplay.waitScreen(19);
        WatermillGameplay.arrow();WatermillGameplay.waitScreen(27);
        int[] before=inventory();
        for(int i=1;i<recipes.length;i++)touch(i);
        WatermillGameplay.recipeAction();
        check(deadline()==0L && WatermillGameplay.stage()==4,"First batch must require flour");
        verify(before,0,0);
        start(0);collect(0);
        WatermillGameplay.recipeClose();
        Thread.sleep(850);
        WatermillGameplay.openRecipe();
        touch(2);WatermillGameplay.recipeAction();
        check(deadline()==0L,"A sweater requires fabric");
        start(1);collect(1);
        start(2);collect(2);
        start(1);collect(1);
        start(3);
        WatermillGameplay.recipeClose();
        TextileSalesProbe.orders(true);
        WatermillGameplay.method(lock,"saveNow",void.class).invoke(null);
        Files.writeString(save,batch());
        System.out.println("WATERMILL_RECIPES_OK "+batch());
    }
    static void reload() throws Exception {
        init();
        check(batch().equals(Files.readString(save)) && deadline()>System.currentTimeMillis(),
                "Batch changed on cold restart: "+batch());
        WatermillGameplay.openRecipe();
        Thread.sleep(400);
        shot("en-proceso");
        collect(3);
        WatermillGameplay.recipeClose();
        TextileSalesProbe.sell();
        System.out.println("WATERMILL_RELOAD_RECIPES_OK");
    }
}
