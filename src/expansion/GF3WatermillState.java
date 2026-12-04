/** Watermill campaign state; no ownership of engine controls or inventory. */
final class GF3WatermillState {
    static final int WAIT=0, BRANCHES=1, STONES=2, REPAIR=3, FIRST=4, BREAD=5, DONE=6;
    static final int WHEAT=9, FLOUR=28, PAN=76, INPUT=4, OUTPUT=3;
    static final int OFFSET=51136, BYTES=24;
    static final long BATCH_MS=12L*60L*1000L;
    int stage,breadBefore;
    long ready;

    void read(byte[] b) {
        stage=WAIT;breadBefore=0;ready=0L;
        int p=OFFSET;
        if(b==null || b.length<OFFSET+BYTES || b[p]!='W' || b[p+1]!='M' || b[p+2]!=1)return;
        int s=b[p+3]&255;
        int last=(b[p+4]&255)|((b[p+5]&255)<<8);
        long end=0L;
        for(int i=0;i<8;i++)end|=(b[p+6+i]&255L)<<(8*i);
        if(s>DONE || (s<FIRST && end!=0L) || end<0L || last>30000)return;
        stage=s;breadBefore=last;ready=end;
    }

    void write(byte[] b) {
        int p=OFFSET;
        b[p]='W';b[p+1]='M';b[p+2]=1;b[p+3]=(byte)stage;
        b[p+4]=(byte)breadBefore;b[p+5]=(byte)(breadBefore>>>8);
        for(int i=0;i<8;i++)b[p+6+i]=(byte)(ready>>>(8*i));
    }

    boolean clear(int expected) {
        if(stage!=expected || expected<WAIT || expected>REPAIR)return false;
        stage++;
        return true;
    }

    boolean idle() {return stage>=FIRST && ready==0L;}
    boolean start(long now) {
        if(!idle() || now<=0 || now>Long.MAX_VALUE-BATCH_MS)return false;
        ready=now+BATCH_MS;return true;
    }
    long timeLeft(long now) {return ready==0L?0L:Math.max(0L,Math.min(BATCH_MS,ready-now));}
    boolean ripe(long now) {return ready!=0L && now>=ready;}
    boolean collected(long now,int bread) {
        if(!ripe(now))return false;
        ready=0L;
        if(stage==FIRST) {
            stage=BREAD;breadBefore=Math.max(0,Math.min(30000,bread));
        }
        return true;
    }
    boolean canDeliver(int stock) {return stage==BREAD && stock>breadBefore;}
    void deliver() {stage=DONE;breadBefore=0;}
}
