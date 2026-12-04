public class WatermillStateTest {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    public static void main(String[] args) {
        GF3WatermillState a=new GF3WatermillState();
        byte[] old=new byte[51218];old[51184]='W';a.read(old);
        check(a.stage==0 && !a.start(1000),"legacy progress");
        for(int i=0;i<4;i++){check(a.clear(i),"advancement");check(!a.clear(i),"duplicate action");}
        check(a.start(1000) && !a.start(1001) && !a.collected(1001,0),"single batch/timer");
        a.write(old);
        check(old[51184]=='W',"neighboring wheel record");
        GF3WatermillState b=new GF3WatermillState();b.read(old);
        check(b.ready==1000+GF3WatermillState.BATCH_MS,"timer preserved");
        check(b.collected(b.ready,2) && b.stage==5 && !b.canDeliver(2) && b.canDeliver(3),"new bread");
        b.deliver();check(b.stage==6 && b.start(1000000) && b.collected(b.ready,0) && b.stage==6,"repeatable production");
        System.out.println("WATERMILL_STATE_OK historical save, one-time repairs, batch/reopen, repeat");
    }
}
