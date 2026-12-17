/** Test the sequel with a disposable copy of an established, restored farm.
 * Only the original campaign milestones and supply stocks are arranged.
 * Actual gifts, acknowledgement, milling and the journal use physical taps. */
final class WatermillStoryProbe {
    private static Class<?> game,lock,helper,engine;
    private static Object state;
    private static void check(boolean ok,String message){WatermillGameplay.check(ok,message);}
    private static int story()throws Exception{return WatermillGameplay.i(engine,state,"story");}
    private static int card()throws Exception{
        return (Integer)WatermillGameplay.method(helper,"storyCard",int.class).invoke(null);
    }
    private static int stock(int p)throws Exception{return WatermillGameplay.stock(p);}
    private static int[] ledger()throws Exception{return (int[])WatermillGameplay.vf(game,"cc",int[].class).get(null);}
    private static void unlock(int row,int id)throws Exception{
        synchronized(lock){ledger()[row]=id;}
        Thread.sleep(350);
    }
    private static void init()throws Exception{
        WatermillGameplay.init();WatermillDiaryProbe.init();
        game=WatermillGameplay.game;lock=WatermillGameplay.lock;helper=WatermillGameplay.helper;
        engine=WatermillGameplay.engine;state=WatermillGameplay.state;
    }
    private static void save()throws Exception{WatermillGameplay.method(lock,"saveNow",void.class).invoke(null);}
    private static void textile(int recipe,int output,int count)throws Exception{
        int before=stock(output);
        WatermillGameplay.openRecipe();
        check(WatermillGameplay.i(engine,state,"recipe")==recipe,"Unexpected mission recipe "+recipe);
        WatermillGameplay.recipeAction();
        synchronized(lock){
            java.lang.reflect.Field end=WatermillGameplay.vf(engine,"ready",long.class);
            check(end.getLong(state)>System.currentTimeMillis(),"Textile batch did not start");
            end.setLong(state,System.currentTimeMillis()-10L);
        }
        WatermillGameplay.recipeAction();
        check(stock(output)==before+count,"Missing textile output "+output);
        WatermillGameplay.recipeClose();
    }
    private static void mailbox(String title,String reply)throws Exception{
        WatermillGameplay.open(WatermillGameplay.box,title);
        WatermillGameplay.arrow();
        WatermillGameplay.waitScreen(19);
        String current=(String)WatermillGameplay.vf(game,"o",String.class).get(null);
        check(reply.equals(current),"Wrong reply: "+current);
        WatermillGameplay.arrow();
        WatermillGameplay.waitScreen(17);
    }
    static void play()throws Exception {
        init();
        synchronized(lock){
            int[] cc=ledger();
            cc[1]=9001;cc[49]=9049;cc[121]=-1;cc[148]=-1;cc[303]=-1;
            int[] prior={9297,9299,9301,9302,9303,9304};
            for(int n=0;n<prior.length;n++)cc[297+n]=prior[n];
            WatermillGameplay.method(game,"X",void.class,int.class).invoke(null,28);
            WatermillGameplay.vf(game,"C",int.class).setInt(null,-1);
            WatermillGameplay.vf(engine,"stage",int.class).setInt(state,6);
            WatermillGameplay.vf(engine,"materials",int.class).setInt(state,7);
            check(WatermillGameplay.change(9,8),"Provide test wheat");
            check(WatermillGameplay.change(120,1),"Provide test honey");
        }
        Thread.sleep(600);
        int honey=stock(120),wheat=stock(9),flour=stock(28);
        check(WatermillGameplay.stage()==6 && story()==0 && card()==-1,"Must wait for the real honey candy milestone");
        unlock(303,9305);
        check(card()==6,"Honey candy didn't unlock Harold's letter");
        WatermillDiaryProbe.show(6);
        mailbox("Un frasco para Harold","La carta de Harold");
        check(story()==1 && stock(120)==honey-1 && card()==-1,"Exactly one honey and wait for Humphrey");

        unlock(121,9121);
        check(card()==7,"Original restaurant proposal should unlock Hal");
        WatermillDiaryProbe.show(7);
        WatermillGameplay.millTouch();WatermillGameplay.waitScreen(19);
        check("El cuaderno de Hal".equals(WatermillGameplay.vf(game,"o",String.class).get(null)) &&
              WatermillGameplay.i(game,null,"eG")==26,"Hal's new original-portrait scene didn't open");
        WatermillGameplay.arrow();WatermillGameplay.waitScreen(27);
        check(story()==2 && card()==7,"Talking to Hal alone should not complete milling");
        WatermillGameplay.recipeAction();
        long now=System.currentTimeMillis();
        check(stock(9)==wheat-4 && stock(28)==flour && story()==2 &&
              WatermillGameplay.vf(engine,"ready",long.class).getLong(state)>now+600000L,"Real timed batch missing");
        synchronized(lock){WatermillGameplay.vf(engine,"ready",long.class).setLong(state,System.currentTimeMillis()-10L);}
        WatermillGameplay.recipeAction();
        check(story()==3 && stock(28)==flour+3 && card()==-1,"Actual flour should still wait for restaurant prep");
        WatermillGameplay.recipeClose();

        unlock(148,9148);
        check(card()==8,"Original restaurant preparations should unlock the delivery");
        WatermillDiaryProbe.show(8);
        mailbox("Harina para la mansión","De la rueda a la mesa");
        check(story()==4 && stock(28)==flour+1 && WatermillGameplay.stage()==6 && card()==9,"Expected two-sack delivery");
        synchronized(lock){check(WatermillGameplay.change(3,6),"Provide test wool");}
        int wool=stock(3),fabric=stock(141),sweater=stock(142),socks=stock(143);
        WatermillDiaryProbe.show(9);
        textile(1,141,2);
        check(story()==5 && card()==10 && stock(3)==wool-3,"Collecting fabric should unlock Walt");
        WatermillDiaryProbe.show(10);
        textile(2,142,1);
        check(story()==5 && stock(141)==fabric,"Keep the sweater until the mailbox handoff");
        mailbox("Un suéter para Walt","Una nota de Walt");
        check(story()==6 && stock(142)==sweater && card()==11,"Deliver exactly one sweater to Walt");
        WatermillDiaryProbe.show(11);
        textile(1,141,2);
        check(story()==6 && stock(3)==wool-6,"A second batch of cloth must not skip the socks");
        textile(3,143,1);
        check(story()==6 && stock(141)==fabric+1,"Keep socks until delivered");
        mailbox("Pies calientitos","Una carta de Harold");
        check(story()==7 && stock(143)==socks && card()==-1,"Deliver one pair to Harold");
        save();
        System.out.println("WATERMILL_STORY_PLAY_OK cards=9316..9321 gates=9305,9121,9148 honey=1 flour=2 wool=6 sweater=1 socks=1");
    }
    static void reload()throws Exception{
        init();
        check(WatermillGameplay.stage()==6 && story()==7 && card()==-1,
              "Story completion changed after cold load");
        check(ledger()[303]==9305 && ledger()[121]==9121 && ledger()[148]==9148,
              "Original chronology was rewritten");
        WatermillGameplay.openRecipe();
        System.out.println("WATERMILL_STORY_RELOAD_OK");
    }
}
