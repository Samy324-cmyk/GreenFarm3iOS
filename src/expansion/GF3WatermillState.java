/** Durable mill state packed into reserved space, compatible with beta one. */
final class GF3WatermillState {
    static final int WAIT=0, BRANCHES=1, STONES=2, REPAIR=3, FIRST=4, BREAD=5, DONE=6;
    static final int WHEAT=9, FLOUR=28, PAN=76, INPUT=4, OUTPUT=3;
    static final int OFFSET=51136, BYTES=24, CRATES=3, KIT=7, SKIP=5;
    static final long BATCH_MS=12L*60L*1000L, BUILD_MS=30L*60L*1000L;
    int stage,breadBefore,materials;
    long ready,building;

    private static long time(byte[] b,int p) {
        long end=0L;
        for(int i=0;i<8;i++)end|=(b[p+i]&255L)<<(8*i);
        return end;
    }
    private static void time(byte[] b,int p,long v) {
        for(int i=0;i<8;i++)b[p+i]=(byte)(v>>>(8*i));
    }
    void read(byte[] b) {
        stage=WAIT;breadBefore=0;materials=0;ready=0L;building=0L;
        int p=OFFSET;
        if(b==null || b.length<OFFSET+BYTES || b[p]!='W' || b[p+1]!='M')return;
        int version=b[p+2]&255,s=b[p+3]&255;
        if(version!=1 && version!=2)return;
        int last=(b[p+4]&255)|((b[p+5]&255)<<8);
        long end=time(b,p+6),build=version==2?time(b,p+15):0L;
        int mask=version==2?(b[p+14]&255):s>=REPAIR?KIT:s==STONES?1:0;
        if(s>DONE || (s<FIRST && end!=0L) || end<0L || last>30000 ||
                build<0L || (s!=REPAIR && build!=0L) || mask>KIT ||
                (s==WAIT && mask!=0) || (s>=REPAIR && mask!=KIT))return;
        stage=s==STONES?BRANCHES:s;breadBefore=last;ready=end;building=build;materials=mask;
    }
    void write(byte[] b) {
        if(b==null || b.length<OFFSET+BYTES)return;
        int p=OFFSET;
        b[p]='W';b[p+1]='M';b[p+2]=2;b[p+3]=(byte)stage;
        b[p+4]=(byte)breadBefore;b[p+5]=(byte)(breadBefore>>>8);
        time(b,p+6,ready);b[p+14]=(byte)materials;time(b,p+15,building);
    }
    boolean accept() {
        if(stage!=WAIT)return false;
        stage=BRANCHES;return true;
    }
    int crates() {
        return (materials&1)+((materials>>1)&1)+((materials>>2)&1);
    }
    boolean has(int i) {return (materials&(1<<i))!=0;}
    boolean collectCrate(int i) {
        if(stage!=BRANCHES || i<0 || i>=CRATES || has(i))return false;
        materials|=1<<i;
        if(materials==KIT)stage=REPAIR;
        return true;
    }
    boolean build(long now) {
        if(stage!=REPAIR || building!=0L || now<=0L || now>Long.MAX_VALUE-BUILD_MS)return false;
        building=now+BUILD_MS;return true;
    }
    long construction(long now) {return building==0L?0L:Math.max(0L,Math.min(BUILD_MS,building-now));}
    boolean completeBuild(long now,boolean expedited) {
        if(stage!=REPAIR || building==0L || (!expedited && now<building))return false;
        building=0;stage=FIRST;return true;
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
    void deliver() {if(stage==BREAD){stage=DONE;breadBefore=0;}}
}
