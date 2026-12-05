import java.lang.reflect.Method;
import org.recompile.mobile.MobilePlatform;

/** Exercise the new native panel, its real hitbox and an atomic wallet update. */
final class WheelProbe {
    private static void waitScreen(Method screen,int id)throws Exception {
        long end=System.currentTimeMillis()+12000;
        while(System.currentTimeMillis()<end){
            if((Integer)screen.invoke(null)==id){Thread.sleep(900);return;}
            Thread.sleep(80);
        }
        throw new AssertionError("Wheel screen "+screen.invoke(null)+" expected "+id);
    }
    static void check(ClassLoader loader)throws Exception{
        Class<?> wheel=Class.forName("GF3Wheel",true,loader),game=Class.forName("a",true,loader);
        Method screen=MarketProbe.method(game,"a",int.class),wallet=MarketProbe.method(game,"e",int.class);
        Method money=MarketProbe.method(game,"d",int.class);
        Method sector=MarketProbe.method(wheel,"sector",int.class,int.class);
        int[] counts=new int[5];
        for(int i=0;i<360;i++)counts[(Integer)sector.invoke(null,i)]++;
        if(!java.util.Arrays.equals(counts,new int[]{90,70,70,60,70}))throw new AssertionError("Android sector geometry");
        MarketProbe.method(game,"h",void.class,int.class).invoke(null,50);
        int bills=(Integer)wallet.invoke(null),coins=(Integer)money.invoke(null);
        if(!(Boolean)MarketProbe.method(wheel,"openBuilding",boolean.class,int.class).invoke(null,29))
            throw new AssertionError("Native building 1019 is not connected");
        waitScreen(screen,50);
        for(String resource:new String[]{"/gf3-wheel-bg.png","/gf3-wheel-rim.png","/gf3-wheel-coin.png","/gf3-wheel-bill.png","/gf3-wheel-animal.png","/gf3-wheel-fertilizer.png","/gf3-bills.png","/gf3-cash-shop.png","/gf3-coin-shop.png"}){
            java.io.InputStream in=wheel.getResourceAsStream(resource);
            if(in==null || in.read()!=137 || in.read()!=80)throw new AssertionError("Missing original PNG "+resource);
            in.close();
        }
        int[][] hits=(int[][])MarketProbe.field(game,null,"i",int[][].class);
        boolean pressed=false;
        for(int[] r:hits)if(r[5]==1966086 && r[2]>0 && r[3]>0){
            int x=479-r[1]-r[3]/2,y=r[0]+r[2]/2;
            MobilePlatform.pointerPressed(x,y);Thread.sleep(100);MobilePlatform.pointerReleased(x,y);
            pressed=true;break;
        }
        if(!pressed)throw new AssertionError("Wheel spin touch target missing");
        Thread.sleep(4100);
        int prize=(Integer)MarketProbe.field(wheel,null,"result",int.class);
        if(prize<0 || prize>=5 || (Boolean)MarketProbe.field(wheel,null,"spinning",boolean.class))
            throw new AssertionError("Wheel animation did not complete");
        int rotation=(Integer)MarketProbe.field(wheel,null,"rotation",int.class);
        if((Integer)sector.invoke(null,90-rotation)!=prize)throw new AssertionError("Pointer and prize disagree");
        int[] cash=(int[])MarketProbe.field(wheel,null,"BILLS",int[].class),gold=(int[])MarketProbe.field(wheel,null,"COINS",int[].class);
        for(int value:cash)if(value>0 && value<3)throw new AssertionError("Minimum wheel cash prize");
        if((Integer)wallet.invoke(null)!=bills-12+cash[prize] || (Integer)money.invoke(null)!=coins+gold[prize])
            throw new AssertionError("Wheel payout incorrect");
        Method remaining=MarketProbe.method(wheel,"remaining",int.class);
        if((Integer)remaining.invoke(null)!=2)throw new AssertionError("First spin must leave two");
        byte[] daily=new byte[51200];
        MarketProbe.method(wheel,"saveDaily",void.class,byte[].class).invoke(null,(Object)daily);
        MarketProbe.method(wheel,"loadDaily",void.class,byte[].class).invoke(null,(Object)daily);
        if((Integer)remaining.invoke(null)!=2)throw new AssertionError("Daily counter not persisted");
        // Lock the wheel at the daily limit; verify no debit after a fourth attempt.
        daily[51196]=3;
        MarketProbe.method(wheel,"loadDaily",void.class,byte[].class).invoke(null,(Object)daily);
        int balance=(Integer)wallet.invoke(null);
        MarketProbe.method(wheel,"spin",void.class).invoke(null);
        if((Integer)remaining.invoke(null)!=0 || (Integer)wallet.invoke(null)!=balance)
            throw new AssertionError("Daily limit not enforced");
        for(int[] r:(int[][])MarketProbe.field(game,null,"i",int[][].class))
            if(r[5]==1966084 && r[2]>0 && r[3]>0){
                int x=479-r[1]-r[3]/2,y=r[0]+r[2]/2;
                MobilePlatform.pointerPressed(x,y);Thread.sleep(100);MobilePlatform.pointerReleased(x,y);break;
            }
        waitScreen(screen,17);
        Method action=MarketProbe.method(wheel,"resourceAction",int.class,int.class,int.class,int.class);
        for(int i=0;i<6;i++){
            if((Integer)action.invoke(null,51,280+169*(i%3),235+160*(i/3))!=5+3*i)
                throw new AssertionError("Cash button "+i);
        }
        MarketProbe.method(wheel,"hit",void.class,int.class).invoke(null,65547);
        waitScreen(screen,34);
        MarketProbe.method(game,"h",void.class,int.class).invoke(null,200);
        int goldBefore=(Integer)money.invoke(null),cashBefore=(Integer)wallet.invoke(null);
        MobilePlatform.pointerPressed(479-235,280);Thread.sleep(80);MobilePlatform.pointerReleased(479-235,280);
        Thread.sleep(500);
        if((Integer)money.invoke(null)!=goldBefore+2000 || (Integer)wallet.invoke(null)!=cashBefore-200)
            throw new AssertionError("Native gold purchase failed");
        // Native gold shop is still the real screen. Click its added side tab.
        MobilePlatform.pointerPressed(479-350,110);Thread.sleep(80);MobilePlatform.pointerReleased(479-350,110);
        waitScreen(screen,51);
        MarketProbe.method(game,"g",void.class,int.class).invoke(null,30000);
        int beforeGold=(Integer)money.invoke(null),beforeCash=(Integer)wallet.invoke(null);
        MobilePlatform.pointerPressed(479-235,280);Thread.sleep(80);MobilePlatform.pointerReleased(479-235,280);
        Thread.sleep(500);
        if((Integer)money.invoke(null)!=beforeGold-25000 || (Integer)wallet.invoke(null)!=beforeCash+10)
            throw new AssertionError("Cash touch purchase did not debit and credit");
        MobilePlatform.pointerPressed(479-50,750);Thread.sleep(80);MobilePlatform.pointerReleased(479-50,750);
        waitScreen(screen,34);
        MarketProbe.method(game,"t",void.class).invoke(null);
        waitScreen(screen,17);
        System.out.println("WHEEL_OK paid=12 prize="+prize);
    }
}
