/** Projects a campaign objective into the ordinary quest notebook. Its progress
 * belongs to the mill campaign: native saves retain only the ordinary cards. */
final class GF3WatermillJournal {
    private static final int BASE=304, FIRST=9310, COUNT=9;
    private static int[] displaced;
    private static int[] generation;
    private static final int[] ICONS={18,19,20,21,22,23,24,25,26};

    static void reset(){displaced=null;generation=null;}
    static boolean owns(int id){return id>=FIRST && id<FIRST+COUNT;}
    static int icon(int id){return ICONS[id-FIRST];}
    static boolean hidden(int id){return displaced!=null && displaced[0]==id;}
    private static int expected(){
        int stage=GF3Watermill.stage();
        if(stage==0)return GF3Watermill.eligible()?BASE:-1;
        if(stage<=2)return BASE+1;
        if(stage==3)return GF3Watermill.constructionTime()>0L?BASE+3:BASE+2;
        if(stage==4)return BASE+4;
        if(stage==5)return BASE+5;
        int story=GF3Watermill.storyCard();
        return story<0?-1:BASE+story;
    }
    private static int index(){
        if(a.bD!=null)for(int i=0;i<a.bD.length;i++)if(owns(a.bD[i]))return i;
        return -1;
    }
    private static int empty(){
        for(int i=0;i<a.bD.length;i++)if(!a.O(i))return i;
        return -1;
    }

    static void restoreHiddenIfFree(){
        if(displaced==null || a.F!=0 || a.bD!=generation || index()<0)return;
        int target=empty();
        if(target>=0){
            GF3HomePredator.installJournal(displaced,target);
            displaced=null;
        }
    }

    static void tick(){
        if(a.F!=0 || a.bD==null)return;
        if(generation!=a.bD){displaced=null;generation=a.bD;}
        int want=expected();
        int slot=index();
        if(want>=0)restoreHiddenIfFree();
        if(want<0){
            if(slot>=0)a.refreshJournal(false);
            if(slot>=0 && displaced==null){
                int selection=a.fE;
                a.cb[slot]=3;
                a.removeDiaryCard(slot);
                if(selection!=slot)a.fE=selection>slot?selection-1:selection;
            } else if(displaced!=null){
                int target=slot>=0?slot:empty();
                if(target>=0){
                    GF3HomePredator.installJournal(displaced,target);
                    displaced=null;
                }
            }
            return;
        }
        if(slot<0) {
            slot=empty();
            // Never displace an APK guide or overwrite the already deferred
            // card of that guide. The diary becomes available at the next gap.
            if(slot<0 && displaced==null && !GF3HomePredator.guideHasSuspendedCard()){
                int tail=a.bD.length-1;
                if(!GF3HomePredator.isGuidedChapter(a.bD[tail]) && a.bE[tail]>=0){
                    displaced=GF3HomePredator.journalState(tail);
                    slot=tail;
                }
            }
        }
        if(slot<0)return;
        if(a.bE[slot]!=want){
            a.refreshJournal(false);
            a.f(want,slot,false);
            a.cb[slot]=2;
            a.done1[slot]=a.done2[slot]=a.done3[slot]=false;
            a.bI[slot]=a.bN[slot]=a.bS[slot]=a.encodeCounter(0);
        }
        if(want==BASE+1)a.bI[slot]=a.encodeCounter(GF3Watermill.cratesFound());
    }

    // Called only while writing the native save. If an ordinary card was
    // temporarily hidden its exact quest, state and counters are written back
    // into the same row; otherwise compact past the transient projection.
    private static int baseIndex(int index,int mill){
        return mill>=0 && displaced==null && index>=mill?index+1:index;
    }
    private static int nativeInt(int index,int[] values,int member){
        int mill=index();
        if(index==mill && displaced!=null)return displaced[member];
        int nativeSlot=baseIndex(index,mill);
        if(nativeSlot>=values.length)return member==1?-1:member==2?0:a.encodeCounter(0);
        return values[nativeSlot];
    }
    private static boolean nativeFlag(int index,boolean[] values,int mask){
        int mill=index();
        if(index==mill && displaced!=null)return (displaced[6]&mask)!=0;
        int nativeSlot=baseIndex(index,mill);
        return nativeSlot<values.length && values[nativeSlot];
    }
    static int nativeRow(int i){return nativeInt(i,a.bE,1);}
    static int nativeStatus(int i){return nativeInt(i,a.cb,2);}
    static int nativeFirst(int i){return nativeInt(i,a.bI,3);}
    static int nativeSecond(int i){return nativeInt(i,a.bN,4);}
    static int nativeThird(int i){return nativeInt(i,a.bS,5);}
    static boolean nativeDone1(int i){return nativeFlag(i,a.done1,1);}
    static boolean nativeDone2(int i){return nativeFlag(i,a.done2,2);}
    static boolean nativeDone3(int i){return nativeFlag(i,a.done3,4);}
}
