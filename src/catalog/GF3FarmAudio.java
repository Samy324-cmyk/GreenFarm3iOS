/** Play the 4.4.4 farm music and ambience alongside the native MIDP effects. */
final class GF3FarmAudio {
    private static final int MUSIC=1,AMBIENCE=2,FARM_LOOP=25,FIRST_EFFECT=3,LAST_EFFECT=7,WILDLIFE=8,FEEDING=9,THREATS=10,PICKUP=11,FLYOVER=12,DISTANT_WOLF=13,BRIGHT_HOWL=14,MILL_LOOP=15,MILL_ACTION=16;
    // Keep the pickup tail independent from the ready bell and the wheel.
    private static final int MILL_REWARD=17;
    private static boolean millGrinding,millAction,millReward;
    private static int musicCue=-1;
    private static long millRetryAt;
    private static final long HOWL_INTERVAL=14400L, HOWL_FIRST=2000L;
    private static final long BRIGHT_INTERVAL=7200L, BRIGHT_FIRST=5500L;
    private static final int[] tracks=new int[9];
    private static long musicStarted,ambientRequested;
    private static int next,previous=-1,effectChannel=FIRST_EFFECT;
    private static boolean ambient,howlLive,brightLive;
    private static long nextHowl,nextBright;
    // Slot 22 is the actual five-duck flock (world actor 34, row 2).
    // Slot 30 belongs to a jumping fish, and 26..29 to fireworks.
    private static final int[] farmCues={22,30,121,123,137,46,38};
    private static final int[] flockPoint=new int[2],flockScreen=new int[2];
    private static int warmCursor;
    private static long warmAt;
    private static final long[] lastCue=new long[163];
    private static final long[] reservedUntil=new long[MILL_REWARD+1];

    private static void loadSlot(int cue) {
        if(!k.loaded(cue)) {
            a.e(cue,0);
            a.loadSound(cue);
        }
    }
    private static void load(int cue,int alternate) {
        if(k.loaded(cue) && (alternate<0 || k.loaded(alternate))) return;
        // k now reads each recording from a private stream, so the active
        // menu/terrain pack is never closed or rewound by an audio request.
        loadSlot(cue);
        if(alternate>=0) loadSlot(alternate);
    }

    private static void queue(int channel,int cue,boolean repeat) {
        load(cue,-1);
        if(k.loaded(cue)) k.a(channel,cue,repeat?0:1,a.at,0);
    }

    static void original(int source) {
        int cue=GF3AudioIds.slots[source];
        if(source<14 || source==62 || source==63) {
            music(cue,false);
        } else if(source==24) {
            if(a.R && a.S) queue(AMBIENCE,cue,true);
        } else effect(cue);
    }

    static void plainDialogue() {original(57);}

    // Android 4.3.4 ci.nQ..nT confirm the card tap before building its
    // panel. Only nQ also checks HN for the special first-row theme.
    static void journalCard() {
        original(60);
        int id=a.fE>=0 && a.bD!=null && a.fE<a.bD.length?a.bD[a.fE]:-1;
        a.hc();
        // The watermill may be projected into any of the four rows.
        // Layout refreshes never call this tap-only hook.
        if(id==9310 || id==9314)watermillTheme(false);
        else if(id==9315)watermillTheme(true);
    }

    static void firstJournalCard() {
        journalCard();
        if(a.bE[0]==297 || a.bE[0]==302)original(63);
    }

    static void toggleEffects() {
        // Android Yk leaves the music playing and acknowledges enabling SFX.
        a.S=!a.S;
        if(a.S)original(60);
    }

    private static void farmEffect(int channel,int cue) {
        if(!a.R || !a.S || a.W)return;
        long now=System.currentTimeMillis();
        if(now<reservedUntil[channel])return;
        loadSlot(cue);
        if(!k.loaded(cue))return;
        reservedUntil[channel]=now+180L;
        k.a(channel,cue,1,a.at,2);
    }
    static void wildlife(int cue) {
        if(cue>=26 && cue<=30)farmEffect(WILDLIFE,cue);
        else effect(cue);
    }
    // Android cf.kW waits until the flock's center enters the screen,
    // then plays source 21 once. The actor clears its latch on a new pass.
    static boolean flyoverVisible(f actor) {
        if(actor.y!=2 || actor.E!=157 || (a.a()!=17 && a.a()!=36))return false;
        flockPoint[0]=actor.r;flockPoint[1]=actor.s;
        a.b(flockPoint,flockScreen);
        return flockScreen[0]>5 && flockScreen[0]<g.K-5 &&
               flockScreen[1]>5 && flockScreen[1]<g.L-5;
    }
    static void flyover() {
        farmEffect(FLYOVER,22);
    }
    // Android cf.kF plays a species-specific call when the predator
    // emerges, independently of the arrival music (62). Reserve it so
    // neither the flock nor the livestock can suppress it.
    static void predatorArrival(int species) {
        if(species==2073 || species==2074) {
            stopAmbientCalls();
            nextHowl=System.currentTimeMillis()+HOWL_INTERVAL;
            nextBright=nextHowl+BRIGHT_FIRST-HOWL_FIRST;
            farmEffect(THREATS,GF3AudioIds.slots[species==2074?71:69]);
        }
    }
    private static void stopAmbientCalls() {
        if(howlLive) {
            k.a(DISTANT_WOLF,true);
            howlLive=false;
        }
        if(brightLive) {
            k.a(BRIGHT_HOWL,true);
            brightLive=false;
        }
    }

    private static boolean startAmbientCall(int channel,int cue) {
        loadSlot(cue);
        if(!k.loaded(cue))return false;
        k.a(channel,cue,1,a.at,2);
        return true;
    }

    private static void updateAmbientCalls(long now) {
        if(!a.S || a.W || a.a()!=17 || a.F!=0 || a.f()<3) {
            stopAmbientCalls();
            nextHowl=0L;nextBright=0L;
            return;
        }
        if(nextHowl==0L)nextHowl=now+HOWL_FIRST;
        if(nextBright==0L)nextBright=now+BRIGHT_FIRST;
        if(k.playing(THREATS))return;
        if(now>=nextHowl) {
            howlLive=startAmbientCall(DISTANT_WOLF,GF3AudioIds.distantWolf);
            nextHowl=now+(howlLive?HOWL_INTERVAL:1000L);
        }
        if(now>=nextBright) {
            brightLive=startAmbientCall(BRIGHT_HOWL,GF3AudioIds.brightHowl);
            nextBright=now+(brightLive?BRIGHT_INTERVAL:1000L);
        }
    }

    // Pond reward ripple (APK 45) and the final treasure reveal (APK 37).
    // Only these verified event sites use this voice, not shared cue IDs.
    static void treasure(int cue) {
        farmEffect(PICKUP,cue);
    }
    // Physical items (59) and collection pieces (60) land with APK cue 37.
    // Use the reward voice; XP, coins and other ordinary payout markers
    // retain their original effect scheduling and never steal that voice.
    static void harvestReward(f actor) {
        if(actor.X==59 || actor.X==60)farmEffect(PICKUP,38);
        else effect(38);
    }

    private static boolean millSoundAllowed() {return a.R && a.S && !a.W;}

    static void watermillTheme(boolean shortVersion) {
        if(!a.R || !a.T || a.F!=0 || a.C!=-1)return;
        int theme=shortVersion?GF3AudioIds.millReprise:GF3AudioIds.millTheme;
        long now=System.currentTimeMillis();
        // Only the random farm playlist can give way to a lesson. Never
        // interrupt a dog, honey or predator cue, or restart on each panel.
        if(k.playing(MUSIC) || now-musicStarted<250L) {
            if(musicCue<1 || musicCue>9)return;
            loadSlot(theme);
            if(!k.loaded(theme))return;
            k.a(MUSIC,true);
        }
        queue(MUSIC,theme,false);
        if(k.loaded(theme)){musicCue=theme;musicStarted=now;}
    }

    static void watermillLetter() {watermillAction(GF3AudioIds.millLetter,false);}
    static void watermillFind(boolean part) {
        watermillAction(part?GF3AudioIds.millPart:GF3AudioIds.millJunk,part);
    }
    static void watermillBuild(boolean restored) {
        watermillAction(restored?GF3AudioIds.millRestored:GF3AudioIds.millBuild,restored);
    }
    static void watermillDelivered() {watermillAction(GF3AudioIds.millDeliver,true);}

    static void watermillStart() {watermillUpdate(true,true);}

    static void watermillUpdate(boolean inside,boolean working) {
        if(!inside || !millSoundAllowed()) {
            watermillClose();
            return;
        }
        if(!working) {
            stopMillGrinding();
            return;
        }
        long now=System.currentTimeMillis();
        if(now<millRetryAt || (millGrinding && k.playing(MILL_LOOP)))return;
        queue(MILL_LOOP,GF3AudioIds.millGrind,true);
        millGrinding=k.loaded(GF3AudioIds.millGrind);
        // Safeguard providers that accept or realize a queue asynchronously.
        millRetryAt=now+250L;
    }

    private static void stopMillGrinding() {
        if(millGrinding) {
            GF3AudioDevice.disarm(MILL_LOOP);
            k.a(MILL_LOOP,true);
        }
        millGrinding=false;
        millRetryAt=0L;
    }

    private static void watermillAction(int cue,boolean reward) {
        if(!millSoundAllowed())return;
        loadSlot(cue);
        if(!k.loaded(cue))return;
        // Ready and collect are separate actions even if tapped in one beat.
        k.a(reward?MILL_REWARD:MILL_ACTION,cue,1,a.at,2);
        if(reward)millReward=true;
        else millAction=true;
    }

    static void watermillReady() {
        stopMillGrinding();
        watermillAction(GF3AudioIds.millReady,false);
    }

    static void watermillCollect() {
        stopMillGrinding();
        watermillAction(GF3AudioIds.millCollect,true);
    }

    static void watermillClose() {
        stopMillGrinding();
        // Let a short pickup finish while Cindy opens the next dialogue.
        if(!millSoundAllowed())silenceMillActions();
    }

    private static void silenceMillActions() {
        if(millAction)k.a(MILL_ACTION,true);
        if(millReward)k.a(MILL_REWARD,true);
        millAction=millReward=false;
    }

    static void feeding(int unused) {
        farmEffect(FEEDING,137);
    }

    static void effect(int cue) {
        if(!a.R || !a.S || a.W) return;
        if(cue<15) {
            music(cue,false);
            return;
        }
        // Android cGame.oz rotates ordinary effects through channels 3–7.
        // Its master level comes from the saved setting, including on MMAPI
        // providers that cannot report the volume of a finished waveform.
        // Never defer a farm action. A late harvest sound is worse than
        // dropping an effect while all five voices are occupied.
        if(cue>=67 && cue<=118)cue-=52;
        // The legacy dialog-opening slot was removed during the APK-only
        // audio conversion. Use the Android panel-opening recording.
        if(cue==58)cue=60;
        // The native care/feeding animation calls slot 36, which was blank.
        // Android source 35 is preserved at slot 137 in the expanded bank.
        if(cue==36)cue=137;
        if(cue<0 || cue>=lastCue.length)return;
        long now=System.currentTimeMillis();
        if(now-lastCue[cue]<100L)return;
        int slot=cue;
        if(cue>=119 && cue<=126 && a.aw==cue)slot=cue+8;
        if(cue==135 && a.aw==135)slot=136;
        if(playEffect(slot))lastCue[cue]=now;
    }

    private static boolean playEffect(int slot) {
        long now=System.currentTimeMillis();
        int channel=-1;
        for(int i=0;i<=LAST_EFFECT-FIRST_EFFECT;i++){
            int candidate=FIRST_EFFECT+(effectChannel-FIRST_EFFECT+i)%(LAST_EFFECT-FIRST_EFFECT+1);
            if(now>=reservedUntil[candidate] && !k.playing(candidate)){channel=candidate;break;}
        }
        if(channel<0)return false;
        load(slot,-1);
        if(!k.loaded(slot)) return false;
        a.aw=slot;
        a.lastEffect=System.currentTimeMillis();
        reservedUntil[channel]=System.currentTimeMillis()+180L;
        k.a(channel,slot,1,a.at,2);
        effectChannel=channel==LAST_EFFECT ? FIRST_EFFECT : channel+1;
        return true;
    }

    static void music(int cue,boolean repeat) {
        if(!a.R || !a.T) return;
        // cGame.oz refuses every new music request while channel 1 is
        // playing. The MIDP command queue is asynchronous, so also protect
        // a theme submitted in the same frame as the first fox's arrival.
        if(k.playing(MUSIC) || System.currentTimeMillis()-musicStarted<150L)return;
        queue(MUSIC,cue,repeat);
        if(k.loaded(cue)){musicCue=cue;musicStarted=System.currentTimeMillis();}
    }

    static void stop() {
        if(a.R) {
            a.gf3StopSound();
            if(k.loaded(0) || k.loaded(13) || k.loaded(FARM_LOOP)) {
                for(int channel=MUSIC;channel<=MILL_REWARD;channel++) k.a(channel,true);
            }
        }
        watermillClose();
        silenceMillActions();
        for(int i=0;i<reservedUntil.length;i++)reservedUntil[i]=0;
        for(int i=0;i<lastCue.length;i++)lastCue[i]=0;
        ambient=false;
        howlLive=false;brightLive=false;nextHowl=0L;nextBright=0L;
        warmCursor=0;warmAt=0;
        musicStarted=0;musicCue=-1;
    }

    static void update() {
        if(!millSoundAllowed())watermillClose();
        if(!a.R) return;
        long now=System.currentTimeMillis();
        updateAmbientCalls(now);
        // No backlog is drained after the action has finished.
        if(!a.intro && a.C!=-1) {
            music(13,false);
            a.intro=true;
            return;
        }
        if(a.V) {
            a.V=false;
            music(0,false);
            return;
        }
        if(a.S && now-ambientRequested>=2000L && (!ambient || !k.playing(AMBIENCE))) {
            queue(AMBIENCE,FARM_LOOP,true);
            ambient=k.loaded(FARM_LOOP);
            ambientRequested=now;
        } else if(!a.S && ambient) {
            k.a(AMBIENCE,true);
            ambient=false;
        }
        if(a.S && !a.W && a.C==-1 && a.a()==17 && now>=warmAt) {
            // Only one short resource per interval, with no playback queued.
            loadSlot(farmCues[warmCursor]);
            warmCursor=(warmCursor+1)%farmCues.length;
            warmAt=now+750L;
        }
        if(!a.T || now-musicStarted<25000L || now-a.lastEffect<5000L || k.playing(MUSIC)) return;
        if(next==0) {
            for(int i=0;i<tracks.length;i++) tracks[i]=i+1;
            for(int i=tracks.length-1;i>=0;i--) {
                int j=g.c(0,tracks.length),value=tracks[i];
                tracks[i]=tracks[j];
                tracks[j]=value;
            }
            if(tracks[0]==previous) next++;
        }
        previous=tracks[next];
        next=(next+1)%tracks.length;
        music(previous,false);
    }
}
