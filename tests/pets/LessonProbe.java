import java.lang.reflect.Array;
import java.lang.reflect.Method;
import org.recompile.mobile.Mobile;
import org.recompile.mobile.MobilePlatform;

/** Touch through the original doghouse and toy lesson after the first fox. */
final class LessonProbe {
    private static Class<?> game,actor,lesson,house,dogs,toys;
    private static Object dog;
    private static int wallet,balls;

    private static Class<?> type(String name)throws Exception {
        return Class.forName(name,true,Mobile.getPlatform().loader);
    }
    private static Object field(Class<?> cls,Object value,String name,Class<?> type)throws Exception {
        return MarketProbe.field(cls,value,name,type);
    }
    private static Method method(Class<?> cls,String name,Class<?> result,Class<?>... args) {
        return MarketProbe.method(cls,name,result,args);
    }
    private static int integer(Class<?> cls,String name)throws Exception {
        return (Integer)field(cls,null,name,int.class);
    }
    private static int number(String name)throws Exception {
        return (Integer)method(game,name,int.class).invoke(null);
    }
    private static void waitFor(int phase,int menu)throws Exception {
        long end=System.currentTimeMillis()+26000;
        while(System.currentTimeMillis()<end){
            if(integer(lesson,"phase")==phase && number("a")==menu){Thread.sleep(500);return;}
            Thread.sleep(90);
        }
        throw new AssertionError("Lesson "+integer(lesson,"phase")+"/"+number("a")+
            " expected "+phase+"/"+menu);
    }
    private static int[] rewardTotals() throws Exception {
        synchronized(type("GF3Presentation")){
            int cash=number("d"), xp=number("x");
            Object[] layers=(Object[])field(actor,null,"a",Array.newInstance(actor,0).getClass());
            for(Object pickup=layers[2];pickup!=null;pickup=field(actor,pickup,"a",actor)){
                if((Integer)field(actor,pickup,"q",int.class)!=47)continue;
                int icon=(Integer)field(actor,pickup,"X",int.class);
                int value=Math.max(0,(Integer)field(actor,pickup,"aa",int.class));
                if(icon==36)cash+=value;
                else if(icon==37)xp+=value;
            }
            return new int[]{cash,xp};
        }
    }

    private static void tap(int x,int y)throws Exception {
        MobilePlatform.pointerPressed(x,y);Thread.sleep(105);
        MobilePlatform.pointerReleased(x,y);Thread.sleep(390);
    }
    private static void drag(int x0,int y0,int x1,int y1)throws Exception {
        MobilePlatform.pointerPressed(x0,y0);
        for(int i=1;i<=12;i++){
            Thread.sleep(40);
            MobilePlatform.pointerDragged(x0+(x1-x0)*i/12,y0+(y1-y0)*i/12);
        }
        MobilePlatform.pointerReleased(x1,y1);
        Thread.sleep(390);
    }
    private static void control(int... ids)throws Exception {
        for(int id:ids)for(int[] h:(int[][])field(game,null,"i",int[][].class)){
            if(h[5]==id && h[2]>0 && h[3]>0){
                tap(479-h[1]-h[3]/2,h[0]+h[2]/2);return;
            }
        }
        throw new AssertionError("Missing touch target "+java.util.Arrays.toString(ids)+" screen "+number("a"));
    }
    private static void dialog(int phase)throws Exception {
        waitFor(phase,19);Thread.sleep(600);control(262148);
    }
    private static void dogTap()throws Exception {
        Class<?> animation=type("k"),sheet=type("e");
        Object pose=field(actor,dog,"a",animation);
        Object[] art=(Object[])field(game,null,"b",Array.newInstance(sheet,0).getClass());
        int[] r=new int[4];
        method(sheet,"a",void.class,int[].class,int.class,int.class,int.class,int.class,int.class)
            .invoke(art[(Integer)field(actor,dog,"E",int.class)],r,
                method(animation,"a",int.class).invoke(pose),method(animation,"b",int.class).invoke(pose),
                0,0,(Integer)field(animation,pose,"a",int.class));
        int zoom=integer(game,"B"),u=(Integer)field(actor,dog,"u",int.class),v=(Integer)field(actor,dog,"v",int.class);
        tap(479-v-(r[1]+r[3])*zoom/200,u+(r[0]+r[2])*zoom/200);
    }
    static void run(String command)throws Exception {
        if(game==null){
            game=type("a");actor=type("f");lesson=type("GF3DogTutorial");house=type("GF3Doghouse");
            dogs=type("GF3Dogs");toys=type("GF3DogToys");
        }
        if(command.equals("seed") || command.equals("seed-owned")){
            // Keep the synthetic level jump and insertion atomic against the native scheduler.
            synchronized(type("GF3Presentation")){
                method(game,"X",void.class,int.class).invoke(null,10);
                ((int[])field(game,null,"cc",int[].class))[297]=9297;
                dog=method(game,"a",actor,int.class,int.class).invoke(null,0,70);
                method(actor,"k",void.class,int.class).invoke(dog,512);
                method(dogs,"setStats",void.class,actor,int.class,int.class,int.class).invoke(null,dog,15,0,1);
                // The lesson starts with the just-adopted, grown beagle. Give the
                // owned silo one feed so its normal hunger prompt can be satisfied.
                method(game,"q",void.class,int.class,int.class).invoke(null,6,1);
                if(command.equals("seed-owned")){
                    Object kennel=method(game,"a",actor,int.class,int.class).invoke(null,3,24);
                    method(actor,"k",void.class,int.class).invoke(kennel,512);
                }
                method(game,"f",void.class,int.class,int.class,boolean.class).invoke(null,298,0,true);
                wallet=number("d");
                balls=(Integer)method(toys,"quantity",int.class,int.class).invoke(null,0);
            }
        }else if(command.equals("house") || command.equals("owned")){
            waitFor(0,17);
            Thread.sleep(1200);
            short[][][] hud=(short[][][])field(game,null,"a",short[][][].class);
            int[] status=(int[])field(game,null,"cb",int[].class);
            if(hud[1][38][10]!=1)control(65580);
            Thread.sleep(600);
            if(status[0]!=1 || integer(lesson,"phase")!=0)throw new AssertionError("House started before diary tap");
            control(65575);
            Thread.sleep(750);
            if(number("a")==19)control(262148,262155);
            waitFor(0,26);
            Thread.sleep(900);
            if(status[0]!=2)throw new AssertionError("House not accepted on tap "+java.util.Arrays.toString(status));
            control(327737);
            System.out.println("LESSON_JOURNAL_OK id=9299");
            if(command.equals("owned")){
                waitFor(1031,17);
                boolean[] done=(boolean[])field(game,null,"j",boolean[].class);
                if(!done[0] || status[0]!=2 || number("d")!=wallet)
                    throw new AssertionError("Expect only the preexisting kennel goal, with no purchase");
                System.out.println("LESSON_OWNED_OK");
                return;
            }
            // The farm opens the guided market after closing the card.
            dialog(1027);dialog(1028);dialog(1029);waitFor(1029,7);
            int row=((int[])field(game,null,"M",int[].class))[0],price=((int[])field(game,null,"Q",int[].class))[0];
            if(row!=24 || price!=0)throw new AssertionError("Expected free house");
            tap(81,128);waitFor(1029,17);control(65598);dialog(1031);
            waitFor(1031,17);
            Object building=method(house,"placed",actor,actor).invoke(null,new Object[]{null});
            if(building==null || number("d")!=wallet)throw new AssertionError("Free house missing");
            method(house,"openBuilding",boolean.class,int.class).invoke(null,24);
            dialog(1033);waitFor(1033,48);control(1835079);waitFor(1034,48);
            if(number("d")!=wallet+50)throw new AssertionError("Doghouse reward "+(number("d")-wallet));
            System.out.println("LESSON_HOUSE_OK house=1014 bonus=50");
        }else if(command.equals("ball")){
            control(1835064);dialog(1036);waitFor(1036,7);
            int[] row=(int[])field(game,null,"M",int[].class),price=(int[])field(game,null,"Q",int[].class);
            if(row[0]!=64 || price[0]!=0)throw new AssertionError("Expected free ball");
            tap(81,128);waitFor(1037,7);
            int qty=(Integer)method(toys,"quantity",int.class,int.class).invoke(null,0);
            if(qty!=balls+1 || price[0]!=125)throw new AssertionError("Bonus ball/regular price "+qty+"/"+price[0]);
            control(131185);waitFor(1038,17);
            System.out.println("LESSON_BALL_OK gift=1 regularPrice=125");
        }else if(command.equals("play")){
            waitFor(1038,17);
            dog=method(house,"resident",actor,actor).invoke(null,new Object[]{null});
            Thread.sleep(1100);
            dogTap();
            // If the first press serves the dog a meal, let it walk to the
            // farmer and finish its native eating animation before playing.
            if(field(toys,null,"selected",actor)==null)Thread.sleep(9500);
            long end=System.currentTimeMillis()+22000;
            while(field(toys,null,"selected",actor)==null && System.currentTimeMillis()<end){
                if(number("a")!=17)throw new AssertionError("Dog tap opened "+number("a"));
                System.out.println("LESSON dog state="+field(actor,dog,"D",int.class)+" flags="+field(actor,dog,"C",int.class));
                dogTap();Thread.sleep(950);
            }
            if(field(toys,null,"selected",actor)==null)throw new AssertionError("Dog's toy wheel did not open");
            Method visible=method(toys,"visibleToy",int.class,int.class);
            Method slotX=method(toys,"slotX",int.class,int.class);
            Method slotY=method(toys,"slotY",int.class,int.class);
            int bx=(Integer)slotX.invoke(null,0),by=(Integer)slotY.invoke(null,0);
            if(bx!=400 || by!=394 || (Integer)visible.invoke(null,4)!=-1)
                throw new AssertionError("Expected four original toy icons, starting on the free ball: "+bx+","+by);
            Method heart=method(toys,"heartFrame",int.class,int.class);
            if((Integer)method(toys,"heartCount",int.class).invoke(null)!=3 || (Integer)heart.invoke(null,0)!=58)
                throw new AssertionError("Expected three empty hearts for the beagle fixture");
            synchronized(type("GF3Presentation")){
                Method stats=method(dogs,"setStats",void.class,actor,int.class,int.class,int.class);
                int xp=(Integer)method(dogs,"xp",int.class,actor).invoke(null,dog);
                int lv=(Integer)method(dogs,"level",int.class,actor).invoke(null,dog);
                stats.invoke(null,dog,xp,4,lv);
                if((Integer)heart.invoke(null,0)!=61 || (Integer)heart.invoke(null,1)!=59 ||
                        (Integer)heart.invoke(null,2)!=58)
                    throw new AssertionError("Expected full, partial and empty stamina hearts");
                stats.invoke(null,dog,xp,0,lv);
            }
            MobilePlatform.pointerPressed(479-by,bx);
            Thread.sleep(100);
            MobilePlatform.pointerDragged(479-by,bx-45);
            Thread.sleep(180);
            int mx=(Integer)slotX.invoke(null,0),my=(Integer)slotY.invoke(null,0);
            if(mx!=355 || my!=398)
                throw new AssertionError("Ball should follow the native arc while pressed: "+mx+","+my);
            MobilePlatform.pointerDragged(479-by,bx-100);
            Thread.sleep(100);
            MobilePlatform.pointerReleased(479-by,bx-100);
            Thread.sleep(390);
            if((Integer)slotX.invoke(null,1)!=400 || (Integer)slotY.invoke(null,1)!=394)
                throw new AssertionError("Pet ribbon did not snap to the rubber duck");
            drag(42,400,42,620);
            if((Integer)slotX.invoke(null,3)!=400)
                throw new AssertionError("Ribbon did not wrap from duck past ball to last toy");
            tap(300,400);
            if(field(toys,null,"selected",actor)!=null)throw new AssertionError("Outside touch did not dismiss pet ribbon");
            for(int i=0;i<3 && field(toys,null,"selected",actor)==null;i++)dogTap();
            if(field(toys,null,"selected",actor)==null)throw new AssertionError("Pet ribbon did not reopen");
            if((Integer)slotX.invoke(null,3)!=400)
                throw new AssertionError("Reopened wheel lost the selection");
            drag(42,400,42,270);
            if((Integer)slotX.invoke(null,0)!=400)
                throw new AssertionError("Ribbon did not wrap from last toy back to ball");
            System.out.println("LESSON_WHEEL_ARC_OK start=400,394 held=355,398 duckCentered=true wrap=true reopen=true");
            int prev=(Integer)method(dogs,"xp",int.class,actor).invoke(null,dog);
            int oldQty=(Integer)method(toys,"quantity",int.class,int.class).invoke(null,0);
            int ballSlot=0;
            while(ballSlot<4 && (Integer)visible.invoke(null,ballSlot)!=0)ballSlot++;
            if(ballSlot==4)throw new AssertionError("Ball not visible in the ribbon");
            int sx=(Integer)method(toys,"slotX",int.class,int.class).invoke(null,ballSlot);
            int sy=(Integer)method(toys,"slotY",int.class,int.class).invoke(null,ballSlot);
            int dx=(Integer)field(actor,dog,"u",int.class),dy=(Integer)field(actor,dog,"v",int.class)-20;
            System.out.println("LESSON_DRAG slot="+ballSlot+" from="+sx+","+sy+" to="+dx+","+dy);
            drag(479-sy,sx,479-dy,dx);
            int animation=(Integer)method(type("k"),"a",int.class).invoke(field(actor,dog,"a",type("k")));
            if(animation!=17)throw new AssertionError("Ball animation did not begin: "+animation+" selected="+(field(toys,null,"selected",actor)!=null)+" stock="+method(toys,"quantity",int.class,int.class).invoke(null,0));
            if((Integer)method(toys,"quantity",int.class,int.class).invoke(null,0)!=oldQty-1)
                throw new AssertionError("Toy consumption");
            waitFor(0,26);
            int xp=(Integer)method(dogs,"xp",int.class,actor).invoke(null,dog);
            long day=(Long)field(type("GF3ThiefClock"),null,"day",long.class);
            if(xp!=prev+3 || day<=0)throw new AssertionError("Play reward "+prev+" -> "+xp+" day="+day);
            int[] active=(int[])field(game,null,"bD",int[].class);
            int[] ledger=(int[])field(game,null,"cc",int[].class);
            int slot=integer(game,"fE");
            int count=0;
            for(int id:active)if(id==9299)count++;
            if(count!=1)throw new AssertionError("Expected one active dog lesson, got "+count);
            if(active[slot]!=9299)throw new AssertionError("Reward popup for "+active[slot]+", expected 9299");
            Thread.sleep(650);
            int[] before=rewardTotals();
            for(int i=0;i<3 && number("a")==26 && active[slot]==9299;i++){
                control(327733);Thread.sleep(850);
            }
            end=System.currentTimeMillis()+12000;
            while(ledger[298]!=9299 && System.currentTimeMillis()<end)Thread.sleep(90);
            // The fixture can surface another completed quest in the same
            // modal, which pauses the newly spawned 9299 reward actors.
            // Do not claim that unrelated quest or require actors to land.
            int[] after=rewardTotals();
            if(ledger[298]!=9299 || active[slot]==9299 || after[0]!=before[0]+200 || after[1]!=before[1]+10)
                throw new AssertionError("Wrong 9299 journal payout delta "+(after[0]-before[0])+"/"+
                        (after[1]-before[1])+" menu="+number("a")+" slot="+active[slot]);
            System.out.println("LESSON_REWARD_OK id=9299 dogXP=3 coins=200 xp=10");
        }
    }
}
