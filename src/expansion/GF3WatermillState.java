/** Durable mill state packed into reserved space, compatible with beta one. */
final class GF3WatermillState {
    static final int WAIT=0, BRANCHES=1, STONES=2, REPAIR=3, FIRST=4, BREAD=5, DONE=6;
    static final int WOOL=3, WHEAT=9, FLOUR=28, PAN=76, HONEY=120, FABRIC=141, SWEATER=142, SOCKS=143;
    static final int MILL_FLOUR=0, WEAVE=1, KNIT_SWEATER=2, KNIT_SOCKS=3, RECIPES=4;
    static final int LOOM=4, WALT=5, HAROLD=6, END=7;
    private static final int[] INGREDIENTS={WHEAT,WOOL,FABRIC,FABRIC}, PRODUCTS={FLOUR,FABRIC,SWEATER,SOCKS};
    private static final int[] COST={4,3,2,1}, YIELD={3,2,1,1}, MINUTES={12,12,20,8};
    static final int OFFSET=51136, BYTES=24, PARTS=3, CRATES=6, KIT=7, SKIP=5;
    static final long BATCH_MS=12L*60L*1000L, BUILD_MS=30L*60L*1000L;
    int stage,breadBefore,materials,decoys,variation,story,recipe;
    long ready,building;
    boolean lessonSeen;

    private static long time(byte[] b,int p) {
        long end=0L;
        for(int i=0;i<8;i++)end|=(b[p+i]&255L)<<(8*i);
        return end;
    }
    private static void time(byte[] b,int p,long v) {
        for(int i=0;i<8;i++)b[p+i]=(byte)(v>>>(8*i));
    }
    void read(byte[] b) {
        stage=WAIT;breadBefore=0;story=0;materials=0;decoys=0;variation=0;ready=0L;building=0L;lessonSeen=false;recipe=MILL_FLOUR;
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
        stage=s==STONES?BRANCHES:s;breadBefore=s==DONE?0:last;
        // In old saves the bread baseline is cleared once bread is delivered.
        // The sequel uses that same word only after DONE. Older versions can
        // read the record without changing row, alignment or completed status.
        story=s==DONE && last<=END?last:0;ready=end;building=build;materials=mask;
        // The last reserved byte was unused in older saves. Their three
        // existing locations remain the real parts, with three new decoys.
        int search=b[p+23]&255;
        if(version==2 && stage!=WAIT && (search&64)!=0){
            decoys=search&7;variation=(search>>3)&7;lessonSeen=(search&128)!=0;
        }else if(version==2 && stage>=BREAD && (search&124)==48){
            // The search is over. This distinct tag in its old byte cannot
            // mistake a pre-update save's crate pattern for a non-flour batch.
            recipe=search&3;lessonSeen=(search&128)!=0;
        }
    }
    void write(byte[] b) {
        if(b==null || b.length<OFFSET+BYTES)return;
        int p=OFFSET;
        b[p]='W';b[p+1]='M';b[p+2]=2;b[p+3]=(byte)stage;
        int extra=stage==DONE?story:breadBefore;
        b[p+4]=(byte)extra;b[p+5]=(byte)(extra>>>8);
        time(b,p+6,ready);b[p+14]=(byte)materials;time(b,p+15,building);
        int detail=stage>=BREAD ? 48|recipe : 64|(variation<<3)|decoys;
        b[p+23]=(byte)(detail|(lessonSeen?128:0));
    }
    boolean accept() {return accept(0);}
    boolean accept(int seed) {
        if(stage!=WAIT)return false;
        stage=BRANCHES;variation=seed&7;return true;
    }
    int crates() {
        return (materials&1)+((materials>>1)&1)+((materials>>2)&1);
    }
    boolean isPart(int site) {
        int pair=site%PARTS;
        return ((variation>>pair)&1)==site/PARTS;
    }
    boolean has(int site) {
        if(site<0 || site>=CRATES)return true;
        return ((isPart(site)?materials:decoys)&(1<<(site%PARTS)))!=0;
    }
    int openCrate(int site) {
        if(stage!=BRANCHES || has(site))return -1;
        int pair=site%PARTS;
        if(!isPart(site)){
            decoys|=1<<pair;
            return -2-pair;
        }
        materials|=1<<pair;
        if(materials==KIT)stage=REPAIR;
        return pair;
    }
    boolean collectCrate(int site) {return openCrate(site)>=0;}
    boolean build(long now) {
        if(stage!=REPAIR || building!=0L || now<=0L || now>Long.MAX_VALUE-BUILD_MS)return false;
        building=now+BUILD_MS;return true;
    }
    static int progress(long left,long duration,int width) {
        if(left>=duration)return 0;
        if(left<=0L)return width;
        return (int)((duration-left)*width/duration);
    }
    long construction(long now) {return building==0L?0L:Math.max(0L,Math.min(BUILD_MS,building-now));}
    boolean completeBuild(long now,boolean expedited) {
        if(stage!=REPAIR || building==0L || (!expedited && now<building))return false;
        building=0;stage=FIRST;return true;
    }
    boolean idle() {return stage>=FIRST && ready==0L;}
    boolean select(int index) {
        if(!idle() || index<0 || index>=RECIPES || (stage==FIRST && index!=MILL_FLOUR))return false;
        recipe=index;return true;
    }
    int ingredient() {return INGREDIENTS[recipe];}
    int product() {return PRODUCTS[recipe];}
    int cost() {return COST[recipe];}
    int yieldCount() {return YIELD[recipe];}
    static int minutes(int index) {return MINUTES[index];}
    long duration() {return minutes(recipe)*60000L;}
    boolean start(long now) {
        if(!idle() || now<=0 || now>Long.MAX_VALUE-duration())return false;
        ready=now+duration();return true;
    }
    long timeLeft(long now) {return ready==0L?0L:Math.max(0L,Math.min(duration(),ready-now));}
    boolean ripe(long now) {return ready!=0L && now>=ready;}
    boolean collected(long now,int bread) {
        if(!ripe(now))return false;
        ready=0L;
        if(stage==FIRST) {
            stage=BREAD;breadBefore=Math.max(0,Math.min(30000,bread));
        }else if(recipe==MILL_FLOUR)advanceStory(2);
        else if(recipe==WEAVE)advanceStory(LOOM);
        return true;
    }
    boolean canDeliver(int stock) {return stage==BREAD && stock>breadBefore;}
    void deliver() {if(stage==BREAD){stage=DONE;breadBefore=0;story=0;}}
    boolean advanceStory(int expected) {
        if(stage!=DONE || story!=expected || expected<0 || expected>=END)return false;
        story++;return true;
    }
}
