/** Offline canine feeding and growth from Android's actor/animal state machine. */
final class GF3Dogs {
    private GF3Dogs() {}
    private static final int[] LEVEL_XP = {10,27,100,1000,5000,10000,15000,20000,30000,50000};
    private static final int[] LEVEL_BILLS = {1,3,7,10,20,35,65,90,150,300};
    private static final long TAG = 0x4746334400000000L;
    static int nextXp(int current) {return LEVEL_XP[current];}
    static int nextBills(int current) {return LEVEL_BILLS[current];}

    static boolean dog(f x) {
        return x.q == 54 && (x.J >= 2068 && x.J <= 2072 || x.J == 2075);
    }

    private static boolean puppy(f x) {
        return dog(x) && x.a(32);
    }

    static void bubble(f x,int frame){
        x.H();
        f prompt=f.a(33,0,new int[]{x.r,x.s,150,10,frame,-63,-117,0,1});
        x.gf3Link(prompt);
    }
    private static final int HUNGER=4, TIRED=131072, MOOD_CLOUD=21, DOG_FOOD_CLOUD=19;

    static void clearMood(f x){
        if(x.a(TIRED))x.l(TIRED);
        if(x.gf3PetPrompt==MOOD_CLOUD){
            // Never erase hunger or care prompts when removing a mood prompt.
            if(!x.a(HUNGER) && !x.a(256))x.H();
            x.gf3PetPrompt=0;
        }
    }

    static void refreshMood(f x){
        if(!dog(x) || !x.a(512) || x.a(4096) || x.a==null || a.F!=0)return;
        if(x.D!=0 && x.D!=1)return;
        // Android s1.L0 requests flag 131072 when stamina is five or less;
        // s1.t0 reads the flag to select the original idle clip 24.
        boolean tired=!puppy(x) && happiness(x)<=5 && pending(x)==0;
        boolean changed=tired!=x.a(TIRED);
        if(tired){x.k(TIRED);x.gf3PetRoam=false;}
        else clearMood(x);
        if(tired && !x.a(HUNGER) && !x.a(256) && x.gf3PetPrompt!=MOOD_CLOUD){
            bubble(x,MOOD_CLOUD);x.gf3PetPrompt=MOOD_CLOUD;
        }
        // A loaded or interrupted feeding pose must not leave the bowl/kibble
        // from the chew animation on an idle dog.
        int clip=x.a.clip();
        if(x.D==0 && (changed || clip==1 || clip==6 || tired && clip!=24))
            x.i(0);
    }

    static void prompt(f x,int flag){
        if(dog(x) && flag==HUNGER) {
            if(a.F!=0)return;
            // Original s1.X1(4) switches to frame 19 for a dog.
            x.k(HUNGER);
            x.gf3PetPrompt=0;
            bubble(x,DOG_FOOD_CLOUD);
        } else if(!dog(x) || flag!=16) {
            x.gf3NativePrompt(flag);
        }
    }

    static void state(f x,int state){
        if(state!=0 || !dog(x) || x.a==null)return;
        int roll=g.c(0,100);
        x.gf3PetRoam=!puppy(x) && !x.a(TIRED) && roll<20;
        int clip=puppy(x)?(roll<70?5:7):roll<40?0:roll<60?2:roll<80?22:23;
        if(!puppy(x) && x.a(TIRED))clip=24;
        x.a.b(clip,clip==22 || clip==23?g.c(1,3):g.c(1,5));
    }
    static boolean idleReady(f x){
        // Android dispatches the queued walk on the next idle tick, before
        // looking for the current animation to finish and rolling again.
        if(dog(x) && x.gf3PetRoam && a.F==0 && a.C==-1 && a.currentScreen()==17
                && x.a(512) && !x.a(4096) && pending(x)==0) {
            x.gf3PetRoam=false;
            int[] point={x.r,x.s}, cell=new int[2];
            a.c(point,cell);
            // Android cf.kJ / s1.A0 retry a blocked candidate up to 50 times.
            for(int trial=0;trial<=50;trial++) {
                int cx=cell[0]+g.c(-4,4),cy=cell[1]+g.c(-4,4);
                if(cx==cell[0] && cy==cell[1] || GF3Enclosures.roamBlocked(x,cx,cy))continue;
                cell[0]=cx;cell[1]=cy;
                a.d(cell,point);
                x.i(point[0],point[1]);
                return false;
            }
            x.i(0);
            return false;
        }
        return x.a.finished();
    }
    static int idleMotion(f x){
        if(!dog(x))return g.c(0,100);
        // The original adult gets a queued walk on 0–19 and does not also
        // take the native livestock branch. A queued adult's walk is consumed
        // by idleReady; this gate handles eligibility if the scene changed.
        boolean move=x.gf3PetRoam;
        x.gf3PetRoam=false;
        return move?50:0;
    }
    static void normalize(f x){
        if(!dog(x))return;
        if(x.a(16)){x.l(16);x.H();if(x.D==2)x.i(0);}
    }
    static boolean touch(f x) {
        normalize(x);
        if (puppy(x) && x.a(4) && x.f == 0) x.f = 1;
        return x.gf3AnimalTouch();
    }

    static void care(f x) {
        if (dog(x) && x.a(HUNGER)) {
            // The player walks to the animal after checking food on tap.
            // Recheck on arrival: the stock handler ignores failed debits
            // and would still start the chew animation with no food left.
            if(a.F==0 && a.stock(x.feedType)<x.f){a.c(56);return;}
            // The stock livestock handler increments its milestone counter when
            // feeding. Puppies use this interaction to mature after eating.
            int goal = x.c, count = x.d;
            x.c = Integer.MAX_VALUE;
            try{x.gf3NativeCare();}finally{x.c=goal;x.d=count;}
            normalize(x);
        } else {
            x.gf3NativeCare();
        }
    }

    static void age(f x) {
        if (!puppy(x)) x.gf3Mature();
    }

    static int growthEvent(int id, int quantity, int action) {
        if (id == 2069 || id == 2071) return 0;
        return a.b(id,quantity,action);
    }

    // The original serializes e:J as the birth timestamp while the puppy
    // flag is set. Adult dogs never use the juvenile timer. Keeping the
    // packed stats here follows the same individual through moves and saves.
    private static boolean stored(f x) {
        return !puppy(x) && (x.e & 0xfffffff800000000L) == (TAG & 0xfffffff800000000L);
    }

    static int xp(f x) {
        if (stored(x)) return (int)(x.e & 65535L);
        return (x.J == 2068 || x.J == 2075) ? 10 : (x.J == 2069 || x.J == 2071 ? 1 : 0);
    }

    static int happiness(f x) {
        if (stored(x)) return (int)((x.e >>> 16) & 255);
        return x.J == 2068 || x.J == 2075 ? 9 : 6;
    }

    static int level(f x) {
        if (stored(x)) return Math.min(10,(int)((x.e >>> 24) & 255));
        return x.J==2068 || x.J==2075?1:0;
    }

    static void floor(f pet,int floor) {
        if(!puppy(pet) && happiness(pet)<floor)
            setStats(pet,xp(pet),floor,level(pet));
    }

    private static void setStats(f x, int exp, int happy, int level) {
        x.e = TAG | ((long)level << 24) | ((long)happy << 16) | (long)exp;
    }

    private static void rewardLevel(f pet,int before,int after) {
        if(after<=before || before<0 || before>=LEVEL_BILLS.length || a.F!=0)return;
        GF3FarmAudio.original(11);
        f.a(47,2,new int[]{0,0,14}).a(pet.r-50,pet.s-20,6,1000,false,LEVEL_BILLS[before]);
    }

    static int pending(f x) {
        return stored(x) ? (int)((x.e >>> 32) & 7L) ^ 4 : 0;
    }

    static void beginToy(f x, int toy) {
        setStats(x,xp(x),happiness(x),level(x));
        x.e ^= (long)(toy+1) << 32;
    }

    static void cancelToy(f x){setStats(x,xp(x),happiness(x),level(x));}
    static void finishToy(f x, int expAdded, int moodAdded) {
        int oldLevel=level(x);
        int total = Math.min(50000, xp(x) + expAdded);
        int moodMax = x.J == 2068 ? 18 : x.J == 2070 ? 9 : x.J == 2072 ? 12 : 21;
        int newLevel = 0;
        while (newLevel < LEVEL_XP.length && total >= LEVEL_XP[newLevel]) newLevel++;
        setStats(x,total,Math.max(0,Math.min(moodMax,happiness(x)+moodAdded)),newLevel);
        rewardLevel(x,oldLevel,newLevel);
    }

    static int groundFeedFrame(f x) {
        // The livestock renderer assumes every clip 2/7 uses the grain pile.
        // Dogs reuse those clips for idle actions while no meal is in progress.
        int clip=x.a.clip();
        // Android 4.2.1 cf.kI uses frame 75 for pet meals, not frame 34.
        if(dog(x))return x.D==3 && (clip==1 || clip==6)?75:-1;
        return clip==1 || clip==6 || clip==2 || clip==7?34:-1;
    }

    static void finishedEating(f x, int next) {
        if (dog(x)) {
            int oldLevel=level(x);
            int exp = Math.min(50000, xp(x) + 10);
            int happy = happiness(x);
            if (puppy(x)) x.gf3Mature();
            int currentLevel = 0;
            while (currentLevel < LEVEL_XP.length && exp >= LEVEL_XP[currentLevel]) currentLevel++;
            setStats(x,exp,happy,currentLevel);
            x.H();
            x.gf3PetPrompt=0;
            normalize(x);
            rewardLevel(x,oldLevel,currentLevel);
            // APK cg.c: level 1 uses its floating reward; level 2+ opens the modal.
            if(currentLevel>1 && currentLevel>oldLevel && a.F==0)
                GF3PetLevel.queue(x,currentLevel,LEVEL_BILLS[oldLevel]);
        }
        x.i(next);
    }

    static void finishedCleaning(f x, int next) {
        if (dog(x) && !puppy(x)) {
            int limit = x.J == 2068 ? 18 : x.J == 2070 ? 9 : x.J == 2072 ? 12 : 21;
            setStats(x,xp(x),Math.min(limit,happiness(x)+1),level(x));
        }
        x.i(next);
    }

    static void productionDue(f x, int flag) {
        if (dog(x)) {
            x.r();
            if(x.a(16))x.l(16);
            x.H();
            // The feeding timer has elapsed, not a product timer.
            x.j(4);
            x.i(0);
        } else {
            x.j(flag);
        }
    }
}
