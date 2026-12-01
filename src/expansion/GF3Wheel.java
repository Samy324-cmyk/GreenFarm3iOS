import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import java.io.IOException;
import java.util.Random;

/** APK 4.4.4 panel 45 and world building 1019 (sheet 185).
 * Offline purchase and payout replace the discontinued advertising service.
 */
final class GF3Wheel {
    private static final int SCREEN=50,GUI=30,BASE=173,PRICE=12,DAILY_LIMIT=3;
    private static final int[] PARTS={3,4,5,6}; // Original /dh sheets 20,22,33,41.
    private static final int[] ANGLES={90,70,70,60,70};
    private static final int[] COLORS={0xffb23c,0xd8f158,0x58bdeb,0xf86456,0xb35bc1};
    // First two amounts are the Android qK defaults. The remaining rewards
    // are offline currency substitutions for unavailable online prize draws.
    private static final int[] COINS={25000,0,0,0,100000};
    private static final int[] BILLS={0,25,0,0,0};
    private static final int[] FERTILIZER={0,0,15,0,0};
    private static final int[] ANIMAL={0,0,0,4,0}; // 1 Delaware chick, stored in inventory
    private static long day;
    private static int used;
    private static Image fertilizer,animal;
    private static final int DAILY_OFFSET=51184;
    private static long today(){java.util.Calendar c=java.util.Calendar.getInstance();return c.get(java.util.Calendar.YEAR)*512L+c.get(java.util.Calendar.MONTH)*32L+c.get(java.util.Calendar.DATE);}
    private static void refreshDay(){long now=today();if(now>day){day=now;used=0;}}
    static int remaining(){refreshDay();return DAILY_LIMIT-used;}
    static void saveDaily(byte[] data){refreshDay();int p=DAILY_OFFSET;data[p]='W';data[p+1]='H';data[p+2]='L';data[p+3]=1;for(int i=0;i<8;i++)data[p+4+i]=(byte)(day>>>(i*8));data[p+12]=(byte)used;}
    static void loadDaily(byte[] data){day=0;used=0;int p=DAILY_OFFSET;if(data!=null && data.length>=51200 && data[p]=='W' && data[p+1]=='H' && data[p+2]=='L' && data[p+3]==1){for(int i=0;i<8;i++)day|=(data[p+4+i]&255L)<<(8*i);used=Math.min(DAILY_LIMIT,data[p+12]&255);}refreshDay();}
    private static final String[] EMPTY=new String[13];
    private static final Random random=new Random();
    private static l[] previousImages,images;
    private static byte[] previousFlags,flags;
    private static boolean loaded,cache,spinning;
    private static Image background,rim,coin,bill,cashShop,coinShop;
    private static boolean cashTab=true;
    private static Image cashSelector;
    private static boolean fromGold;
    private static volatile int pendingTouch=-1;
    private static int pressedScreen=-1,pressedAction=-1;
    private static final int CASH_SCREEN=51,CASH_GUI=31;
    private static final int[] CASH_AMOUNTS={10,25,50,100,250,500};
    private static final int[] CASH_COSTS={25000,60000,115000,220000,525000,1000000};
    private static final int[] GOLD_AMOUNTS={2000,9999,19999,100000,200000,500000};
    private static final int[] GOLD_COSTS={200,500,1000,2000,5000,10000};
    private static long started;
    private static int rotation,startRotation,endRotation,result=-1;

    static boolean openBuilding(int row) {
        if(row!=29)return GF3Doghouse.openBuilding(row);
        a.c(60);a.a(SCREEN);return true;
    }
    private static void enterCache(){
        if(cache)return;
        previousImages=a.images;previousFlags=a.flags;
        if(images==null){images=new l[256];flags=new byte[256];}
        a.images=images;a.flags=flags;cache=true;
    }
    private static void leaveCache(){
        if(!cache)return;
        a.images=previousImages;a.flags=previousFlags;
        previousImages=null;previousFlags=null;cache=false;
    }
    private static void load(){
        if(loaded)return;
        if(a.assets==null || a.assets.length<BASE+4)throw new IllegalStateException("Wheel sprite cache");
        g.open("/dh");
        try {
            for(int i=0;i<PARTS.length;i++){
                e art=new e();art.a(g.read(PARTS[i]),0);a.assets[BASE+i]=art;
            }
        }finally{g.l();}
        a.b(GUI,true);
        try {
            background=Image.createImage("/gf3-wheel-bg.png");
            rim=Image.createImage("/gf3-wheel-rim.png");
            coin=Image.createImage("/gf3-wheel-coin.png");
            bill=Image.createImage("/gf3-wheel-bill.png");
            fertilizer=Image.createImage("/gf3-wheel-fertilizer.png");animal=Image.createImage("/gf3-wheel-animal.png");
        }catch(IOException ex){throw new IllegalStateException("Missing original wheel artwork: "+ex);}
        loaded=true;
    }
    private static void show(int i,boolean visible,boolean hit){
        short[] row=a.controls[GUI][i];
        if(row[0]==204)row[15]=(short)(visible?1:0);
        else{row[10]=(short)(visible?1:0);row[18]=(short)(hit?1:0);}
    }
    private static void fill(){
        String[] text=a.captions[GUI];
        text[2]=GF3WheelText.TITLE;
        text[8]=GF3WheelText.SPIN;
        text[12]=spinning?"Girando...":result>=0?"Premio: "+reward(result):remaining()==0?"Sin giros hasta mañana.":"Girar: "+PRICE+" billetes";
        text[11]="Giros: "+remaining()+"/3";
        short[] balance=a.controls[GUI][11];balance[2]=374;balance[3]=315;balance[5]=240;
        short[] button=a.controls[GUI][6];button[2]=374;button[3]=224;button[6]=18;
        show(4,true,!spinning);show(5,false,false);show(6,true,!spinning && remaining()>0);
        show(7,false,false);show(8,true,false);show(9,false,false);show(10,false,false);
        show(11,true,false);show(12,true,false);
        a.gf();a.H(GUI);
    }
    private static String reward(int i){return COINS[i]>0?COINS[i]+" monedas":BILLS[i]>0?BILLS[i]+" billetes":FERTILIZER[i]>0?FERTILIZER[i]+" fertilizante":"1 pollito";}
    private static int amount(int i){return COINS[i]>0?COINS[i]:BILLS[i]>0?BILLS[i]:FERTILIZER[i]>0?FERTILIZER[i]:1;}
    private static Image prizeIcon(int i){return COINS[i]>0?coin:BILLS[i]>0?bill:FERTILIZER[i]>0?fertilizer:animal;}
    static int sector(int angle){
        angle=(angle%360+360)%360;
        for(int i=0;i<ANGLES.length;i++){if(angle<ANGLES[i])return i;angle-=ANGLES[i];}
        return ANGLES.length-1;
    }
    private static void spin(){
        if(spinning || remaining()==0)return;
        if(a.e()<PRICE){a.c(56);return;}
        int angle=random.nextInt(360),pick=sector(angle),sum=0;
        for(int i=0;i<pick;i++)sum+=ANGLES[i];
        // The top of the landscape wheel is the right-hand side of
        // the portrait canvas; fillArc subtracts 90 degrees.
        int target=(90-(sum+ANGLES[pick]/2)+360)%360;
        startRotation=rotation;endRotation=rotation+360*4+(target-rotation+360)%360;
        // Apply debit and prize in the same farm save. Closing the game
        // cannot collect a second prize or lose an already paid spin.
        if(!a.f(PRICE))return;
        if(COINS[pick]>0)a.g(COINS[pick]);
        else if(BILLS[pick]>0)a.h(BILLS[pick]);
        else if(!a.a(FERTILIZER[pick]>0?0:3,FERTILIZER[pick]>0?5:ANIMAL[pick],FERTILIZER[pick]>0?FERTILIZER[pick]:1)){a.h(PRICE);a.c(56);return;}
        used++;
        a.c(true);
        result=pick;spinning=true;started=System.currentTimeMillis();a.c(61);fill();
    }
    private static void update(){
        if(!spinning)return;
        int ms=(int)Math.max(0L,Math.min(3200L,System.currentTimeMillis()-started));
        long left=3200-ms;
        long eased=32768L-left*left*left/1000000L;
        rotation=(startRotation+(int)((endRotation-startRotation)*eased/32768L))%360;
        if(ms>=3200){rotation=endRotation%360;spinning=false;a.c(49);fill();}
    }
    private static void draw(){
        Graphics screen=g.graphics;
        if(screen==null || !loaded || background==null)return;
        // Do not ask the native UI cache to paint panel 45. Its frame
        // offsets, alpha and cached sprite slots differ from the MIDP UI.
        int clipX=screen.getClipX(),clipY=screen.getClipY(),clipW=screen.getClipWidth(),clipH=screen.getClipHeight();
        try {
            screen.setClip(0,0,480,800);
            screen.drawImage(background,0,0,Graphics.TOP|Graphics.LEFT);
            final int x=25,y=40,cx=x+157,cy=y+182;
            final int px=479-cy,py=cx;
            int angle=rotation;
            for(int i=0;i<ANGLES.length;i++){
                screen.setColor(COLORS[i]);
                screen.fillArc(px-142,py-142,284,284,angle-90,ANGLES[i]);
                angle+=ANGLES[i];
            }
            angle=rotation;
            for(int i=0;i<ANGLES.length;i++){
                double r=(angle+ANGLES[i]/2-90)*3.141592653589793/180.0;
                int ix=px+(int)(78*Math.cos(r)),iy=py-(int)(78*Math.sin(r));
                screen.drawImage(prizeIcon(i),ix+13,iy,Graphics.HCENTER|Graphics.VCENTER);
                short[] amount=a.controls[GUI][9];
                short ox=amount[2],oy=amount[3],ow=amount[5],oh=amount[6],visible=amount[15];
                try{
                    amount[2]=(short)(iy-42);amount[3]=(short)(479-ix+4);amount[5]=84;amount[6]=32;amount[15]=1;
                    a.a(Integer.toString(amount(i)),GUI,9,0,0);
                }finally{amount[2]=ox;amount[3]=oy;amount[5]=ow;amount[6]=oh;amount[15]=visible;}
                screen.setClip(0,0,480,800);
                angle+=ANGLES[i];
            }
            screen.drawImage(rim,480-y-412,x,Graphics.TOP|Graphics.LEFT);
            String[] text=a.captions[GUI];
            for(int i=0;i<text.length;i++)if(text[i]!=null && a.controls[GUI][i][0]==204 && a.controls[GUI][i][15]==1){
                screen.setClip(0,0,480,800);
                a.a(text[i],GUI,i,0,0);
            }
        }finally{screen.setClip(clipX,clipY,clipW,clipH);}
    }
    private static void cashControl(int row,boolean visible,boolean hit){
        short[] c=a.controls[CASH_GUI][row];
        if(c[0]==204)c[15]=(short)(visible?1:0);
        else{c[10]=(short)(visible?1:0);c[18]=(short)(hit?1:0);}
    }
    static boolean buyCash(int pack){
        if(pack<0 || pack>=CASH_AMOUNTS.length || a.d()<CASH_COSTS[pack] ||
           a.e()>a.bR-CASH_AMOUNTS[pack])return false;
        a.g(-CASH_COSTS[pack]);a.h(CASH_AMOUNTS[pack]);a.c(true);
        return true;
    }
    static boolean buyGold(int pack){
        if(pack<0 || pack>=GOLD_AMOUNTS.length || a.e()<GOLD_COSTS[pack] || a.d()>Integer.MAX_VALUE-GOLD_AMOUNTS[pack])return false;
        if(!a.f(GOLD_COSTS[pack]))return false;
        a.g(GOLD_AMOUNTS[pack]);a.c(true);return true;
    }
    // All coordinates below use the game's 800x480 landscape design.
    // GF3Viewport has already converted physical touches to logical portrait.
    static int resourceAction(int screen,int x,int y) {
        if(screen==34){
            if(x>=35 && x<190 && y>=285 && y<437)return 25;
            for(int i=0;i<6;i++){
                int bx=226+(i%3==0?0:i%3==1?169:337),by=221+160*(i/3);
                if(x>=bx && x<bx+139 && y>=by && y<by+32)return 5+3*i;
            }
            return -1;
        }
        if(screen!=CASH_SCREEN)return -1;
        if(x>=710 && y<90)return 2;
        if(x>=35 && x<190 && y>=285 && y<437)return 23;
        for(int i=0;i<6;i++){
            int bx=226+(i%3==0?0:i%3==1?169:337),by=221+160*(i/3);
            if(x>=bx && x<bx+139 && y>=by && y<by+32)return 5+3*i;
        }
        return -1;
    }
    static boolean resourcePointer(int px,int py,int phase){
        int screen=a.a();
        if(screen!=34 && screen!=CASH_SCREEN){pressedScreen=pressedAction=-1;return false;}
        int action=resourceAction(screen,py,479-px);
        if(phase==0){pressedScreen=screen;pressedAction=action;}
        boolean capture=screen==CASH_SCREEN || (pressedScreen==screen && pressedAction>=0);
        if(phase==1){
            if(pressedScreen==screen && action==pressedAction && action>=0)
                pendingTouch=(screen<<16)|action;
            pressedScreen=pressedAction=-1;
        }
        return capture;
    }
    private static void resourceInput(int screen){
        int event=pendingTouch;
        if(event<0)return;
        pendingTouch=-1;
        if((event>>>16)!=screen)return;
        int action=event&65535;
        if(screen==34){
            if(action==25){fromGold=true;cashTab=true;a.c(60);a.a(CASH_SCREEN);return;}
            if(action>=5 && (action-5)%3==0 && (action-5)/3<6){
                a.c(buyGold((action-5)/3)?49:56);
                a.captions[8][4]=Integer.toString(a.d());a.captions[8][7]=Integer.toString(a.e());
            }
            return;
        }
        if(screen==CASH_SCREEN){
            if(action==2){a.c(57);a.t();}
            else if(action==23){
                a.c(61);
                if(fromGold)a.t();
                else{cashTab=false;a.t();a.gf3WheelPreviousHit(65547);}
            }else if(action>=5 && (action-5)%3==0 && (action-5)/3<6)
                a.c(buyCash((action-5)/3)?49:56);
        }
    }
    private static void drawCashSelector(){
        Graphics gr=g.graphics;
        if(gr==null)return;
        try{
            if(cashSelector==null)cashSelector=Image.createImage("/gf3-cash-selector.png");
            int x=gr.getClipX(),y=gr.getClipY(),w=gr.getClipWidth(),h=gr.getClipHeight();
            try{
                gr.setClip(0,0,480,800);
                gr.drawImage(cashSelector,480-437,35,Graphics.TOP|Graphics.LEFT);
            }finally{gr.setClip(x,y,w,h);}
        }catch(IOException missing){}
    }
    private static void cashFill(){
        cashControl(1,true,false);cashControl(2,true,true);
        cashControl(3,true,false);cashControl(4,true,false);
        cashControl(23,true,true);cashControl(24,false,false);
        cashControl(25,false,false);cashControl(26,false,false);
        for(int i=0;i<6;i++){
            int r=5+3*i;
            cashControl(r,true,true);cashControl(r+1,true,false);cashControl(r+2,true,false);
        }
        a.gf();a.H(CASH_GUI);
    }
    private static boolean cashScreen(int phase){
        if(phase==0){
            a.b(CASH_GUI,true);
            try {cashShop=Image.createImage("/gf3-cash-shop.png");coinShop=Image.createImage("/gf3-coin-shop.png");}
            catch(IOException missing){throw new IllegalStateException("Resource shop artwork "+missing);}
        }
        if(phase==1){enterCache();a.E(CASH_GUI);cashFill();}
        if(phase==2){resourceInput(CASH_SCREEN);int key=g.i();if(key==19 || key==11)a.t();}
        if(phase==3 && cashShop!=null && g.graphics!=null){
            Graphics gr=g.graphics;
            int x=gr.getClipX(),y=gr.getClipY(),cw=gr.getClipWidth(),ch=gr.getClipHeight();
            try{
                gr.setClip(0,0,480,800);
                gr.drawImage(cashShop,0,0,Graphics.TOP|Graphics.LEFT);
                a.a("¡Más!",CASH_GUI,1,0,0);
                gr.setClip(0,0,480,800);a.a(Integer.toString(a.d()),CASH_GUI,3,0,0);
                gr.setClip(0,0,480,800);a.a(Integer.toString(a.e()),CASH_GUI,4,0,0);
                for(int i=0;i<6;i++){
                    int r=5+3*i;
                    gr.setClip(0,0,480,800);a.a(Integer.toString(cashTab?CASH_AMOUNTS[i]:GOLD_AMOUNTS[i]),CASH_GUI,r+1,0,0);
                    gr.setClip(0,0,480,800);a.a(Integer.toString(CASH_COSTS[i]),CASH_GUI,r+2,0,0);
                }
            }finally{gr.setClip(x,y,cw,ch);}
        }
        if(phase==4)leaveCache();
        if(phase==5){leaveCache();cashShop=coinShop=null;}
        return false;
    }

    static boolean dispatch(int phase,int index){
        int[] states=a.states;
        if(states!=null && index>=0 && index<states.length){
            if(states[index]==CASH_SCREEN)return cashScreen(phase);
            if(states[index]==34){
                if(phase==2 && a.a()==34){resourceInput(34);if(a.a()!=34)return false;}
                boolean handled=a.gf3WheelPreviousScreen(phase,index);
                if(phase==3)drawCashSelector();
                if(phase==5)cashSelector=null;
                return handled;
            }
            if(states[index]==17 && (phase==1 || phase==2)){
                boolean handled=a.gf3WheelPreviousScreen(phase,index);
                // The old IAP gate hides the bills '+' when offline.
                if(a.C==-1 && a.controls!=null && a.controls[1]!=null){
                    short[] plus=a.controls[1][14];
                    if(plus[10]!=1 || plus[18]!=1){plus[10]=1;plus[18]=1;a.gf();a.H(1);}
                }
                return handled;
            }
        }
        if(states==null || index<0 || index>=states.length || states[index]!=SCREEN)
            return a.gf3WheelPreviousScreen(phase,index);
        if(phase==0){result=-1;rotation=0;load();}
        if(phase==1){enterCache();a.E(GUI);fill();}
        if(phase==2){
            update();
            int key=g.i();
            if(!spinning && (key==19 || key==11))a.t();
        }
        if(phase==3)draw();
        if(phase==4)leaveCache();
        if(phase==5){
            leaveCache();loaded=false;spinning=false;images=null;flags=null;
            background=rim=coin=bill=fertilizer=animal=null;
            for(int i=0;i<4;i++)a.assets[BASE+i]=null;
        }
        return false;
    }
    static void hit(int event){
        if(event==65550 && a.a()==17 && a.C==-1){fromGold=false;cashTab=true;a.c(60);a.a(CASH_SCREEN);return;}
        if((event>>>16)==CASH_GUI && a.a()==CASH_SCREEN){
            int row=event&65535;
            if(row==2){a.c(57);a.t();}
            else if(row==23){a.c(61);if(fromGold)a.t();else{a.t();a.gf3WheelPreviousHit(65547);}}
            else if(row>=5 && (row-5)%3==0 && (row-5)/3<6){a.c(buyCash((row-5)/3)?49:56);}
            return;
        }
        if((event>>>16)!=GUI){a.gf3WheelPreviousHit(event);return;}
        int row=event&65535;
        if(row==4 && !spinning){a.c(57);a.t();}
        else if(row==6)spin();
    }
}
