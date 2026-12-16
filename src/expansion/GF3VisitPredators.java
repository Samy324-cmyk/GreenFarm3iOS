import java.io.IOException;

/** Optional local-neighbor predator requests from the Android mailbox. */
final class GF3VisitPredators {
    private static final long[] last = new long[10];
    private static final int[] rect=new int[4];
    private static int requested=-1, pressed, breed, sheet=-1, frame, which, step;
    private static int petRow=-1, petID;
    private static f petMarker;
    private static f enemy,dog;
    private static k fight;

    private GF3VisitPredators() {}

    private static long now() { return System.currentTimeMillis()/1000; }

    private static boolean offered(int row) {
        if (row<0 || row>=10 || row==2) return false;
        if(GF3Neighbor.pending())return false;
        return a.h(9301) && now()-last[row]>=86400;
    }

    private static void capturePet(int row) {
        if(a.F!=0)return;
        f pet=GF3Doghouse.resident(null);
        if(pet==null || pet.a(32)){
            petRow=-1;sheet=-1;which=0;
            return;
        }
        petRow=pet.y;petID=pet.J;
        which=GF3Dogs.level(pet)>=3 ? row%2 : 0;
        breed=pet.J-2000;sheet=pet.E;frame=pet.F;
    }

    static void parkCompanion(f pet){
        if(pet!=null)pet.l(8|512);
    }

    static f companion(){
        if(petMarker==null || petRow<0 || sheet<0 || sheet>=a.b.length)return null;
        if(a.b[sheet]==null){
            if(sheet<175 || sheet>182)return null;
            g.openArt("/5");
            try{
                e art=new e();art.a(g.readArt(sheet),0);a.b[sheet]=art;
            }finally{g.closeArt();}
        }
        f pet=petMarker;
        pet.y=petRow;pet.J=petID;pet.E=sheet;pet.F=frame;
        pet.a=new k(a.b[sheet],pet.u,pet.v);
        pet.l(4|16|32|256|4096);
        pet.k(8|512);
        pet.i(0);
        return pet;
    }

    // The two blue triangles are instructions, not request badges. Keep
    // their controls hidden from the ordinary panel renderer and input.
    private static short[] hideGuide(int panel,int index){
        if(a.controls==null || a.controls[panel]==null || a.controls[panel].length<=index)return null;
        short[] item=a.controls[panel][index];
        item[10]=0; item[18]=0;
        return item;
    }

    private static void marker(int panel,int index){
        short[] item=hideGuide(panel,index);
        if(item==null || a.assets[3]==null)return;
        item[10]=1;
        try {a.a(panel,item,0,0,index);}
        finally {item[10]=0;}
    }

    static boolean mailbox(int phase){
        hideGuide(9,148);
        boolean guided=a.F==0 && GF3Neighbor.pending();
        if(phase==0 && guided)a.c();
        boolean result=a.gf3VisitMailbox(phase);
        hideGuide(9,148);
        if(phase==3 && guided && a.eM==0)marker(9,148);
        if(phase==1 && GF3Watermill.mailbox())return true;
        return result;
    }

    private static void displayOffer(boolean guided) {
        short[][] rows=a.controls[17];
        rows[52][6]=(short)(76+(guided?0:which));
        for(int i=51;i<=57;i++) {
            if(guided && (i==54 || i==56))continue;
            short[] item=rows[i];
            if(item[0]==205) {
                item[10]=1;
                a.a(17,item,0,0,i);
                item[10]=0;
            } else {
                item[15]=1;
                a.a(i==53?GF3VisitText.offer:i==56?GF3VisitText.no:GF3VisitText.yes,17,i,0,0);
                item[15]=0;
            }
        }
    }

    private static int button(int x,int y) {
        for(int i=54;i<=55;i++) {
            short[] item=a.controls[17][i];
            e art=a.assets[item[5]];
            if(art==null) continue;
            art.a(item[6],0,rect,0);
            int left=item[2]+rect[0],top=item[3]+rect[1];
            if(x>=left && x<left+rect[2] && y>=top && y<top+rect[3])
                return i==55 ? 1 : 2;
        }
        return 0;
    }

    static boolean detail(int phase) {
        hideGuide(17,58);
        int row=a.eS;
        if (phase==0) { pressed=0; requested=-1; capturePet(row); }
        boolean guided=a.F==0 && row==0 && GF3Neighbor.pending();
        boolean offer=guided || offered(row);
        if (offer && phase==2) {
            int hit=button(g.ac,g.ad);
            if(guided && hit==2)hit=0;
            if (g.ab==1) pressed=hit;
            if (g.ab==2 && pressed!=0) {
                int previous=pressed;
                pressed=0;
                if (hit==previous) {
                    if (hit==1) {
                        requested=row;
                        if(guided)a.c();
                        // cQ resets the mixer, then plays the visit cue.
                        a.cQ();
                    } else {
                        a.c(61);
                        last[row]=now();
                        a.c(true);
                        a.cO();
                    }
                }
                return true;
            }
            if (pressed!=0 || (g.ab!=0 && g.ac>=185 && g.ac<722 && g.ad>=308 && g.ad<448))
                return true;
        }
        boolean handled=a.gf3VisitDetail(phase);
        hideGuide(17,58);
        if (phase==0 || phase==1) {
            for(int i=51;i<=57;i++) {
                short[] item=a.controls[17][i];
                if(item[0]==205) {item[10]=0;item[18]=0;} else item[15]=0;
            }
        }
        if (offer && phase==3) {
            displayOffer(guided);
            if(guided)marker(17,58);
        }
        return handled;
    }

    private static void hidden(f actor) {
        if (actor==null) return;
        actor.l(8|512);
        actor.r=actor.s=actor.A=actor.B=0;
        GF3Neighbor.hold(actor,0,-1);
    }

    private static void reset() {
        step=0;
        enemy=dog=null;
        fight=null;
    }

    static void visitMusic() {
        // ci.je in 4.3.4 checks the accepted request (adB) on entry.
        // This runs before enter() consumes the request, even for Harold.
        GF3FarmAudio.original(requested>=0 && requested==a.F-1?62:13);
    }

    private static void enter() {
        reset();
        int row=a.F-1;
        f fox=GF3Neighbor.animal(73),wolf=GF3Neighbor.animal(74);
        // These actors are map markers. Ordinary visits never show them.
        // Keep world coordinates for the scripted encounter to reveal later.
        if(fox!=null)fox.l(8|512);
        if(wolf!=null)wolf.l(8|512);
        petMarker=GF3Neighbor.animal(68);
        parkCompanion(petMarker);
        if(row==0 && GF3Neighbor.pending()){requested=-1;return;}
        if(requested!=row || petRow<0)return;
        requested=-1;
        enemy=which==0 ? fox : wolf;
        dog=companion();
        if(enemy==null || dog==null || a.c==null) {parkCompanion(dog);reset();return;}
        enemy.A=enemy.r;enemy.B=enemy.s;
        enemy.k(8|512);
        GF3FarmAudio.predatorArrival(enemy.J);
        GF3Neighbor.hold(enemy,0,-1);
        a.c.a(enemy.r,enemy.s,0);
        step=1;
    }

    static boolean touch(f actor) {
        if (actor!=enemy || step==0 || a.F<1 || a.F>10 || a.a()!=36)
            return actor.gf3VisitPetTouch();
        if (step!=1) return true;
        if (a.e[a.F-1][5]<=0) {
            a.a(GF3VisitText.empty,7,0);
            return true;
        }
        a.c();
        a.aI(-1);
        GF3Neighbor.approach(dog,enemy);
        step=2;
        return true;
    }

    static boolean visit(int phase) {
        boolean handled=a.gf3VisitFarm(phase);
        if (phase==5) {reset();return handled;}
        if (a.F<1 || a.F>10 || a.a()!=36) return handled;
        if (phase==0) enter();
        if (phase!=2) return handled;
        if (step==2) {
            if(!GF3Neighbor.advance(dog,enemy))return handled;
            fight=GF3Neighbor.startFight(dog,enemy);
            step=3;
        } else if (step==3 && fight.a()) {
            fight=null;
            GF3Neighbor.finishFight(dog);
            parkCompanion(dog);
            int row=a.F-1;
            last[row]=now();
            a.b(99990+row,1,24);
            a.b(2999,1,43);
            int affinity=GF3VisitText.rewards[(breed-68)*4+which];
            int xp=GF3VisitText.rewards[(breed-68)*4+2+which];
            a.n(row,a.d[25]*affinity);
            if (xp>0) f.a(47,2,new int[]{0,0,14}).a(dog.r,dog.s,37,1000,false,xp);
            GF3Neighbor.hold(enemy,12,3);
            step=4;
        } else if (step==4 && enemy.a.a()) {
            hidden(enemy);
            a.c(true);
            step=5;
        }
        return handled;
    }

    static void write(String name,byte[] main) throws IOException {
        byte[] linked=new byte[main.length+84];
        System.arraycopy(main,0,linked,0,main.length);
        for(int row=0;row<10;row++)
            for(int b=0;b<8;b++) linked[main.length+row*8+b]=(byte)(last[row]>>>(8*b));
        int tail=linked.length-4;
        linked[tail]='P';linked[tail+1]='V';linked[tail+2]='T';linked[tail+3]=1;
        GF3DogToys.write(name,linked);
    }

    static byte[] read(String name) throws IOException {
        byte[] data=GF3DogToys.read(name);
        for(int i=0;i<10;i++) last[i]=0;
        requested=-1;petRow=-1;sheet=-1;petMarker=null;reset();
        if (data==null || data.length<84) return data;
        int tail=data.length-4;
        if(data[tail]!='P' || data[tail+1]!='V' || data[tail+2]!='T' || data[tail+3]!=1) return data;
        byte[] main=new byte[data.length-84];
        System.arraycopy(data,0,main,0,main.length);
        for(int row=0;row<10;row++) {
            for(int b=0;b<8;b++) last[row]|=(data[main.length+8*row+b]&255L)<<(8*b);
            if (last[row]<0) throw new IOException();
        }
        return main;
    }
}
