import java.lang.reflect.Array;
import java.lang.reflect.Method;
import org.recompile.mobile.Mobile;
import org.recompile.mobile.MobilePlatform;

/** Physical input through the 4.4.4 honey lesson from a controlled level-15 farm. */
final class HoneyProbe {
    private static Class<?> game,actor,lesson,sprite;
    private static Object colony;
    private static Object field(Class<?> c,Object obj,String key,Class<?> type)throws Exception {
        return MarketProbe.field(c,obj,key,type);
    }
    private static Method method(Class<?> c,String name,Class<?> out,Class<?>...args) {
        return MarketProbe.method(c,name,out,args);
    }
    private static int stage()throws Exception {return (Integer)field(lesson,null,"stage",int.class);}
    private static int screen()throws Exception {return (Integer)method(game,"a",int.class).invoke(null);}
    private static int stock(int n)throws Exception {return (Integer)method(game,"g",int.class,int.class,int.class).invoke(null,0,n);}
    private static int n(Object obj,String key)throws Exception {return (Integer)field(actor,obj,key,int.class);}
    private static void waitFor(int expected,int menu)throws Exception {
        // The pursuit and the complete fight play before the second beekeeper line.
        long end=System.currentTimeMillis()+(expected==1065?22000:10000);
        while((stage()!=expected || screen()!=menu) && System.currentTimeMillis()<end) Thread.sleep(80);
        if(stage()!=expected || screen()!=menu) throw new AssertionError("Honey "+stage()+"/"+screen()+" expected "+expected+"/"+menu);
        System.out.println("HONEY phase="+expected+" menu="+menu);
    }
    private static void tap(int x,int y)throws Exception {
        System.out.println("HONEY tap="+x+","+y);
        MobilePlatform.pointerPressed(x,y);Thread.sleep(105);MobilePlatform.pointerReleased(x,y);Thread.sleep(370);
    }
    private static void control(int... ids)throws Exception{
        int[][] hits=(int[][])field(game,null,"i",int[][].class);
        for(int id:ids)for(int[] hit:hits)
            if(hit[5]==id && hit[2]>0 && hit[3]>0){
                tap(479-hit[1]-hit[3]/2,hit[0]+hit[2]/2);
                return;
            }
        throw new AssertionError("No requested control on screen "+screen());
    }
    private static void dialog(int state)throws Exception {
        waitFor(state,19);Thread.sleep(700);control(262148,262155);
        if(screen()==19 && stage()==state) control(262148,262155);
    }
    private static void actorTap(Object target)throws Exception {
        tap(480-n(target,"v")+32,n(target,"u"));
    }
    private static void ui(int gui,int i)throws Exception {
        short[] c=((short[][][])field(game,null,"a",short[][][].class))[gui][i];
        Object[] sheets=(Object[])field(game,null,"a",Array.newInstance(sprite,0).getClass());
        int[] hit=new int[4];
        method(sprite,"a",void.class,int.class,int.class,int[].class,int.class).invoke(sheets[c[5]],(int)c[6],0,hit,0);
        int x=c[2]+hit[0]+hit[2]/2, y=c[3]+hit[1]+hit[3]/2;
        tap(479-y,x);
    }
    private static void timers()throws Exception {
        if(screen()==19)method(game,"t",void.class).invoke(null);
        Method open=method(game,"a",void.class,boolean.class,actor);
        Method format=method(game,"e",String.class,int.class);
        String[][] captions=(String[][])field(game,null,"a",String[][].class);
        Method create=method(game,"a",actor,int.class,int.class);
        java.lang.reflect.Constructor<?> constructor=actor.getDeclaredConstructor();
        constructor.setAccessible(true);
        Object crop=constructor.newInstance();
        MarketProbe.variable(actor,"q",int.class).setInt(crop,51);
        MarketProbe.variable(game,"b",String.class).set(null,"legacy crop readout");
        open.invoke(null,true,crop);
        if(!"legacy crop readout".equals(captions[1][7]))throw new AssertionError("Crop flow changed");
        for(int[] row:new int[][]{{22,450,90},{23,300,60},{12,600,150}}){
            Object producer=create.invoke(null,2,row[0]);
            int duration=n(producer,"L");
            if(n(producer,"J")!=3000+row[0] || n(producer,"q")!=52 || duration!=row[1])
                throw new AssertionError("Unexpected Android producer data row "+row[0]+": "+duration);
            method(actor,"h",void.class,int.class).invoke(producer,2);
            MarketProbe.variable(actor,"c",long.class).setLong(producer,System.currentTimeMillis()-row[2]*1000L);
            open.invoke(null,true,producer);
            String remaining=(String)format.invoke(null,row[1]-row[2]);
            if(!remaining.equals(captions[1][7]) ||
                    !captions[1][6].equals(method(Class.forName("g",true,game.getClassLoader()),"c",String.class,int.class).invoke(null,463)))
                throw new AssertionError("Wrong shared panel text for row "+row[0]+": "+captions[1][6]+" "+captions[1][7]+
                    " expected "+remaining);
            int percent=(Integer)field(game,null,"E",int.class);
            if(percent!=row[2]*100/row[1])throw new AssertionError("Wrong progress row "+row[0]+": "+percent);
            method(Class.forName("GF3Hive",true,game.getClassLoader()),"stopTimer",void.class,actor).invoke(null,producer);
            if(field(game,null,"d",actor)!=null)throw new AssertionError("Paused producer timer remained open");
        }
        System.out.println("HONEY_TIMERS_OK cropUnchanged=true hive=450 deluxe=300 apple=600 ownElapsed=true pauseCloses=true");
    }

    static void run(String action)throws Exception {
        if(game==null) {
            ClassLoader loader=Mobile.getPlatform().loader;
            game=Class.forName("a",true,loader);actor=Class.forName("f",true,loader);
            sprite=Class.forName("e",true,loader);lesson=Class.forName("GF3HoneyTutorial",true,loader);
        }
        if(action.equals("timers")){timers();return;}
        if(action.equals("seed") || action.equals("seed-with-raid")) {
            ClassLoader loader=game.getClassLoader();
            Class<?> home=Class.forName("GF3HomePredator",true,loader);
            Class<?> clock=Class.forName("GF3ThiefClock",true,loader);
            method(game,"X",void.class,int.class).invoke(null,15);
            int[] completed=(int[])field(game,null,"cc",int[].class);
            completed[297]=9297;completed[298]=9299;completed[300]=9302;completed[301]=9303;
            int[] ids=(int[])field(game,null,"bD",int[].class);
            int[] statuses=(int[])field(game,null,"cb",int[].class);
            for(int i=0;i<ids.length;i++)if(ids[i]>=9297 && ids[i]<=9304){ids[i]=-1;statuses[i]=0;}
            method(home,"reset",void.class).invoke(null);
            method(clock,"startDay",void.class).invoke(null);
            colony=method(game,"a",actor,int.class,int.class).invoke(null,2,22);
            // This is an owned hive. Starting placement here can consume the diary tap.
            method(actor,"k",void.class,int.class).invoke(colony,512);
            if(n(colony,"J")!=3022) throw new AssertionError("Wrong hive");
            method(game,"a",boolean.class,int.class,int.class,int.class).invoke(null,0,119,-stock(119));
            method(game,"f",void.class,int.class,int.class,boolean.class).invoke(null,302,0,false);
            boolean raid=action.equals("seed-with-raid");
            statuses[0]=raid?2:1;
            if(raid){
                // Recreate the state read from an older save: a prepared
                // recurring fox, saved at phase READY, plus a paused colony.
                MarketProbe.variable(clock,"count",int.class).setInt(null,1);
                MarketProbe.variable(clock,"row",int.class).setInt(null,73);
                MarketProbe.variable(home,"resume",int.class).setInt(null,5);
                MarketProbe.variable(home,"appeared",long.class).setLong(null,System.currentTimeMillis()-1000);
                MarketProbe.variable(actor,"gf3ScaredAt",long.class).setLong(colony,System.currentTimeMillis()-1000);
            }
            // The stock level-15 fixture reached this level artificially
            // and may load a stale first-fox announcement before this seed.
            if(screen()==19 && stage()==0)method(game,"t",void.class).invoke(null);
            System.out.println("HONEY seed pos="+n(colony,"r")+","+n(colony,"s")+" nativeState="+n(colony,"D"));
        } else if(action.equals("live-fox") || action.equals("live-wolf")) {
            waitFor(0,17);
            boolean wolf=action.equals("live-wolf");
            ClassLoader loader=game.getClassLoader();
            Class<?> home=Class.forName("GF3HomePredator",true,loader);
            Class<?> clock=Class.forName("GF3ThiefClock",true,loader);
            Class<?> dogs=Class.forName("GF3Dogs",true,loader);
            synchronized(Class.forName("GF3Presentation",false,loader)){
                Object pet=method(game,"a",actor,int.class,int.class).invoke(null,0,70);
                method(actor,"k",void.class,int.class).invoke(pet,512);
                MarketProbe.variable(actor,"r",int.class).setInt(pet,n(colony,"r")-90);
                MarketProbe.variable(actor,"s",int.class).setInt(pet,n(colony,"s")+45);
                method(dogs,"setStats",void.class,actor,int.class,int.class,int.class)
                    .invoke(null,pet,wolf?100:11,wolf?9:6,wolf?3:1);
                MarketProbe.variable(clock,"elapsed",int.class).setInt(null,300000);
                if(!(Boolean)method(clock,"ready",boolean.class).invoke(null))
                    throw new AssertionError("An unread honey card blocked the normal predator clock");
                // Keep the species deterministic. Placement and pursuit use the game loop.
                MarketProbe.variable(clock,"row",int.class).setInt(null,wolf?74:73);
            }
            long end=System.currentTimeMillis()+5000;
            while((Integer)method(home,"thief",int.class).invoke(null)==0 && System.currentTimeMillis()<end)
                Thread.sleep(60);
            if((Integer)method(home,"thief",int.class).invoke(null)!=(wolf?2:1) ||
                !(Boolean)method(clock,"deployed",boolean.class).invoke(null))
                throw new AssertionError("Predator did not arrive before journal acceptance");
            Thread.sleep(850);
            System.out.println("HONEY_ACTIVE_BEFORE_JOURNAL "+action);
        } else if(action.equals("accept-from-journal")) {
            waitFor(0,17);
            int[] statuses=(int[])field(game,null,"cb",int[].class);
            if(statuses[0]!=1)throw new AssertionError("Honey was accepted without selecting the diary entry");
            short[][][] controls=(short[][][])field(game,null,"a",short[][][].class);
            for(int attempt=0;attempt<3 && screen()==17;attempt++){
                if(controls[1][38][10]!=1)control(65580);
                Thread.sleep(650);
                if(statuses[0]!=1 || stage()!=0)throw new AssertionError("Opening the diary started honey early");
                control(65575);
                Thread.sleep(400);
            }
            if(screen()==19)control(262148,262155);
            waitFor(0,26);
            if(statuses[0]!=2)throw new AssertionError("Honey diary selection did not accept");
            control(327737);
            waitFor(1061,19);
            System.out.println("HONEY_JOURNAL_TAP_OK id=9304");
        } else if(action.equals("clear-guidance")) {
            // This smoke test isolates the scheduler handoff. The full
            // --predator scenario plays the actual lesson to completion.
            if(screen()==19)method(game,"t",void.class).invoke(null);
            int[] ids=(int[])field(game,null,"bD",int[].class);
            int[] states=(int[])field(game,null,"cb",int[].class);
            for(int i=0;i<ids.length;i++)if(ids[i]==9304)states[i]=3;
        } else if(action.equals("guard") || action.equals("resume-raids") || action.equals("protection-ended")) {
            ClassLoader loader=game.getClassLoader();
            Class<?> home=Class.forName("GF3HomePredator",true,loader);
            Class<?> clock=Class.forName("GF3ThiefClock",true,loader);
            if(action.equals("guard")){
                waitFor(1061,19);
                if(!(Boolean)method(home,"protectsProduction",boolean.class).invoke(null))
                    throw new AssertionError("Honey did not protect production");
                int row=(Integer)field(clock,null,"row",int.class);
                int visible=(Integer)method(home,"thief",int.class).invoke(null);
                int quota=(Integer)field(clock,null,"count",int.class);
                if(row!=0 || visible!=0 || quota!=0)
                    throw new AssertionError("Pre-existing raid or quota survived: row="+row+
                         " visible="+visible+" quota="+quota+" screen="+screen()+" honeyStage="+stage());
                if((Long)field(actor,colony,"gf3ScaredAt",long.class)!=0L)
                    throw new AssertionError("Colony still paused after the raid was cleared");
                MarketProbe.variable(clock,"elapsed",int.class).setInt(null,300000);
                if((Boolean)method(clock,"ready",boolean.class).invoke(null) ||
                   (Integer)field(clock,null,"elapsed",int.class)!=300000)
                    throw new AssertionError("Due recurring raid must not interrupt honey");
                System.out.println("HONEY_PREDATOR_OK due=true preexistingCleared=true");
            } else {
                // The completed chapter can still be in the diary awaiting reward claim.
                long end=System.currentTimeMillis()+3000;
                while((stage()!=0 || (Boolean)method(home,"protectsProduction",boolean.class).invoke(null))
                        && System.currentTimeMillis()<end)Thread.sleep(50);
                if(stage()!=0 || (Boolean)method(home,"protectsProduction",boolean.class).invoke(null))
                    throw new AssertionError("A completed lesson still protects the farm");
                if(action.equals("protection-ended")){
                    System.out.println("HONEY_PROTECTION_ENDED_OK");
                    return;
                }
                MarketProbe.variable(clock,"elapsed",int.class).setInt(null,300000);
                end=System.currentTimeMillis()+3000;
                while((Integer)field(clock,null,"row",int.class)==0 && System.currentTimeMillis()<end)
                    Thread.sleep(50);
                int row=(Integer)field(clock,null,"row",int.class);
                int count=(Integer)field(clock,null,"count",int.class);
                if(row==0 || count!=1)
                    throw new AssertionError("Next raid did not resume: screen="+screen()+
                                             " row="+row+" count="+count);
                System.out.println("HONEY_RAIDS_RESUME_OK");
            }
        } else if(action.equals("warn")) {
            dialog(1061);
            dialog(1062);
            waitFor(1063,17);
            Thread.sleep(900);
            Class<?> home=Class.forName("GF3HomePredator",true,game.getClassLoader());
            Object enemy=field(home,null,"fox",actor);
            if(stage()!=1063 || enemy==null || field(game,null,"b",actor)!=enemy ||
               (Integer)field(game,null,"aR",int.class)!=-100)
                throw new AssertionError("The honey guide did not wait on the predator with the original arrow");
        } else if(action.equals("defend")){
            ClassLoader loader=game.getClassLoader();
            Class<?> home=Class.forName("GF3HomePredator",true,loader);
            Class<?> clock=Class.forName("GF3ThiefClock",true,loader);
            Object enemy=field(home,null,"fox",actor);
            int species=n(enemy,"J");
            tap(480-n(enemy,"v")+20,n(enemy,"u"));
            waitFor(1064,17);
            dialog(1065);
            if((Integer)field(clock,null,"row",int.class)!=0 || (Integer)field(clock,null,"count",int.class)!=1 ||
                (Integer)method(home,"thief",int.class).invoke(null)!=0)
                throw new AssertionError("Defense did not finish as exactly one encounter");
            System.out.println("HONEY_DEFENSE_OK predator="+species+" steps=1062,1063,1064,1065");
        } else if(action.equals("intro") || action.equals("after-defense")) {
            if(action.equals("intro"))dialog(1061);
            waitFor(1066,17);Thread.sleep(1100);
            actorTap(colony);
            waitFor(1067,17);Thread.sleep(100);
            if((Integer)field(game,null,"aP",int.class)!=0 || (Integer)field(game,null,"aQ",int.class)!=220 ||
               (Integer)field(game,null,"aR",int.class)!=-50 || field(game,null,"b",actor)!=null)
                throw new AssertionError("Growth tutorial arrow did not move from hive to the APK timer action");
            System.out.println("HONEY_TIMER_ARROW_OK target=button position=220,-50");
            ui(1,3);
            dialog(1068);
            if((Integer)field(game,null,"aP",int.class)!=-1)
                throw new AssertionError("Timer action arrow survived tutorial transition");
            waitFor(1069,17);
        } else if(action.equals("harvest")) {
            for(int i=0;i<6 && stage()==1069 && n(colony,"D")==3;i++) {
                actorTap(colony);Thread.sleep(350);
            }
            // The loose item bounces, then the native farm transfers it into the barn.
            // Tapping its previous position can activate a building beneath a moving drop.
            boolean sawComb=false;
            long deadline=System.currentTimeMillis()+10000;
            while(stage()==1069 && System.currentTimeMillis()<deadline) {
                Object[] layers=(Object[])field(actor,null,"a",Array.newInstance(actor,0).getClass());
                for(Object drop=layers[2];drop!=null;drop=field(actor,drop,"a",actor)) {
                    if(n(drop,"q")==47 && n(drop,"X")==59 && n(drop,"aa")==((3<<16)|119)) {
                        if(!sawComb) System.out.println("HONEY comb arc="+
                            (n(drop,"r")<n(drop,"Y")?"left":"right")+" quantity=3");
                        sawComb=true;
                    }
                }
                Thread.sleep(80);
            }
            if(!sawComb) throw new AssertionError("No three-comb harvest drop appeared");
            if(stock(119)!=3) throw new AssertionError("Harvest yielded "+stock(119));
            dialog(1070);waitFor(1071,28);Thread.sleep(750);tap(438,750);
            dialog(1072);waitFor(1073,17);
            colony=method(lesson,"colony",actor).invoke(null);
            Thread.sleep(700);
            System.out.println("HONEY smoker phase="+stage()+" state="+n(colony,"D")+" id="+n(colony,"J")+
                " smokeSeen="+field(lesson,null,"smoked",boolean.class)+" screen="+screen());
            if(n(colony,"D")!=5) throw new AssertionError("Hive did not need the smoker");
            for(int i=0;i<4 && n(colony,"D")==5;i++){actorTap(colony);Thread.sleep(450);}
            dialog(1074);waitFor(1075,17);
            if(!(Boolean)field(lesson,null,"smoked",boolean.class))throw new AssertionError("Smoker did not run");
            System.out.println("HONEY_SMOKER_OK hive grew again after cleaning");
        } else if(action.equals("checkpoint") || action.equals("restored")) {
            waitFor(1075,17);
            if(stock(119)!=3 || stock(120)!=0 || !(Boolean)field(lesson,null,"smoked",boolean.class) ||
                    !(Boolean)field(lesson,null,"harvested",boolean.class))
                throw new AssertionError("Hive progress or stock lost");
            System.out.println(action.equals("checkpoint")?"HONEY_SAVE_OK":"HONEY_RELOAD_OK");
        } else if(action.equals("press")) {
            Object machine=method(lesson,"find",actor,int.class,int.class).invoke(null,50,28);
            Thread.sleep(850);
            for(int i=0;i<3 && stage()==1075;i++) actorTap(machine);
            dialog(1076);waitFor(1077,11);
            tap(330,140);waitFor(1078,11);
            if(stock(119)!=4) throw new AssertionError("Free fourth honeycomb missing");
            tap(104,136);waitFor(1079,11);
            if(stock(119)!=0 || stock(120)!=1)throw new AssertionError("Tutorial extraction inventory");
            tap(435,751);dialog(1081);
            int[] status=(int[])field(game,null,"cb",int[].class);
            for(int i=0;i<60 && status[0]!=3;i++)Thread.sleep(100);
            if(status[0]!=3) throw new AssertionError("Quest still active");
            System.out.println("HONEY_OK quest=9304 nativeCombYield=3 guideGift=1 honeyJars=1");
        }
    }
}
