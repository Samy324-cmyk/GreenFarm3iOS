import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import javax.imageio.ImageIO;
import org.recompile.mobile.Mobile;
import org.recompile.mobile.MobilePlatform;
import org.recompile.mobile.PlatformImage;

/** Compare the live, touch-selected shelves to the independent Android table oracle. */
final class MarketFrontProbe {
    private static Class<?> game,sprite,front;
    private static List<String> expected;
    private static int cash,toyCount;

    private static int integer(Class<?> type,String key)throws Exception {
        return (Integer)MarketProbe.field(type,null,key,int.class);
    }
    private static void tap(int x,int y)throws Exception {
        MobilePlatform.pointerPressed(x,y);Thread.sleep(95);
        MobilePlatform.pointerReleased(x,y);Thread.sleep(280);
    }
    private static int[] rect(int idx)throws Exception {
        short[] item=((short[][][])MarketProbe.field(game,null,"a",short[][][].class))[2][idx];
        Object[] art=(Object[])MarketProbe.field(game,null,"a",Array.newInstance(sprite,0).getClass());
        int[] r=new int[4];
        MarketProbe.method(sprite,"a",void.class,int.class,int.class,int[].class,int.class)
            .invoke(art[item[5]],(int)item[6],0,r,0);
        r[0]+=item[2];r[1]+=item[3];
        return r;
    }
    private static void hit(int[] bounds)throws Exception {
        tap(479-bounds[1]-bounds[3]/2,bounds[0]+bounds[2]/2);
    }
    private static void scroll()throws Exception {
        MobilePlatform.pointerPressed(175,710);
        for(int i=1;i<=16;i++){Thread.sleep(25);MobilePlatform.pointerDragged(175,710-i*34);}
        MobilePlatform.pointerReleased(175,166);Thread.sleep(500);
    }
    private static int[] meta(int wanted) {
        return Arrays.stream(expected.get(wanted).split(" ")).mapToInt(Integer::parseInt).toArray();
    }

    private static void doghouse(String action)throws Exception {
        ClassLoader loader=Mobile.getPlatform().loader;
        Class<?> actor=Class.forName("f",true,loader);
        if(action.equals("seed-house")) {
            Class<?> house=Class.forName("GF3Doghouse",true,loader);
            Object placed=MarketProbe.method(house,"placed",actor,actor).invoke(null,new Object[]{null});
            if(placed!=null)MarketProbe.method(game,"c",void.class,actor).invoke(null,placed);
            synchronized(Class.forName("GF3Presentation",false,loader)){
                ((int[])MarketProbe.field(game,null,"cc",int[].class))[297]=9297;
                MarketProbe.method(game,"X",void.class,int.class).invoke(null,10);
                MarketProbe.method(game,"f",void.class,int.class,int.class,boolean.class).invoke(null,298,0,false);
                ((int[])MarketProbe.field(game,null,"cb",int[].class))[0]=2;
            }
            return;
        }
        Class<?> tutorial=Class.forName("GF3DogTutorial",true,loader);
        Method menu=MarketProbe.method(game,"a",int.class);
        long end=System.currentTimeMillis()+20000;
        while(System.currentTimeMillis()<end) {
            if((Integer)menu.invoke(null)==19) {Thread.sleep(600);tap(145,450);}
            if((Integer)menu.invoke(null)==7 && integer(tutorial,"phase")==1029
                    && (Boolean)MarketProbe.field(tutorial,null,"shelfReady",boolean.class))break;
            Thread.sleep(100);
        }
        int count=(Character)MarketProbe.field(game,null,"c",char.class);
        int[] ids=(int[])MarketProbe.field(game,null,"V",int[].class);
        int[] prices=(int[])MarketProbe.field(game,null,"Q",int[].class);
        int[] bills=(int[])MarketProbe.field(game,null,"R",int[].class);
        if((Integer)menu.invoke(null)!=7 || count!=3 || prices[0]!=0 || bills[0]!=0
                || !Arrays.equals(Arrays.copyOf(ids,count),new int[]{1014,1015,1016}))
            throw new AssertionError("Training doghouse shelf, phase="+integer(tutorial,"phase")+" screen="+menu.invoke(null));
        System.out.println("SHOP_TRAINING_OK items=1014,1015,1016 firstPrice=0");
    }

    private static void firstPlot(String action)throws Exception {
        Method menu=MarketProbe.method(game,"a",int.class);
        if(action.equals("seed-plot")) {
            int stage=integer(game,"C"),screen=(Integer)menu.invoke(null);
            if(stage!=5 || screen!=18)
                throw new AssertionError("Expected the first wheat harvest, tutorial="+stage+" menu="+screen);
            // Resume at the guided purchase, well after the initial six wheat.
            MarketProbe.variable(game,"C",int.class).setInt(null,39);
            MarketProbe.variable(game,"f",boolean.class).setBoolean(null,false);
            MarketProbe.variable(game,"g",boolean.class).setBoolean(null,false);
            return;
        }
        if(action.equals("open-plot")) {
            long end=System.currentTimeMillis()+12000;
            while((Integer)menu.invoke(null)!=19 && System.currentTimeMillis()<end)Thread.sleep(80);
            Thread.sleep(600);tap(145,450);
            end=System.currentTimeMillis()+8000;
            while(integer(game,"C")!=40 && System.currentTimeMillis()<end)Thread.sleep(80);
            Thread.sleep(500);tap(44,745);
            end=System.currentTimeMillis()+9000;
            while((integer(front,"first")!=9 || (Integer)menu.invoke(null)!=7)
                    && System.currentTimeMillis()<end)Thread.sleep(80);
            if(integer(game,"C")!=41 || integer(front,"first")!=9)
                throw new AssertionError("Expected crop families, tutorial="+integer(game,"C")+" menu="+menu.invoke(null));
            int count=(Character)MarketProbe.field(game,null,"c",char.class);
            if(count!=3)throw new AssertionError("Expected crops, trees and hives");
            hit(rect(42));
            if(integer(front,"first")!=9)throw new AssertionError("An unrelated category advanced the introduction");
            System.out.println("FIRST_PLOT_CATEGORIES count=3");
        } else if(action.equals("select-plot")) {
            hit(rect(28));
            if((Integer)menu.invoke(null)!=7 || integer(front,"shelf")!=9 || integer(game,"C")!=41)
                throw new AssertionError("The crop-family tap did not lead to the plot shelf");
            int[] ids=(int[])MarketProbe.field(game,null,"V",int[].class);
            if(ids[0]!=3000)throw new AssertionError("First crop shelf shows "+ids[0]);
            System.out.println("FIRST_PLOT_SHELF first=3000");
        } else if(action.equals("buy-plot")) {
            hit(rect(28));Thread.sleep(900);
            Class<?> actor=Class.forName("f",true,Mobile.getPlatform().loader);
            Object placing=MarketProbe.field(game,null,"a",actor);
            if(placing==null || (Integer)menu.invoke(null)!=18 || integer(game,"C")!=42)
                throw new AssertionError("Plot did not enter placement, tutorial="+integer(game,"C")+" menu="+menu.invoke(null));
            System.out.println("FIRST_PLOT_OK stage=42 actor="+MarketProbe.field(actor,placing,"J",int.class));
        } else {
            Class<?> actor=Class.forName("f",true,Mobile.getPlatform().loader);
            Method total=MarketProbe.method(actor,"a",int.class,int.class,int.class);
            Method coins=MarketProbe.method(game,"d",int.class);
            int before=(Integer)total.invoke(null,0,49),cashBefore=(Integer)coins.invoke(null);
            int[][] buttons=(int[][])MarketProbe.field(game,null,"i",int[][].class);
            for(int[] box:buttons)if(box[5]==65598 && box[2]>0 && box[3]>0){hit(box);break;}
            Thread.sleep(600);
            int after=(Integer)total.invoke(null,0,49),paid=cashBefore-(Integer)coins.invoke(null);
            boolean finished=action.equals("finish-plot");
            if((!finished && after!=before+1) || paid!=10)
                throw new AssertionError("Confirmed plot count "+before+" -> "+after+", paid "+paid);
            if(finished) {
                long end=System.currentTimeMillis()+8000;
                while((Integer)menu.invoke(null)!=19 && System.currentTimeMillis()<end)Thread.sleep(100);
                if(integer(game,"C")!=43 || (Integer)menu.invoke(null)!=19)
                    throw new AssertionError("Tomato lesson did not follow both plots, stage="+integer(game,"C"));
                System.out.println("FIRST_PLOT_COMPLETE stage=43 totalCoinsSpent=20");
            } else System.out.println("FIRST_PLOT_PLACED count="+after+" cost="+paid);
        }
    }
    private static void select(int id)throws Exception {
        int[] expectedRow=meta(id);
        int tab=expectedRow[0],position=expectedRow[1];
        hit(rect(tab==4?122:tab==5?14:10+tab));
        if(integer(front,"tab")!=tab) throw new AssertionError("Tab did not open "+tab+" actual="+integer(front,"tab")+" screen="+MarketProbe.method(game,"a",int.class).invoke(null)+" tutorial="+integer(game,"C"));
        if(position>=0) {
            boolean visible=false;
            for(int attempt=0;attempt<4 && !visible;attempt++){
                int local=position-integer(game,"ct");
                if(local>=0 && local<6){
                    int[] box=rect(28+14*local);
                    int center=box[0]+box[2]/2;
                    if(box[2]>0 && center>38 && center<759){hit(box);visible=true;break;}
                }
                scroll();
            }
            if(!visible)throw new AssertionError("Could not touch category "+id);
        }
        if(integer(front,"shelf")!=id) throw new AssertionError("Selected shelf "+integer(front,"shelf")+" expected "+id);
        int[] actual=(int[])MarketProbe.field(game,null,"V",int[].class);
        int count=(Character)MarketProbe.field(game,null,"c",char.class);
        if(count!=expectedRow.length-2 || !Arrays.equals(Arrays.copyOf(actual,count),Arrays.copyOfRange(expectedRow,2,expectedRow.length)))
            throw new AssertionError("Live SKU mismatch for "+id+": "+Arrays.toString(actual));
        if(integer(game,"ct")==0){
            for(int card=0;card<Math.min(4,count);card++){
                int[] bounds=rect(28+14*card);
                int[] expectedBounds={42+182*card,200,160,200};
                if(!Arrays.equals(bounds,expectedBounds))
                    throw new AssertionError("Android card frame mismatch: "+Arrays.toString(bounds)
                        +" wanted "+Arrays.toString(expectedBounds));
            }
        }
        System.out.println("SHOP shelf="+id+" ids="+Arrays.toString(Arrays.copyOf(actual,count)));
    }
    private static void product(String command)throws Exception {
        String[] params=command.split("-");
        int category=Integer.parseInt(params[1]),wantSku=Integer.parseInt(params[2]),wantProduct=Integer.parseInt(params[3]);
        select(category);
        int[] live=(int[])MarketProbe.field(game,null,"V",int[].class);
        int index=-1;
        for(int i=0;i<live.length;i++)if(live[i]==wantSku){index=i;break;}
        if(index<0)throw new AssertionError("Product SKU missing "+wantSku);
        int local=-1;
        for(int attempt=0;attempt<5;attempt++){
            local=index-integer(game,"ct");
            if(local>=0 && local<6){
                int[] button=rect(41+14*local);
                int center=button[0]+button[2]/2;
                if(center>=42 && center<760)break;
            }
            scroll();
        }
        if(index<0 || local<0 || local>=6)throw new AssertionError("Product card not visible "+wantSku);
        int actual=(Integer)MarketProbe.method(front,"visibleProduct",int.class,int.class).invoke(null,local);
        if(actual!=wantProduct)throw new AssertionError(wantSku+" produces "+actual+", expected "+wantProduct);
        if(local==0 && (wantSku==3000 || wantSku==3012 || wantSku==3022)) {
            PlatformImage lcd=Mobile.getPlatform().getLcdFrontbuffer();
            int matching=0;
            synchronized(lcd){
                // The native palette body font (dark purple) appears here
                // under the plot card, but not under the apple tree or hive.
                for(int x=103;x<151;x++)for(int y=324;y<342;y++)
                    if((lcd.getDataBuffer()[x*480+479-y]&0xffffff)==0x482c50)matching++;
            }
            if(wantSku==3000?matching<50:matching>5)
                throw new AssertionError("Incorrect plot capacity caption on "+wantSku+": "+matching);
            System.out.println("SHOP_TALLY sku="+wantSku+" glyphPixels="+matching);
        }
        if(wantProduct>0) {
            short[][] controls=((short[][][])MarketProbe.field(game,null,"a",short[][][].class))[2];
            short[] card=controls[28+14*local],stat=controls[34+14*local],price=controls[31+14*local];
            int secondary=(Integer)MarketProbe.method(front,"secondaryProduct",int.class,int.class).invoke(null,local);
            int expectedSecondary=wantSku==2052?3:0;
            if(secondary!=expectedSecondary)throw new AssertionError("Bad secondary product "+secondary+" on "+wantSku);
            int mainIconOffset=category<=5?13:category==11?7:82;
            for(int round=0;round<2;round++){
                // The old code painted in these preview/title positions.
                assertArt(wantSku,wantProduct,479-(card[3]+45),card[2]+18,false);
                if(secondary>0)assertArt(wantSku,secondary,479-(card[3]+75),card[2]+18,false);
                if(wantSku==2004 || wantSku==2052)assertPricePlate(price,true);
                hit(rect(41+14*local));
                if(integer(game,"cs")!=local || stat[10]!=1)
                    throw new AssertionError("i did not open for "+wantSku+" cursor="+integer(game,"cs")+" local="+local);
                assertArt(wantSku,wantProduct,479-(stat[3]+13),stat[2]+mainIconOffset,category!=9 && category!=10);
                if(category==11){
                    int production=wantSku==3022?3:4;
                    int value=(Integer)MarketProbe.method(front,"expandedValue",int.class).invoke(null);
                    String amount=(String)MarketProbe.method(front,"expandedText",String.class,long.class,int.class,String.class)
                        .invoke(null,(long)value,0," ");
                    int[] time=(int[])MarketProbe.field(game,null,"O",int[].class);
                    int[] xp=(int[])MarketProbe.field(game,null,"P",int[].class);
                    if(value!=production || !amount.equals("X"+production)
                            || time[index]!=(production==3?450:300) || xp[index]!=18)
                        throw new AssertionError("Wrong hive detail "+amount);
                }
                if(wantSku==3012 || wantSku==3001){
                    int value=(Integer)MarketProbe.method(front,"expandedValue",int.class).invoke(null);
                    int[] time=(int[])MarketProbe.field(game,null,"O",int[].class);
                    int[] xp=(int[])MarketProbe.field(game,null,"P",int[].class);
                    int expectedValue=wantSku==3012?7:12,expectedTime=wantSku==3012?600:150;
                    if(value!=expectedValue || time[index]!=expectedTime || xp[index]!=1)
                        throw new AssertionError("Crop detail values for "+wantSku+": "+value+" / "+time[index]+" / "+xp[index]);
                    if(round==0){
                        PlatformImage lcd=Mobile.getPlatform().getLcdFrontbuffer();
                        BufferedImage picture=new BufferedImage(480,800,BufferedImage.TYPE_INT_RGB);
                        synchronized(lcd){picture.setRGB(0,0,480,800,lcd.getDataBuffer(),0,480);}
                        ImageIO.write(picture,"png",Paths.get(wantSku==3012?"manzano-info.png":"tomates-info.png").toFile());
                    }
                }
                if(secondary>0)assertArt(wantSku,secondary,479-(stat[3]+103),stat[2]+13,true);
                if(wantSku==2004 || wantSku==2052)assertPricePlate(price,false);
                Method wallet=MarketProbe.method(game,"d",int.class);
                int before=(Integer)wallet.invoke(null);
                // An unlocked expanded item must not buy when the now-hidden
                // purchase plate is tapped.
                if(wantSku==2004 && round==1)tap(479-price[3]-20,price[2]+112);
                else hit(rect(41+14*local));
                if((Integer)wallet.invoke(null)!=before || (Integer)MarketProbe.method(game,"a",int.class).invoke(null)!=7)
                    throw new AssertionError("Closing i charged the wallet or opened placement");
                if(integer(game,"cs")==local && stat[10]==1)
                    throw new AssertionError("i did not close for "+wantSku);
                assertArt(wantSku,wantProduct,479-(stat[3]+13),stat[2]+mainIconOffset,false);
                if(secondary>0)assertArt(wantSku,secondary,479-(stat[3]+103),stat[2]+13,false);
            }
            System.out.println("SHOP_INFO_TOGGLED sku="+wantSku+" count=2");
        }
        System.out.println("SHOP_PRODUCTION sku="+wantSku+" product="+actual);
    }

    private static void assertPricePlate(short[] price,boolean visible) {
        PlatformImage lcd=Mobile.getPlatform().getLcdFrontbuffer();
        int row=price[2]+141,col=479-price[3]-18,pixel;
        synchronized(lcd){pixel=lcd.getDataBuffer()[row*480+col]&0xffffff;}
        if((pixel==0xb88734)!=visible)
            throw new AssertionError("Price plate visibility: got "+Integer.toHexString(pixel)+" expected visible="+visible);
    }

    private static void assertArt(int sku,int product,int xCenter,int yCenter,boolean present)throws Exception {
        BufferedImage source;
        try(InputStream stream=front.getResourceAsStream("/gf3-market-product-"+product+".png")){
            source=ImageIO.read(stream);
        }
        PlatformImage lcd=Mobile.getPlatform().getLcdFrontbuffer();
        int[] pixels;
        synchronized(lcd){pixels=lcd.getDataBuffer().clone();}
        int w=source.getWidth(),h=source.getHeight(),total=0,best=0;
        for(int y=0;y<h;y++)for(int x=0;x<w;x++)if((source.getRGB(x,y)>>>24)==255)total++;
        int cx=xCenter-w/2,cy=yCenter-h/2;
        if(cx<0 || cy<0 || cx+w>480 || cy+h>800)
            throw new AssertionError("Art position outside the screen for "+sku+": "+cx+","+cy);
        for(int py=cy-5;py<=cy+5;py++)for(int px=cx-5;px<=cx+5;px++){
            int match=0;
            if(px<0 || py<0 || px+w>480 || py+h>800)continue;
            for(int y=0;y<h;y++)for(int x=0;x<w;x++) {
                int color=source.getRGB(x,y);
                if((color>>>24)==255 && ((color^pixels[(py+y)*480+px+x])&0xffffff)==0)match++;
            }
            best=Math.max(best,match);
        }
        if(total<30 || (present?best*100<total*80:best*100>=total*25))
            throw new AssertionError("Wrong art visibility for "+want(sku,product)+" at "+cx+","+cy+" ("+best+"/"+total+", visible "+present+")");
        System.out.println("SHOP_ART "+want(sku,product)+" exactPixels="+best+"/"+total+" visible="+present);
    }

    private static String want(int sku,int product){return "sku="+sku+" product="+product;}

    private static void expandedAnimal()throws Exception {
        select(1);
        int[] coinPrices=(int[])MarketProbe.field(game,null,"Q",int[].class);
        int price=coinPrices[0];
        hit(rect(41));
        if(integer(game,"cs")!=0)throw new AssertionError("Delaware info did not open");
        short[][] controls=((short[][][])MarketProbe.field(game,null,"a",short[][][].class))[2];
        int quantity=(Integer)MarketProbe.method(front,"expandedValue",int.class).invoke(null);
        boolean display=(Boolean)MarketProbe.method(front,"expandedAnimal",boolean.class,int.class).invoke(null,0);
        if(quantity!=1 || !display || controls[34][10]!=1 || price!=200 || coinPrices[0]!=price)
            throw new AssertionError("Wrong Delaware detail or price: "+quantity+", "+price);
        assertArt(2004,1,479-(controls[34][3]+13),controls[34][2]+13,true);
        System.out.println("SHOP_EXPANDED sku=2004 eggs="+quantity+" price="+price);
    }

    private static void seedOwnedBeagle()throws Exception{
        ClassLoader l=game.getClassLoader();
        Class<?> actor=Class.forName("f",true,l);
        synchronized(Class.forName("GF3Presentation",false,l)){
            int[] ledger=(int[])MarketProbe.field(game,null,"cc",int[].class);
            ledger[297]=9297;ledger[298]=9299;
            MarketProbe.method(game,"X",void.class,int.class).invoke(null,10);
            MarketProbe.method(game,"g",void.class,int.class).invoke(null,60000);
            Object existing=MarketProbe.method(game,"a",actor,int.class,int.class).invoke(null,0,70);
            MarketProbe.method(actor,"k",void.class,int.class).invoke(existing,512);
        }
    }

    private static void ownedPurchase()throws Exception{
        select(6);
        Method owned=MarketProbe.method(front,"ownedDogCard",boolean.class,int.class);
        if(!(Boolean)owned.invoke(null,0) || (Boolean)owned.invoke(null,1))
            throw new AssertionError("Mature beagle must mark the puppy's card, not the spaniel");
        // Price strip has only the text and its plate, not the gold icon.
        PlatformImage lcd=Mobile.getPlatform().getLcdFrontbuffer();
        short[][] controls=((short[][][])MarketProbe.field(game,null,"a",short[][][].class))[2];
        int px=controls[31][2],py=controls[31][3],yellow=0,letters=0;
        synchronized(lcd){
            for(int x=px+4;x<px+149;x++)for(int y=py+5;y<py+42;y++){
                int c=lcd.getDataBuffer()[x*480+479-y]&0xffffff;
                if(c==0xf8fcf8)letters++;
                if(x<px+30 && (c>>16&255)>232 && (c>>8&255)>153 && (c&255)<64)yellow++;
            }
        }
        java.awt.image.BufferedImage snapshot=new java.awt.image.BufferedImage(480,800,java.awt.image.BufferedImage.TYPE_INT_RGB);
        synchronized(lcd){snapshot.setRGB(0,0,480,800,lcd.getDataBuffer(),0,480);}
        javax.imageio.ImageIO.write(snapshot,"png",new java.io.File("perro-propio.png"));
        if(yellow>9 || letters<40)
            throw new AssertionError("Owned plate must render text, not a price icon: "+letters+"/"+yellow);
        System.out.println("SHOP_OWNED_CARD_OK adult=2070 sku=2069 other=false");
        int wallet=(Integer)MarketProbe.method(game,"d",int.class).invoke(null);
        int bills=(Integer)MarketProbe.method(game,"e",int.class).invoke(null);
        hit(rect(28));Thread.sleep(1100);
        int menu=(Integer)MarketProbe.method(game,"a",int.class).invoke(null);
        String body=(String)MarketProbe.field(game,null,"p",String.class);
        if(menu!=19 || body==null || !body.toLowerCase(java.util.Locale.ROOT).contains("tienes este perro") ||
                wallet!=(Integer)MarketProbe.method(game,"d",int.class).invoke(null) ||
                bills!=(Integer)MarketProbe.method(game,"e",int.class).invoke(null))
            throw new AssertionError("Repeat purchase wrong state or changed wallet: "+menu+"/"+body);
        System.out.println("SHOP_OWNED_REPEAT_BLOCKED noCharge=true");
    }

    static void run(String command)throws Exception {
        if(game==null){
            ClassLoader l=Mobile.getPlatform().loader;
            game=Class.forName("a",true,l);sprite=Class.forName("e",true,l);front=Class.forName("GF3MarketFront",true,l);
            expected=Files.readAllLines(Paths.get("shelves.txt"));
        }
        if(command.equals("seed-owned"))seedOwnedBeagle();
        else if(command.equals("owned-card"))ownedPurchase();
        else if(command.endsWith("-plot")) {
            firstPlot(command);
        } else if(command.equals("seed-house") || command.equals("doghouse")) {
            doghouse(command);
        } else if(command.equals("offers")) {
            hit(rect(14));
            short[][] entries=((short[][][])MarketProbe.field(game,null,"a",short[][][].class))[2];
            int count=integer(front,"offerCount");
            if(integer(front,"tab")!=5 || count<2 || count>3 ||
                    (Character)MarketProbe.field(game,null,"c",char.class)!=count ||
                    entries[125][15]!=0 || entries[126][10]!=0)
                throw new AssertionError("Weekly offer tab="+integer(front,"tab")+" count="+count);
            for(int id:new int[]{6,7,8,9,0,12,13}){
                select(id);hit(rect(14));
                if(integer(front,"tab")!=5)throw new AssertionError("Return to offers");
            }
            System.out.println("SHOP_WEEKLY_OFFERS_OK");
        } else if(command.equals("buy")) {
            Class<?> toys=Class.forName("GF3DogToys",true,Mobile.getPlatform().loader);
            Method items=MarketProbe.method(toys,"quantity",int.class,int.class);
            Method wallet=MarketProbe.method(game,"d",int.class);
            toyCount=(Integer)items.invoke(null,0);cash=(Integer)wallet.invoke(null);
            hit(rect(28));
            int[] track=new int[5];
            long time=System.currentTimeMillis()+900;
            while(integer(front,"fallStep")<10 && System.currentTimeMillis()<time)Thread.sleep(20);
            synchronized(Class.forName("GF3Presentation",false,game.getClassLoader())){
                short[] preview=((short[][][])MarketProbe.field(game,null,"a",short[][][].class))[2][30];
                track[0]=integer(front,"fallStep");
                track[1]=integer(front,"fallX")-preview[2];track[2]=integer(front,"fallY")-preview[3];
                track[3]=integer(front,"fallSheet");track[4]=integer(front,"fallFrame");
                if(track[3]!=preview[5] || track[4]!=preview[6])
                    throw new AssertionError("Purchase should clone the ball preview sprite");
                PlatformImage lcd=Mobile.getPlatform().getLcdFrontbuffer();
                java.awt.image.BufferedImage shot=new java.awt.image.BufferedImage(480,800,java.awt.image.BufferedImage.TYPE_INT_RGB);
                synchronized(lcd){shot.setRGB(0,0,480,800,lcd.getDataBuffer(),0,480);}
                javax.imageio.ImageIO.write(shot,"png",new java.io.File("pelota-cayendo.png"));
            }
            int dx=0,dy=0;
            for(int n=1;n<=track[0];n++){dx+=n*8/10;dy+=n*n/10;}
            if(track[0]<10 || dx!=track[1] || dy!=track[2])
                throw new AssertionError("Wrong Android trajectory: "+Arrays.toString(track));
            time=System.currentTimeMillis()+1600;
            while(integer(front,"fallFrame")>=0 && System.currentTimeMillis()<time)Thread.sleep(25);
            if(integer(front,"fallFrame")>=0)throw new AssertionError("Purchase animation did not leave the screen");
            if((Integer)items.invoke(null,0)!=toyCount+1 || (Integer)wallet.invoke(null)!=cash-125)
                throw new AssertionError("Purchasing a ball from the dedicated shelf failed");
            System.out.println("SHOP_BUY_OK item=7064 amount=1 coins=125");
            System.out.println("SHOP_TOY_FALL_OK frame="+track[0]+" dx="+dx+" dy="+dy+" cleared=true");
        } else if(command.equals("expanded-animal"))expandedAnimal();
        else if(command.equals("wallet-button")){
            int[] plus=rect(4);
            int x=plus[0]+plus[2]/2,y=plus[1]+plus[3]/2;
            if(x<675 || x>710 || y<45 || y>78)
                throw new AssertionError("Resource button outside the APK wallet position "+Arrays.toString(plus));
            PlatformImage lcd=Mobile.getPlatform().getLcdFrontbuffer();
            int green=0;
            synchronized(lcd){
                for(int cy=y-10;cy<=y+10;cy++)for(int cx=x-10;cx<=x+10;cx++){
                    int c=lcd.getDataBuffer()[cx*480+479-cy];
                    if((c>>8&255)>(c>>16&255)+20 && (c>>8&255)>(c&255)+20)green++;
                }
            }
            if(green<100)throw new AssertionError("Resource button is covered by the bills plate: "+green);
            int beforeGold=(Integer)MarketProbe.method(game,"d",int.class).invoke(null);
            int beforeBills=(Integer)MarketProbe.method(game,"e",int.class).invoke(null);
            hit(plus);Thread.sleep(650);
            int menu=(Integer)MarketProbe.method(game,"a",int.class).invoke(null);
            if((menu!=34 && menu!=51) || beforeGold!=(Integer)MarketProbe.method(game,"d",int.class).invoke(null)
                    || beforeBills!=(Integer)MarketProbe.method(game,"e",int.class).invoke(null))
                throw new AssertionError("Resource button did not open the shop without currency changes: "+menu);
            System.out.println("SHOP_WALLET_BUTTON menu="+menu+" greenPixels="+green);
        }
        else if(command.startsWith("product-"))product(command);
        else select(Integer.parseInt(command));
    }
}
