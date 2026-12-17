import java.io.IOException;

/** The first fox and the player's dog in the offline level-ten quest. */
final class GF3HomePredator {
    private static final int ALERT=1, ADOPT=2, NEED_DOG=3, FEED=4, READY=5,
            WALK=6, FIGHT=7, RETREAT=8, REWARD=9, REMINDER=10,
            OPEN_MILL=11, COOKING=12, FEED_PUPPY=13, GROWN=14,
            NEED_LIVESTOCK=15, PLACE_CHICKEN=16;
    private static final int[] bounds=new int[4];
    private static int step;
    private static f fox, dog;
    private static k effect;
    private static boolean redrawMap;
    private static int redrawFrames;
    private static boolean pressed;
    private static boolean scrollFeed;
    private static boolean showingChicken;
    private static int resume;
    private static long appeared;
    private static int[] suspended;
    private static int suspendUntil;
    private static int pendingCard=-1;

    // A second quest notification can overwrite fE while the introduction
    // is visible. Keep the tapped quest by ID even if the list is compacted.
    static void rememberCard(int screen){
        pendingCard=a.bD[a.fE];
        a.eJ=screen;
    }
    static int acceptedSlot(){
        if(pendingCard>=0){
            for(int i=0;i<a.k;i++)if(a.bD[i]==pendingCard){a.fE=i;break;}
        }
        pendingCard=-1;
        return a.fE;
    }

    private GF3HomePredator() {}

    private static f ownedDog() {
        return GF3Doghouse.resident(null);
    }

    private static int slot() {
        for(int i=0;i<a.bD.length;i++)
            if(a.bD[i]==9297 && a.cb[i]==2) return i;
        return -1;
    }

    private static boolean active(int id) {
        for(int i=0;i<a.bD.length;i++) if(a.bD[i]==id) return true;
        return false;
    }

    static boolean accepted(int id){
        if(a.bD!=null && a.cb!=null)for(int i=0;i<a.bD.length;i++)if(a.bD[i]==id && a.cb[i]>=2)return true;
        return false;
    }
    static boolean completedOrSuspended(int id){return a.h(id) || suspended!=null && suspended[0]==id || GF3WatermillJournal.hidden(id);}
    static int journalIcon(int slot){
        if(GF3WatermillJournal.owns(a.bD[slot]))return GF3WatermillJournal.icon(a.bD[slot]);
        int category=a.bH[slot];
        if(category==11 && a.bD[slot]>=9297 && a.bD[slot]<=9301)return 14;
        if(category==12 && a.bD[slot]>=9302 && a.bD[slot]<=9305)return 15;
        return category-1;
    }
    static boolean isGuidedChapter(int id){return guided(id);}
    static boolean guideHasSuspendedCard(){return suspended!=null;}
    private static boolean guided(int id){return id==9297 || id==9299 || id>=9302 && id<=9304;}
    private static boolean special(int id){
        for(int q:GF3HomeData.quests)if(q==id)return true;
        return false;
    }
    private static int due() {
        if(a.F!=0 || (a.C!=-1 && a.C!=10) || a.bD==null || a.cb==null)return -1;
        // Do not run two guided expansion chapters simultaneously.
        for(int i=0;i<a.bD.length;i++)
            if(guided(a.bD[i]))return -1;
        int[] chain=GF3HomeData.quests;
        for(int i=0;i<chain.length;i++){
            if(a.f()<GF3HomeData.levels[i] || a.h(chain[i]) || active(chain[i]))continue;
            if(chain[i]>=9302 && chain[i]<=9304 && (!a.h(9299) || active(9299) || accepted(9301)))continue;
            boolean ready=true;
            for(int dependency:GF3HomeData.prerequisites[i])if(!a.h(dependency) || active(dependency))ready=false;
            if(ready)return 297+i;
        }
        return -1;
    }
    static int ordinarySlots(){
        // Reserve a slot only while an APK guide has displaced a quest.
        return suspended==null?a.k:Math.max(1,a.k-1);
    }
    // APK XA/YA store the row, status, objective counters and completion
    // flags. Preserve the one overwritten slot in MIDP without rewinding
    // any of the other three slots if they progress during the lesson.
    static int[] journalState(int slot){
        return new int[]{a.bD[slot],a.bE[slot],a.cb[slot],a.bI[slot],a.bN[slot],a.bS[slot],
                 (a.done1[slot]?1:0)|(a.done2[slot]?2:0)|(a.done3[slot]?4:0),slot};
    }
    static void installJournal(int[] old,int target){
        a.f(old[1],target,false);
        a.cb[target]=old[2];a.bI[target]=old[3];a.bN[target]=old[4];a.bS[target]=old[5];
        a.done1[target]=(old[6]&1)!=0;a.done2[target]=(old[6]&2)!=0;a.done3[target]=(old[6]&4)!=0;
    }
    private static void suspend(int slot,int end){
        if(suspended!=null || !a.O(slot))return;
        suspended=journalState(slot);
        suspendUntil=end;
    }
    private static void restoreJournal(){
        if(suspended==null || !a.h(suspendUntil) || active(suspendUntil))return;
        int target=suspended[7];
        if(target<0 || target>=a.k || a.O(target)){
            target=-1;
            for(int i=0;i<a.k;i++)if(!a.O(i)){target=i;break;}
        }
        if(target<0)return;
        int[] old=suspended;
        if(!active(old[0]) && (!a.h(old[0]) || old[2]==3)){
            installJournal(old,target);
            a.refreshJournal(false);
        }
        suspended=null;suspendUntil=0;
    }
    private static int slotFor(int row){
        int target=-1;
        for(int i=0;i<a.k;i++)if(!a.O(i)){target=i;break;}
        // hk and the quest-claim handler call VA(row,0,true) for these chapters.
        if(row==297 || row==298 || (row>=300 && row<=302)){
            if(!a.O(0))return 0;
            if(special(a.bD[0]) || suspended!=null) {
                // The native reward handler compacts the diary. Move its
                // first card to the free slot, keeping the guided chapter
                // at slot zero and preserving the originally displaced card.
                if(row==297 || target<0 || a.bE[0]<0)return -1;
                installJournal(journalState(0),target);
                return 0;
            }
            suspend(0,row<=298?9299:9304);
            return 0;
        }
        return target;
    }
    static boolean schedule() {
        GF3WatermillJournal.restoreHiddenIfFree();
        int next=due();
        // APK hk() triggers these rows on the farm, not in the ordinary
        // journal scheduler. Let automatic() perform the snapshot and
        // insertion so an empty slot cannot bypass the original transition.
        if(next>=0 && next!=297 && next!=298 && (next<300 || next>302))for(int i=0;i<a.k;i++)if(!a.O(i)){
            a.f(next,i,true);
            a.gf3Schedule();
            a.fE=i;
            return true;
        }
        return a.gf3Schedule();
    }
    private static void automatic(){
        if(a.C!=-1 || a.af!=-1 || a.F!=0 || a.bD==null || a.cb==null)return;
        restoreJournal();
        GF3WatermillJournal.tick();
        // Android 4.3.4 ci.uH and ci.pU announce a new card. Only the
        // diary tap accepts it. Returning from another menu is not a tap.
        for(int i=0;i<a.k;i++)if(guided(a.bD[i]))return;
        int next=due();
        if(next<0)return;
        int target=slotFor(next);
        if(target<0)return;
        a.f(next,target,true);
        int id=a.bD[target];
        if(guided(id))a.fE=target;
        if(id==9297)GF3FarmAudio.original(41);
    }

    private static void message(int text) {
        a.a(GF3HomeData.line(text),7,0);
        redrawMap=true;
    }

    // ci.nQ..nT reject all four diary buttons during the fight.
    static boolean busyDog(){
        if(a.F!=0 || step!=FIGHT)return false;
        message(12334);
        GF3FarmAudio.original(55);
        return true;
    }

    private static void reset() {
        if((step==WALK || step==FIGHT) && dog!=null)GF3Neighbor.finishFight(dog);
        step=0;
        fox=null;
        dog=null;
        effect=null;
        pressed=false;
        scrollFeed=false;
        showingChicken=false;
    }

    private static boolean threatened(f actor) {
        return actor.a(512) && !actor.a(4096) && (GF3Hive.isHive(actor) ||
               actor.q==54 && !GF3Dogs.dog(actor) && actor.J!=2073 && actor.J!=2074);
    }

    static boolean protectsProduction() {
        if(a.F!=0) return false;
        if(a.C!=-1)return true;
        // APK 4.3.4 ci.Ar, phases 1061..1065: resolve the predator already
        // on this farm. A queued encounter with no actor must still wait.
        int honey=GF3HoneyTutorial.phase();
        if(honey!=0)return honey>1064 || !GF3ThiefClock.deployed();
        if(a.placing!=null && (GF3Hive.isHive(a.placing) ||
                a.placing.q==50 && a.placing.y==28))return true;
        if(a.bD!=null && a.cb!=null) for(int i=0;i<a.bD.length;i++){
            int id=a.bD[i], status=a.cb[i];
            // An unread journal card may sit for days. Protect only the
            // actual collection lesson or the building placement above.
            if(status==2 && id==9304)return !GF3ThiefClock.deployed();
        }
        return false;
    }

    private static void deferRaid(boolean protectedHandoff) {
        if(GF3ThiefClock.row==0 || (!protectedHandoff && !protectsProduction()))return;
        if(fox!=null){
            fox.r=fox.A=fox.s=fox.B=0;
            if(fox.a(8))fox.l(8);
        }
        reset();resume=0;appeared=0;
        GF3ThiefClock.deferEncounter();
        long now=System.currentTimeMillis();
        if(f.heads!=null)for(int layer=0;layer<2 && layer<f.heads.length;layer++)
            for(f actor=f.heads[layer];actor!=null;actor=actor.next)resumeProduction(actor,now);
        showAlert();
    }

    private static boolean danger() {
        return a.F==0 && (GF3ThiefClock.row==0 || !protectsProduction()) && ((step>0 && step<=FIGHT) || (step>=OPEN_MILL && step<=GROWN));
    }

    private static boolean livestockOnFarm() {
        int[] tile=new int[2], world=new int[2];
        // Android layer 1 is the MIDP farm's actor layer 0.
        for(f animal=f.heads[0];animal!=null;animal=animal.next) {
            if(animal.q!=54 || !animal.a(512) || animal.a(4096) || GF3Dogs.dog(animal)
                    || animal.J==2073 || animal.J==2074 || animal==a.placing) continue;
            world[0]=animal.r;world[1]=animal.s;
            a.c(world,tile);
            int left=tile[0]-(animal.w>>1), top=tile[1]-(animal.x>>1);
            int right=left+animal.w-1, bottom=top+animal.x-1;
            if(a.owned(a.region(left+1,top+1)) && a.owned(a.region(right,top+1))
                && a.owned(a.region(left+1,bottom)) && a.owned(a.region(right,bottom))) return true;
        }
        return false;
    }

    static int thief() {
        return a.F==0 && (danger() || step==RETREAT) && fox!=null ? (fox.J==2074?2:1) : 0;
    }

    private static void showAlert() {
        if(a.controls==null || a.controls[1]==null) return;
        int index=96; // Original control 37, appended to the touch HUD.
        short[] alert=a.controls[1][index];
        int kind=(step>=READY && step<=RETREAT || step==FEED_PUPPY || step==GROWN) ? thief() : 0;
        if(kind==0) {
            if(alert[10]!=0) a.showControl(1,index,false);
        } else if(alert[10]==0 || alert[7]!=kind || alert[17]<0) {
            alert[7]=(short)kind;
            a.showControl(1,index,true);
        }
    }

    static void trained() {GF3ThiefClock.startDay();}

    private static long postpone(long start,long paused,long now) {
        if(start<=0) return start;
        return start+Math.max(0L,now-Math.max(start,paused));
    }

    private static void resumeProduction(f actor,long now) {
        long since=actor.gf3ScaredAt;
        if(since==0)return;
        if(GF3Hive.isHive(actor)) actor.treeStart=postpone(actor.treeStart,since,now);
        else if(actor.a(32)) actor.birth=postpone(actor.birth,since/1000,now/1000);
        else actor.feedStart=postpone(actor.feedStart,since,now);
        actor.gf3ScaredAt=0;
        actor.H();
        if(GF3Hive.isHive(actor)){if(actor.D==5)GF3Dogs.bubble(actor,12);}
        else if(actor.a(4))actor.j(4);
        else if(actor.a(16))actor.j(16);
        else if(actor.a(256))actor.j(256);
    }

    static int update(f actor) {
        // The stock switch follows the native animation tick. Its livestock AI
        // would replace the fox's retreat clip as soon as the clip finishes.
        if(a.F==0 && actor.q==54 && (actor.J==2073 || actor.J==2074)) {
            // The map contains both spawn markers from the start. Android's
            // animal update parks them at (0,0) until their own encounter.
            if(actor!=fox || step==0) {
                actor.r=actor.A=actor.s=actor.B=0;
                if(actor.a(8)) actor.l(8);
            }
            return 55;
        }
        if((a.F==0 && (step==WALK || step==FIGHT) && actor==dog) || GF3Neighbor.combatActor(actor))return 55;
        // Recover a dog saved by an earlier build with a detached combat
        // state. States 8/9 are owned by the encounter, not livestock AI.
        if(a.F==0 && GF3Dogs.dog(actor) && (actor.D==8 || actor.D==9))GF3Neighbor.finishFight(actor);
        if(actor.gf3ScaredAt!=0 || (danger() && threatened(actor))) {
            if(danger()) {
                if(actor.gf3ScaredAt==0){
                    actor.gf3ScaredAt=appeared>0?appeared:System.currentTimeMillis();
                    if(GF3Hive.isHive(actor))GF3Hive.stopTimer(actor);
                    GF3Dogs.bubble(actor,20);
                }
                return 55;
            }
            resumeProduction(actor,System.currentTimeMillis());
        }
        return GF3DogToys.tick(actor);
    }

    static boolean blockProducer(f actor) {
        if(!danger() || !threatened(actor))return false;
        if(step<WALK)message(GF3Hive.isHive(actor)?12413:12327);
        return true;
    }

    static boolean touchTree(f actor) {
        if(blockProducer(actor))return true;
        return actor.gf3OtherTreeTouch();
    }

    private static byte[] packJournal(byte[] main){
        if(suspended==null)return main;
        int n=main.length;
        byte[] out=new byte[n+40];System.arraycopy(main,0,out,0,n);
        for(int i=0;i<9;i++){
            int value=i==8?suspendUntil:suspended[i];
            for(int b=0;b<4;b++)out[n+4*i+b]=(byte)(value>>>(8*b));
        }
        out[n+36]='J';out[n+37]='R';out[n+38]='N';out[n+39]=1;
        return out;
    }
    private static byte[] unpackJournal(byte[] main){
        suspended=null;suspendUntil=0;
        if(main==null || main.length<40)return main;
        int n=main.length-40;
        if(main[n+36]!='J' || main[n+37]!='R' || main[n+38]!='N' || main[n+39]!=1)return main;
        int[] values=new int[8];
        for(int i=0;i<9;i++){
            int value=0;
            for(int b=0;b<4;b++)value|=(main[n+4*i+b]&255)<<(8*b);
            if(i==8)suspendUntil=value;else values[i]=value;
        }
        if(values[0]>=9000 && values[1]>=0 && values[1]<304 && values[2]>=1 && values[2]<=3 &&
                values[6]>=0 && values[6]<=7 && (suspendUntil==9299 || suspendUntil==9304))suspended=values;
        else suspendUntil=0;
        byte[] out=new byte[n];System.arraycopy(main,0,out,0,n);return out;
    }
    static void write(String name,byte[] main) throws IOException {
        main=GF3ThiefClock.save(packJournal(main));
        int phase=step==0?resume:step;
        if(phase==0) { GF3VisitPredators.write(name,main); return; }
        byte[] saved=new byte[main.length+13];
        System.arraycopy(main,0,saved,0,main.length);
        for(int i=0;i<8;i++) saved[main.length+i]=(byte)(appeared >>> (8*i));
        saved[main.length+8]=(byte)phase;
        saved[main.length+9]='F';saved[main.length+10]='O';saved[main.length+11]='X';saved[main.length+12]=1;
        GF3VisitPredators.write(name,saved);
    }

    static byte[] read(String name) throws IOException {
        byte[] saved=GF3VisitPredators.read(name);
        reset(); resume=0; appeared=0;pendingCard=-1;GF3WatermillJournal.reset();
        if(saved==null || saved.length<13) return unpackJournal(GF3ThiefClock.load(saved));
        int n=saved.length-13;
        if(saved[n+9]!='F' || saved[n+10]!='O' || saved[n+11]!='X' || saved[n+12]!=1)
            return unpackJournal(GF3ThiefClock.load(saved));
        resume=saved[n+8]&255;
        for(int i=0;i<8;i++) appeared|=(saved[n+i]&255L)<<(8*i);
        if(resume<1 || resume>PLACE_CHICKEN || appeared<=0) throw new IOException();
        byte[] main=new byte[n];
        System.arraycopy(saved,0,main,0,n);
        return unpackJournal(GF3ThiefClock.load(main));
    }

    private static void focus(f actor) {
        a.c.a(actor.r,actor.s,0);
        a.a(actor,0,-100);
        k.f();redrawFrames=3;
    }

    static void focusThief() {
        if(fox!=null && step==READY)focus(fox);
    }

    private static boolean hit(f actor) {
        k sprite=actor.a;
        if(sprite==null) return false;
        a.art[actor.E].a(bounds,sprite.animation(),sprite.frame(),0,0,sprite.flags);
        int px=g.ac-actor.u, py=g.ad-actor.v;
        return px>=bounds[0]*a.B/100 && px<=bounds[2]*a.B/100 &&
               py>=bounds[1]*a.B/100 && py<=bounds[3]*a.B/100;
    }

    private static boolean present(f actor){
        if(actor==null || actor.q!=54 || f.heads==null)return false;
        for(int layer=0;layer<2;layer++)
            for(f x=f.heads[layer];x!=null;x=x.next)if(x==actor)return true;
        return false;
    }
    static int markerState(){
        if(a.F!=0 || fox==null)return 0;
        return step==READY?1:(step==WALK || step==FIGHT || step==RETREAT)?2:0;
    }
    static int markerX(){return fox==null?-1000:fox.u;}
    static int markerY(){return fox==null?-1000:fox.v-100*a.B/100;}
    private static boolean placeThief(int row) {
        fox=GF3Neighbor.animal(row);
        boolean created=fox==null;
        if(created) fox=a.gf3CreateAnimal(0,row);
        if(fox==null || fox.a==null) return false;
        if(GF3ThiefClock.row!=0) {
            GF3ThiefClock.locate(fox);
        } else if(created || fox.r==0 || fox.s==0) {
            fox.r=GF3HomeData.HOME_X;
            fox.s=GF3HomeData.HOME_Y;
        }
        fox.A=fox.r;
        fox.B=fox.s;
        fox.l(512);
        fox.k(8);
        GF3Neighbor.hold(fox,0,-1);
        return true;
    }

    static boolean touch(f actor) {
        if(danger() && threatened(actor)) {if(step<WALK) message(12327);return true;}
        if(a.F==0 && actor==dog && (step==WALK || step==FIGHT))return true;
        if(a.F!=0 || a.a()!=17 || actor!=fox || step==0)
            return actor.gf3OtherTouch();
        if(step!=READY) return true;
        dog=ownedDog();
        if(dog==null || dog.a(32)) { message(964); return true; }
        if(GF3Dogs.happiness(dog)/3 < (fox.J==2074?3:2)) { message(979); return true; }
        GF3DogToys.closeForFight(dog);
        GF3Dogs.clearMood(dog);
        step=WALK;
        a.c();
        GF3Neighbor.approach(dog,fox);
        return true;
    }

    private static void pay() {
        int[] rates=GF3HomeData.dog(dog.J);
        int level=GF3Dogs.level(dog);
        int lower=GF3Doghouse.floor();
        int enemy=fox.J==2074?1:0;
        int cost=Math.min(rates[enemy],Math.max(0,GF3Dogs.happiness(dog)-lower));
        GF3Dogs.finishToy(dog,level>0?rates[2+enemy]+(level-1)*(1+enemy):0,-cost);
        if(level>0) {
            int xp=rates[4+enemy]+(GF3Dogs.level(dog)-1)*rates[6+enemy];
            f.a(47,2,new int[]{0,0,14}).a(dog.r,dog.s,37,1000,false,xp);
        }
        a.b(2999,1,43);
    }

    static void shopCategory(int category) {
        if(a.F==0 && (step==NEED_LIVESTOCK || step==PLACE_CHICKEN)) {
            step=PLACE_CHICKEN;
            a.r(0,0);
            a.Q[0]=0;a.R[0]=0;
            a.u(1);
            showingChicken=true;
        } else if(a.F==0 && step>=ALERT && step<=NEED_DOG && ownedDog()==null) {
            a.r(0,5);
            // Android's phase 1009 waives the first card's cost. Opening
            // the ordinary pet market later still reads its full price.
            if(a.M[0]==69) {a.Q[0]=0; a.R[0]=0;}
        } else a.ad(category);
    }

    static boolean shop(int event) {
        boolean handled=a.gf3HomeShop(event);
        if(event==5) showingChicken=false;
        if(event==2 && a.F==0 && a.a()==7) {
            if(!showingChicken && (step==NEED_LIVESTOCK || step==PLACE_CHICKEN)) shopCategory(0);
            else if(step==ALERT) {step=ADOPT; message(956);}
            else if(step==ADOPT) {step=NEED_DOG; message(957);}
        }
        return handled;
    }

    static boolean millLesson(int recipe) {
        if(recipe!=6 || a.F!=0 || step!=COOKING || a.c(6)>0 || slot()<0)return false;
        if(a.millRecipes!=null)for(int queued:a.millRecipes)if(queued==6506)return false;
        return true;
    }

    static int millAvailability(int tab,int product) {
        // Android cg.BB presents exactly the required counts without adding
        // the demo ingredients to the barn. Only the normal queue is saved.
        if(tab==0 && a.millRecipe==6506 && millLesson(6)){
            if(product==28)return 1;
            if(product==6)return 3;
        }
        return a.millStock(tab,product);
    }

    static void drawMillRecipe(int panel) {
        a.F(panel);
        if(a.millRecipe!=6506 || !millLesson(6))return;
        // Android phase 1015 draws the original blue arrow (panel 6, row 35)
        // to the left of the MAKE control while the demonstrated recipe is open.
        short[] arrow=a.controls[6][35],button=a.controls[6][26];
        short x=arrow[2],y=arrow[3],visible=arrow[10];
        try{
            // The sprite has a nonzero origin. Align its drawn bounds, not
            // the control origin, to the observed button edge.
            arrow[2]=(short)(button[2]+18);arrow[3]=(short)(button[3]+21);arrow[10]=1;
            a.a(6,arrow,0,0,35);
        }finally{arrow[2]=x;arrow[3]=y;arrow[10]=visible;}
    }

    static boolean mill(int event) {
        if(GF3Watermill.recipeOpen())return GF3Watermill.recipeScreen(event);
        boolean handled=a.gf3HomeMill(event);
        if(event==1 && step==OPEN_MILL && a.F==0) {
            a.t(true);
            scrollFeed=true;
            step=COOKING;
        }
        if(event==2 && scrollFeed && a.dr==0 && a.scroll[1]!=null) {
            if(a.dp==0) a.av(1);
            int[] bar=a.scroll[1];
            bar[8]=Math.min(0,g.K-bar[4]-bar[6]);
            a.J(1);scrollFeed=false;
        }
        return handled;
    }

    private static void feedPrompt() {
        dog=ownedDog();
        if(dog==null) return;
        if(!dog.a(32)) {step=GROWN;message(12331);return;}
        dog.k(4);
        focus(dog);
        a.a(g.a(GF3HomeData.line(965),"%s",GF3PetNames.name(dog)),7,0);
        redrawMap=true;
        step=FEED_PUPPY;
    }

    private static f millPressed;
    private static int millPressX,millPressY;
    private static final int[] millBounds=new int[4];

    private static boolean overHud(int x,int y) {
        if(a.hits!=null)for(int i=0;i<a.hits.length;i++) {
            int[] control=a.hits[i];
            if(control!=null && control[5]>0 && control[2]>0 && control[3]>0 &&
                    x>=control[0] && x<control[0]+control[2] &&
                    y>=control[1] && y<control[1]+control[3])return true;
        }
        return false;
    }

    private static boolean overWatermill(f mill,int x,int y) {
        if(GF3Watermill.hitNewMill(mill,x,y))return true;
        if(mill.q!=50 || !(mill.y==27 && mill.E==184 || mill.y==15 && GF3Watermill.mailboxReady()) || mill.F<0 || mill.E<0 ||
                a.art==null || mill.E>=a.art.length || a.art[mill.E]==null)return false;
        a.art[mill.E].a(mill.F,0,millBounds,0);
        int dx=x-mill.u,dy=y-mill.v,zoom=a.B;
        return millBounds[2]>0 && millBounds[3]>0 &&
            dx>=millBounds[0]*zoom/100 && dx<(millBounds[0]+millBounds[2])*zoom/100 &&
            dy>=millBounds[1]*zoom/100 && dy<(millBounds[1]+millBounds[3])*zoom/100;
    }

    // Match the drawn scenery, not the legacy selectable/buildable flag.
    // Observe the press without swallowing it so a drag still pans normally.
    private static boolean watermillInput() {
        if(a.F!=0 || a.a()!=17 || a.af!=-1 || a.placing!=null ||
                !GF3KitchenQueue.watermillAvailable()) {
            millPressed=null;
            return false;
        }
        int x=g.ac,y=g.ad;
        if(g.ab==1) {
            millPressed=null;
            if(!overHud(x,y) && f.heads!=null)for(f m=f.heads[0];m!=null;m=m.next)
                if(overWatermill(m,x,y)){millPressed=m;millPressX=x;millPressY=y;break;}
        } else if(millPressed!=null) {
            if(Math.abs(x-millPressX)>12 || Math.abs(y-millPressY)>12)millPressed=null;
            if(g.ab==2) {
                f m=millPressed;millPressed=null;
                if(m!=null && !overHud(x,y) && overWatermill(m,x,y))
                    return m.y==15?GF3Watermill.mailbox():GF3KitchenQueue.openBuilding(27);
            }
        }
        return false;
    }

    static boolean watermillPointer(int rawX,int rawY,int phase) {
        int x=rawY,y=479-rawX;
        boolean enabled=phase>=0 && a.F==0 && a.C==-1 && a.af==-1 && a.placing==null
                && GF3KitchenQueue.watermillAvailable() && !overHud(x,y);
        return GF3Watermill.worldPointer(x,y,phase,enabled);
    }

    static boolean farm(int event) {
        if(event==2 && a.a()==17) {
            GF3Watermill.farmTick();
            if(!GF3Watermill.hasPanel() && a.af==-1 && a.placing==null &&
                    watermillInput())return true;
        }
        if(event==2 || event==3) showAlert();
        if(event==3 && markerState()==1 && a.controls!=null && a.controls[1]!=null && a.controls[1][9][10]==0)a.a(fox,0,-100);
        if(event==3 && redrawFrames>0 && a.F==0) {
            a.redrawObjects=true;
            redrawFrames--;
        }
        // The home screen's livestock selection skips unowned animals.
        // Use the animator's current frame bounds, including flips and zoom.
        if(event==2 && a.F==0)deferRaid(false);
        f target=step==READY?fox:step==FEED_PUPPY || step==COOKING?dog:null;
        if(event==2 && a.F==0 && target!=null && g.ab!=0) {
            boolean inside=hit(target);
            if(g.ab==1) pressed=inside;
            if(pressed) {
                if(g.ab==2) {
                    pressed=false;
                    if(inside) {
                        if(step==COOKING && a.c(6)==0) {step=OPEN_MILL; a.a(27);}
                        else touch(target);
                    }
                }
                return true;
            }
        }
        if(target==null) pressed=false;
        if(event==2 && a.F==0 && pressed) return true;
        boolean handled;
        // Returning from this informational popup isn't a tutorial step.
        // Suppress only the native farm-entry cinematic for this transition;
        // restore the exact saved marker before the next game tick.
        if(event==1 && GF3KitchenQueue.resumeWatermill()) {
            int savedStage=a.C;
            a.C=-1;
            try {handled=a.gf3OwnFarm(event);}
            finally {a.C=savedStage;}
        } else handled=a.gf3OwnFarm(event);
        if(event==3 && a.F==0) {
            GF3Watermill.drawFarm();
            GF3MarketFront.drawPetRibbon();
        }
        // The dialogue renders with its own clip. A camera jump made while
        // opening it can leave the circular tile cache only partially drawn.
        // Event 1 resumes the farm and restores its full viewport.
        if(event==1 && redrawMap && a.F==0 && a.a()==17) {
            k.f();
            redrawFrames=3;
            redrawMap=false;
        }
        if(event!=2 || a.F!=0 || a.a()!=17 || a.af!=-1 || a.c==null) return handled;
        if(GF3PetLevel.open())return handled;
        automatic();
        deferRaid(false);
        if(a.a()!=17 || a.af!=-1)return handled;
        if(a.C==-1){
            GF3Neighbor.guideFarm();
            if(a.a()!=17 || a.af!=-1)return handled;
        }
        int adoption=slot();
        boolean chapter=adoption>=0;
        // A dog acquired before the diary tap did not emit a purchase while
        // this card was active. Credit only its adoption goal, once, without
        // replaying a purchase against other quests or a pending placement.
        if(chapter && !a.done1[adoption]){
            f resident=ownedDog();
            if(resident!=null && resident!=a.placing && !GF3PetNames.naming(resident))
                a.u(adoption,0);
        }
        // The toy lesson skips the shop if a kennel is already installed.
        // Its first objective must follow that same branch on older saves.
        if(!chapter)for(int i=0;i<a.k;i++){
            if(a.bD[i]==9299 && a.cb[i]==2 && !a.done1[i] && GF3Doghouse.placed(null)!=null){
                a.u(i,0);
                break;
            }
        }
        if(!chapter && !GF3ThiefClock.ready()) {
            if(step!=0 || resume!=0) {reset();resume=0;appeared=0;}
            return handled;
        }
        int row=GF3ThiefClock.row==0?73:GF3ThiefClock.row;
        if(chapter && (step==NEED_LIVESTOCK || step==PLACE_CHICKEN)) {
            if(!livestockOnFarm()) {
                if(a.placing==null) {step=PLACE_CHICKEN;a.d(0,1,true);}
                return handled;
            }
            step=0;
        }
        if(step>0 && step<REWARD && step!=NEED_LIVESTOCK && step!=PLACE_CHICKEN && !present(fox)) {resume=step;reset();}
        // A saved or interrupted approach is retriable, not a permanent hunter state.
        if((step==WALK || step==FIGHT) && (!present(dog) || dog.a==null)){
            if(dog!=null)GF3Neighbor.finishFight(dog);
            dog=null;effect=null;step=READY;
        }
        if(step==0) {
            if(chapter && (resume==0 || resume==NEED_LIVESTOCK || resume==PLACE_CHICKEN) && !livestockOnFarm()) {
                if(appeared==0) appeared=System.currentTimeMillis();
                step=NEED_LIVESTOCK;resume=0;
                a.a(GF3HomeData.line(12320),GF3HomeData.line(12321),15,0);
                redrawMap=true;
                return handled;
            }
            if(resume==NEED_LIVESTOCK || resume==PLACE_CHICKEN) resume=0;
            if(!placeThief(row)) return handled;
            if(resume==0) {
                GF3FarmAudio.predatorArrival(fox.J);
                GF3FarmAudio.original(62);
            }
            if(appeared==0) appeared=System.currentTimeMillis();
            focus(fox);
            int previous=resume; resume=0;
            if(!chapter && previous>=RETREAT) {
                fox.r=fox.A=fox.s=fox.B=0;
                fox.l(8);
                reset();appeared=0;GF3ThiefClock.clearEncounter();
            } else if(!chapter) step=READY;
            else if(previous>=OPEN_MILL) {
                dog=ownedDog();
                step=dog==null?NEED_DOG:previous;
                if(step==GROWN) message(12331);
                if(step==FEED_PUPPY) feedPrompt();
            } else if(previous>=RETREAT) {
                fox.r=fox.A=fox.s=fox.B=0;
                fox.l(8);
                step=previous==REMINDER?REMINDER:REWARD;
                message(step==REMINDER?975:958);
            } else if(previous>=FEED) step=FEED;
            else if(previous>=ADOPT) step=NEED_DOG;
            else {message(955);step=ALERT;}
        } else if(step==ALERT) {
            if(ownedDog()==null) a.d(0,1,true);
            else {message(956);step=ADOPT;}
        } else if(step==ADOPT) {
            message(957);
            step=NEED_DOG;
        } else if(step==NEED_DOG) {
            dog=ownedDog();
            if(dog!=null && (dog==a.placing || GF3PetNames.naming(dog))) return handled;
            if(dog!=null && dog.a(32)) {
                focus(dog);
                message(964);
                step=OPEN_MILL;
            } else if(dog!=null) step=FEED;
        } else if(step==OPEN_MILL) {
            if(a.c(6)>0) feedPrompt();
            else a.a(27);
        } else if(step==COOKING) {
            if(a.c(6)>0) feedPrompt();
        } else if(step==FEED_PUPPY) {
            if(dog!=null && !dog.a(32)) {step=GROWN;message(12331);}
        } else if(step==FEED || step==GROWN) {
            dog=ownedDog();
            if(dog!=null && !dog.a(32)) {
                focus(fox);
                message(959);
                step=READY;
            }
        } else if(step==WALK) {
            if(GF3Neighbor.advance(dog,fox)) {
                effect=GF3Neighbor.startFight(dog,fox);
                step=FIGHT;
            }
        } else if(step==FIGHT && GF3Neighbor.advanceFight(dog,effect)) {
            effect=null;
            GF3Neighbor.finishFight(dog);
            GF3FarmAudio.original(76);
            pay();
            step=RETREAT;
        }
        if(step==RETREAT) {
            fox.r=fox.A=fox.s=fox.B=0;
            if(fox.a(8))fox.l(8);
            a.c();k.f();redrawFrames=3;
            if(chapter) {message(958);step=REWARD;}
            else {reset();appeared=0;GF3ThiefClock.clearEncounter();}
        } else if(step==REWARD) {
            message(975);
            step=REMINDER;
        } else if(step==REMINDER) {
            a.b(2998,1,45);
            reset();
            appeared=0;
        }
        return handled;
    }
}
