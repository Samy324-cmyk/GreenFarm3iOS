import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import javax.microedition.rms.RecordStore;
import javax.microedition.rms.RecordStoreException;
import javax.microedition.rms.RecordStoreNotFoundException;

/** Keeps the other kitchen's native queue available while one is on screen. */
final class GF3KitchenQueue {
    private static final int MAX = 20;
    private static final int MAGIC = 0x484B5131; // HKQ1
    private static final String[] STORES = {"gf3_honey_0", "gf3_honey_1"};
    private static GF3KitchenQueue normal, honey;
    private static boolean usingHoney;
    private static int generation;

    private int slots, count, scroll;
    private int[] ids, names, times, prices, icons, remaining;
    private long[] starts;
    private byte[] phases;
    private boolean[] starred;
    private String[] captions;

    private static GF3KitchenQueue newHoney() {
        GF3KitchenQueue q = new GF3KitchenQueue();
        q.slots = 2;
        q.ids = new int[MAX];
        q.names = new int[MAX];
        q.times = new int[MAX];
        q.starts = new long[MAX];
        q.prices = new int[MAX];
        q.icons = new int[MAX];
        q.phases = new byte[MAX];
        q.starred = new boolean[MAX];
        q.remaining = new int[MAX];
        q.captions = new String[MAX];
        return q;
    }

    private void capture() {
        slots = a.slots; count = a.count; scroll = a.scroll;
        ids = a.ids; names = a.names; times = a.times; starts = a.starts;
        prices = a.prices; icons = a.icons; phases = a.phases; starred = a.starred;
        remaining = a.remaining; captions = a.captions;
    }

    private void install() {
        a.slots = slots; a.count = count; a.scroll = scroll;
        a.ids = ids; a.names = names; a.times = times; a.starts = starts;
        a.prices = prices; a.icons = icons; a.phases = phases; a.starred = starred;
        a.remaining = remaining; a.captions = captions;
    }

    static void select(boolean useHoney) {
        if (usingHoney == useHoney) return;
        if (useHoney) {
            if (normal == null) normal = new GF3KitchenQueue();
            if (honey == null) honey = newHoney();
            normal.capture();
            honey.install();
            GF3HoneyKitchen.enter();
        } else {
            honey.capture();
            normal.install();
            GF3HoneyKitchen.leave();
        }
        usingHoney = useHoney;
    }

    static void newSession() {
        resumeWatermill=false;
        usingHoney = false;
        generation = 0;
        normal = null;
        honey = null;
        GF3HoneyKitchen.leave();
        GF3ExtractorUI.reset();
        a.gd();
    }

    static boolean watermillAvailable() {
        return a.h(9001) || a.f() >= 10;
    }

    private static final int[] watermillButton=new int[4];
    private static boolean resumeWatermill;

    static boolean resumeWatermill() {
        boolean plain=resumeWatermill;
        resumeWatermill=false;
        return plain;
    }

    // A leftover tutorial marker can suppress ordinary dialog input even
    // after the farm is playable. The notice's own arrow must still close it.
    static boolean dismissWatermill(int event) {
        if(event!=2 || g.ab!=2 || a.C==-1 || a.a()!=19 ||
                !g.c(GF3WatermillText.TITLE).equals(a.o))return false;
        short[] arrow=a.controls[4][11];
        if(arrow[10]==0 || arrow[18]==0 || arrow[5]<0)return false;
        e art=a.uiArt[arrow[5]];
        if(art==null)return false;
        art.a(arrow[6],0,watermillButton,0);
        int x=arrow[2]+watermillButton[0],y=arrow[3]+watermillButton[1];
        if(g.ac<x || g.ac>=x+watermillButton[2] || g.ad<y || g.ad>=y+watermillButton[3])
            return false;
        leaveWatermillDialogue();
        return true;
    }

    static void leaveWatermillDialogue() {
        a.c(61);
        resumeWatermill=true;
        a.q(17);
    }

    static boolean openBuilding(int row) {
        if (row == 9) {
            a.a(8);
            return true;
        }
        if (row == 27) {
            if(GF3Watermill.mill())return true;
            // APK cg.iB / cGame.tJ gates this notice on quest 9001.
            // Older J2ME saves can retain advanced levels but lack that
            // completed-quest entry. Keep the opening gate for new farms;
            // a stale tutorial marker must not block an advanced save.
            if (!watermillAvailable()) return false;
            a.e(GF3WatermillText.TITLE, GF3WatermillText.MESSAGE, 7, 0);
            return true;
        }
        if (row != 28) return false;
        select(true);
        a.a(11);
        return true;
    }

    static void resumeFarm() {
        select(false);
        a.C();
    }

    static void openNormal(int menu) {
        select(false);
        a.a(menu);
    }

    static String title(int ordinaryLabel) {
        // Android LATAM[12378], used only on the extractor's queue screen.
        return usingHoney ? "Cocinando miel" : g.c(ordinaryLabel);
    }

    static int slotPrice(int[] prices, int nextSlot) {
        if (nextSlot < 4 || nextSlot > MAX) return 0;
        // Android table 31 groups slots 4–10 first, then 11–20 by building.
        // The mill and kitchen columns have the same prices in release 4.4.4.
        return prices[nextSlot<=10 ? nextSlot-4 : nextSlot+3];
    }

    static boolean screen(int phase) {
        return GF3ExtractorUI.screen(phase,usingHoney,a.drawerOpen);
    }

    static boolean extract(int[] recipe) {
        if (!a.changeStock(0, recipe[6], -recipe[7])) return false;
        if (!a.changeStock(0, recipe[18], 1)) {
            a.changeStock(0, recipe[6], recipe[7]);
            return false;
        }
        a.objective(recipe[1],1,25,false);
        a.order(recipe[1],1,25);
        GF3HoneyTutorial.extracted();
        return true;
    }

    static void openQuest(int recipe) {
        int[][] recipes = h.tables[7].rows;
        boolean honeyRecipe = false;
        for (int i = 0; i < recipes.length; i++) {
            if (recipes[i][1] == recipe) {
                honeyRecipe = recipes[i][4] > 3;
                break;
            }
        }
        if (honeyRecipe) {
            f[] actors = new f[1];
            f.a(0, 50, 28, actors, 1);
            if (actors[0] == null) return;
        }
        select(honeyRecipe);
        a.p(11);
    }

    // The native serializer must always emit the regular kitchen's queue.
    static int normalSlots() { return usingHoney ? normal.slots : a.slots; }
    static byte[] normalPhases() { return usingHoney ? normal.phases : a.phases; }
    static long[] normalStarts() { return usingHoney ? normal.starts : a.starts; }
    static int[] normalTimes() { return usingHoney ? normal.times : a.times; }
    static int[] normalIds() { return usingHoney ? normal.ids : a.ids; }
    static boolean[] normalStarred() { return usingHoney ? normal.starred : a.starred; }

    private byte[] encode(int version) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        out.writeInt(MAGIC);
        out.writeInt(version);
        out.writeByte(slots);
        out.writeByte(count);
        for (int i = 0; i < count; i++) {
            out.writeInt(ids[i]);
            out.writeLong(starts[i]);
            out.writeInt(times[i]);
            out.writeBoolean(starred[i]);
            out.writeByte(phases[i]);
        }
        return bytes.toByteArray();
    }

    private static GF3KitchenQueue decode(byte[] payload, int version) throws IOException {
        if (payload == null) throw new IOException();
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(payload));
        if (in.readInt() != MAGIC || in.readInt() != version) throw new IOException();
        GF3KitchenQueue q = newHoney();
        q.slots = in.readUnsignedByte();
        q.count = in.readUnsignedByte();
        if (q.slots < 2 || q.slots > MAX || q.count > q.slots ||
                payload.length != 10 + 18 * q.count) throw new IOException();
        int[][] recipes = h.tables[7].rows;
        for (int i = 0; i < q.count; i++) {
            q.ids[i] = in.readInt();
            q.starts[i] = in.readLong();
            q.times[i] = in.readInt();
            q.starred[i] = in.readBoolean();
            q.phases[i] = in.readByte();
            int row = 0;
            while (row < recipes.length && recipes[row][1] != q.ids[i]) row++;
            if (row == recipes.length || recipes[row][4] <= 3 || q.times[i] < 0)
                throw new IOException();
            q.names[i] = recipes[row][2];
            q.prices[i] = recipes[row][15];
            q.icons[i] = a.productIcons[recipes[row][18]];
        }
        return q;
    }

    private static int word(byte[] bytes, int pos) {
        return (bytes[pos] << 24) | ((bytes[pos+1] & 255) << 16) |
                ((bytes[pos+2] & 255) << 8) | (bytes[pos+3] & 255);
    }

    private static void word(byte[] bytes, int pos, int value) {
        for (int i = 3; i >= 0; i--) {
            bytes[pos+i] = (byte)value;
            value >>>= 8;
        }
    }

    /** Attach a generation pointer outside the inventory migration footer.
     * The previous side record stays valid until the main RMS write commits. */
    private static final String BACKUP="gf3_progress_backup";
    private static boolean freshSession;
    private static byte[] rawRead(String name) throws IOException {
        RecordStore store=null;
        try {
            store=RecordStore.openRecordStore(name,false);
            return store.getNumRecords()==0?null:store.getRecord(1);
        }catch(RecordStoreNotFoundException missing){return null;}
        catch(RecordStoreException error){throw new IOException("Cannot read "+name+": "+error);}
        finally{if(store!=null)try{store.closeRecordStore();}catch(RecordStoreException ignored){}}
    }
    private static void rawWrite(String name,byte[] data) throws IOException {
        RecordStore store=null;
        try {
            store=RecordStore.openRecordStore(name,true);
            if(store.getNumRecords()==0)store.addRecord(data,0,data.length);
            else store.setRecord(1,data,0,data.length);
            byte[] check=store.getRecord(1);
            if(check.length!=data.length)throw new IOException("Incomplete RMS write");
            for(int i=0;i<check.length;i++)if(check[i]!=data[i])throw new IOException("RMS write mismatch");
        }catch(RecordStoreException error){throw new IOException("Cannot write "+name+": "+error);}
        finally{if(store!=null)try{store.closeRecordStore();}catch(RecordStoreException ignored){}}
    }
    private static int little(byte[] data,int at){
        return (data[at]&255)|((data[at+1]&255)<<8)|((data[at+2]&255)<<16)|(data[at+3]<<24);
    }
    private static int questCount(byte[] data){
        if(data==null || data.length<51200)return -1;
        if(data.length==51200)return 297;
        if(data.length<51218 || data[51200]!='G' || data[51201]!='F' || data[51202]!='C' || data[51203]!=1)return -1;
        int count=(data[51204]&255)|((data[51205]&255)<<8);
        return count>=297 && count<=1024?count:-1;
    }
    static int progressLevel(byte[] data){
        int count=questCount(data);
        if(count<0)return -1;
        int value=little(data,111+count*4)^(-1413816336);
        int level=(value>>9)|(value<<23);
        return level>=0 && level<=100?level:-1;
    }
    private static int completed(byte[] data){
        int count=questCount(data),done=0;
        for(int i=0;i<count;i++)if(little(data,111+i*4)>=9000)done++;
        return done;
    }
    private static boolean regresses(byte[] candidate,byte[] prior){
        int before=progressLevel(prior),after=progressLevel(candidate);
        return before>=0 && (after<before || completed(candidate)<completed(prior));
    }
    private static byte[] recover(byte[] primary,byte[] backup){
        if(progressLevel(primary)<0)return progressLevel(backup)>=0?backup:primary;
        if(regresses(primary,backup))return backup;
        return primary;
    }
    static synchronized void write(String name, byte[] main) throws IOException {
        if(usingHoney && honey!=null)honey.capture();
        byte[] previous=rawRead(name);
        byte[] backup=rawRead(BACKUP);
        if(!freshSession && previous==null && backup==null && rawRead("save_farm0")!=null)
            throw new IOException("Farm exists without a verified progression record");
        if(progressLevel(main)<0 || regresses(main,previous) || regresses(main,backup))
            throw new IOException("Refused to overwrite existing farm progression");
        // Keep last verified full progression record before the next write.
        // Never replace a good backup with a damaged or lower-level record.
        if(progressLevel(previous)>=0 && !regresses(previous,backup))rawWrite(BACKUP,previous);
        if(honey==null || (honey.slots==2 && honey.count==0)){
            rawWrite(name,main);freshSession=false;return;
        }
        int next=generation+1;
        rawWrite(STORES[next&1],honey.encode(next));
        byte[] linked=new byte[main.length+8];
        System.arraycopy(main,0,linked,0,main.length);
        word(linked,main.length,MAGIC);word(linked,main.length+4,next);
        rawWrite(name,linked);generation=next;freshSession=false;
    }

    static synchronized byte[] read(String name) throws IOException {
        freshSession=false;
        byte[] primary;
        try{primary=rawRead(name);}catch(IOException bad){primary=null;System.out.println(bad);}
        byte[] backup=rawRead(BACKUP);
        byte[] main=recover(primary,backup);
        select(false);honey=null;generation=0;
        if(main==null){
            if(rawRead("save_farm0")!=null)throw new IOException("Farm exists but progress is missing; restore a backup");
            freshSession=true;return null;
        }
        if(progressLevel(main)<0)throw new IOException("Invalid farm progress; original record preserved");
        if(main==backup)System.out.println("GF3 recovered previous progression backup");
        if(main.length<8 || word(main,main.length-8)!=MAGIC)return main;
        generation=word(main,main.length-4);
        // A lost ancillary honey queue must not reset the player's level
        // and quests. Keep the raw backup and recover the main record.
        try{honey=decode(rawRead(STORES[generation&1]),generation);}
        catch(IOException bad){System.out.println("GF3 honey queue unavailable: "+bad);honey=null;}
        byte[] legacy=new byte[main.length-8];
        System.arraycopy(main,0,legacy,0,legacy.length);
        return legacy;
    }

}
