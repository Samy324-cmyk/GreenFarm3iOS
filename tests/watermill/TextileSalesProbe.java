import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

/** Exercise the native generator, a cold-loaded customer and direct sales. */
final class TextileSalesProbe {
    private static final Path order = Path.of("order.txt");
    private static Class<?> game;
    private static void check(boolean ok,String why){WatermillGameplay.check(ok,why);}
    private static int[] slot(String field) throws Exception {
        return ((int[][])MarketProbe.field(game,null,field,int[][].class))[0];
    }
    private static int number(String name) throws Exception {
        return (Integer)MarketProbe.method(game,name,int.class).invoke(null);
    }
    private static int decode(int value) throws Exception {
        return (Integer)MarketProbe.method(game,"p",int.class,int.class).invoke(null,value);
    }
    private static String snapshot() throws Exception {
        return Arrays.toString(slot("g"))+" "+Arrays.toString(slot("h"));
    }
    static void orders(boolean unlocked) throws Exception {
        game=WatermillGameplay.game;
        Class<?> table=Class.forName("h",true,game.getClassLoader());
        Method generate=MarketProbe.method(game,"a",void.class,int.class,table);
        int seen=0;
        synchronized(WatermillGameplay.lock){
            Object stock=((Object[])MarketProbe.field(table,null,"a",java.lang.reflect.Array.newInstance(table,0).getClass()))[1];
            int[][] catalog=(int[][])MarketProbe.field(table,stock,"a",int[][].class);
            check(catalog[141][5]==224 && catalog[142][5]==552 && catalog[143][5]==266,"Wrong stand rates");
            // Generate from the normal level-28 pool. Keep an affordable textile order
            // for the stand test instead of writing product or reward IDs by hand.
            for(int attempt=0;attempt<2048;attempt++){
                generate.invoke(null,0,null);
                int mask=0,total=0,quote=0;
                int[] lines=slot("g");
                for(int i=0;i<6;i+=2){
                    if(lines[i]>=141 && lines[i]<=143)mask|=1<<(lines[i]-141);
                    total+=lines[i+1];
                    if(lines[i]>=0)quote+=lines[i+1]*catalog[lines[i]][5];
                }
                seen|=mask;
                if(!unlocked)check(mask==0,"Textile order before first flour");
                else if(seen==7 && mask!=0 && total<=12){
                    check(decode(slot("h")[0])==quote,"Incorrect order quote");
                    Files.writeString(order,snapshot());
                    System.out.println("TEXTILE_ORDER_OK "+snapshot());
                    return;
                }
            }
        }
        check(!unlocked,"Missing textile orders, seen mask="+seen);
    }
    private static void control(int id) throws Exception {
        WatermillGameplay.pressControl((3<<16)|id);
    }
    private static void open() throws Exception {
        Object stand=WatermillGameplay.find(9);
        WatermillGameplay.focus(stand);
        int u=WatermillGameplay.i(WatermillGameplay.actor,stand,"u");
        int v=WatermillGameplay.i(WatermillGameplay.actor,stand,"v");
        for(int dy:new int[]{28,46,12}){
            WatermillGameplay.tap(479-v+dy,u);
            if(WatermillGameplay.screen()==8)break;
        }
        WatermillGameplay.waitScreen(8);
        Thread.sleep(500);
    }
    private static void payout(int action,int quote) throws Exception {
        int before=number("d");
        control(action);WatermillGameplay.waitScreen(17);
        long end=System.currentTimeMillis()+16000;
        while(number("d")==before && System.currentTimeMillis()<end)Thread.sleep(100);
        check(number("d")==before+quote,"Expected "+quote+" coins, got "+(number("d")-before));
    }
    private static void sellOne(int id,int price) throws Exception {
        open();control(4);
        int[] cards=(int[])MarketProbe.field(game,null,"Y",int[].class);
        int pos=-1;
        for(int i=0;i<Math.min(cards.length,15);i++)if(cards[i]==id)pos=i;
        check(pos>=0,"Product "+id+" absent from selling tab");
        control(10+11*pos);control(195);
        check(number("D")==price,"Incorrect direct sale quote: "+id);
        if(id==142)WatermillRecipesProbe.shot("venta");
        payout(201,price);
        check(WatermillGameplay.stock(id)==0,"Product was not sold: "+id);
        System.out.println("TEXTILE_SALE_OK product="+id+" coins="+price);
    }
    static void sell() throws Exception {
        game=WatermillGameplay.game;
        check(Files.readString(order).equals(snapshot()),"Saved order changed on reload");
        sellOne(142,480);
        sellOne(141,194);
        sellOne(143,230);
        int[] lines=slot("g").clone(),terms=slot("h").clone(),stock=new int[3];
        synchronized(WatermillGameplay.lock){
            for(int i=0;i<6;i+=2)if(lines[i]>=0){
                int missing=lines[i+1]-WatermillGameplay.stock(lines[i]);
                if(missing>0)check(WatermillGameplay.change(lines[i],missing),"Seed customer items");
                stock[i/2]=WatermillGameplay.stock(lines[i]);
            }
        }
        open();control(10);
        WatermillRecipesProbe.shot("pedido");
        int xp=number("x");
        payout(199,decode(terms[0]));
        check(number("x")==xp+decode(terms[1]),"Wrong order XP");
        for(int i=0;i<6;i+=2)if(lines[i]>=0)
            check(WatermillGameplay.stock(lines[i])==stock[i/2]-lines[i+1],"Wrong order quantity");
        System.out.println("TEXTILE_DELIVERY_OK "+Arrays.toString(lines)+" coins="+decode(terms[0]));
    }
}
