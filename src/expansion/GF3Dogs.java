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
    static void clearMood(f x){
        if(x.gf3PetPrompt!=0){
            // A native hunger/care bubble may have replaced the toy cloud.
            if(!x.a(4) && !x.a(256))x.H();
            x.gf3PetPrompt=0;
            if(x.D==0 && x.a!=null)x.i(0);
        }
    }
    static void refreshMood(f x){
        if(!dog(x) || puppy(x) || !x.a(512) || x.a(4096) || x.a==null || a.F!=0)return;
        boolean wants=happiness(x)<=5 && !x.a(4) && !x.a(256) && pending(x)==0;
        if(!wants){clearMood(x);return;}
        if(x.D!=0 && x.D!=1)return;
        if(x.gf3PetPrompt==0){bubble(x,21);x.gf3PetPrompt=21;}
        // APK s1.t0 selects clip 24 for a tired adult with the toy flag.

    }
    static void state(f x,int state){
        if(state!=0 || !dog(x) || x.a==null)return;
        int roll=g.c(1,100);
        int clip=puppy(x)?(roll<70?5:7):roll<40?0:roll<60?2:roll<80?22:23;
        if(!puppy(x) && x.a(131072) && x.gf3PetPrompt!=0 && roll>=20)clip=24;
        x.a.b(clip,clip==22 || clip==23?g.c(1,3):g.c(1,5));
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
        if (dog(x) && x.a(4)) {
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

    static void finishedEating(f x, int next) {
        if (dog(x)) {
            int oldLevel=level(x);
            int exp = Math.min(50000, xp(x) + 10);
            int happy = happiness(x);
            if (puppy(x)) x.gf3Mature();
            int currentLevel = 0;
            while (currentLevel < LEVEL_XP.length && exp >= LEVEL_XP[currentLevel]) currentLevel++;
            setStats(x,exp,happy,currentLevel);
            x.gf3PetPrompt=0;
            normalize(x);
            rewardLevel(x,oldLevel,currentLevel);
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
