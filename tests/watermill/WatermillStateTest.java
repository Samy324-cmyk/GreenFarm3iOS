public class WatermillStateTest {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    public static void main(String[] args) {
        GF3WatermillState a=new GF3WatermillState();int off=GF3WatermillState.OFFSET;
        byte[] old=new byte[51218];old[51184]='W';a.read(old);
        check(a.stage==0 && !a.start(1000) && !a.build(1000),"legacy progress");
        check(a.accept() && !a.accept(),"accept once");
        check(a.collectCrate(2) && !a.collectCrate(2),"crate once");
        a.write(old);a.read(old);
        check(a.crates()==1 && a.has(2),"crate identity persists");
        check(a.collectCrate(0) && a.collectCrate(1) && a.stage==3 && !a.collectCrate(0),"final crate");
        check(a.build(1000L) && !a.build(1100L) && !a.completeBuild(1100L,false),"clock not instant");
        a.write(old);a.read(old);
        check(a.construction(2000L)==GF3WatermillState.BUILD_MS-1000L,"clock persists");
        check(a.completeBuild(a.building,false) && a.stage==4,"natural finish offline");
        check(!a.completeBuild(1000L,true),"cannot finish twice");
        check(a.start(1000L) && !a.start(1001L) && !a.collected(1001L,0),"single batch/timer");
        a.write(old);check(old[51184]=='W',"other record untouched");
        a.read(old);
        check(a.ready==1000L+GF3WatermillState.BATCH_MS,"saved milling");
        check(a.collected(a.ready,2) && a.stage==5 && !a.canDeliver(2) && a.canDeliver(3),"new bread");
        a.deliver();check(a.stage==6 && a.start(1000000L) && a.collected(a.ready,0) && a.stage==6,"repeats");
        for(int i=6;i<14;i++)old[off+i]=0;
        old[off+2]=1;old[off+3]=2;old[off+14]=0;a.read(old);
        check(a.stage==1 && a.crates()==1,"beta one with branches doesn't lose progress");
        old[off+3]=3;a.read(old);
        check(a.stage==3 && a.crates()==3 && a.build(1200L) && a.completeBuild(1300L,true),"beta one repair and paid path");
        old[off+3]=6;a.read(old);check(a.stage==6,"beta one completed isn't reset");
        System.out.println("WATERMILL_STATE_OK crates, paid/free repair, reopen, batch, migration");
    }
}
