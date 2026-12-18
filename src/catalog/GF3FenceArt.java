/** Project the pieces of cGame.wq around the sign, independently of its culling rectangle. */
final class GF3FenceArt {
    private static final int[] FLOWERS={0,0, 4,0, 8,0, 12,0, 12,4, 0,4,
                                        0,8, 12,8, 12,12, 8,12, 4,12, 0,12};

    static int placementY(f actor) {
        // s1.E1 centers the placement mask six tiles below the sign.
        return actor.v+(actor.q==50 && actor.E==167 ? 108*a.B/100 : 0);
    }

    // The camera actor submits the terrain. Paint the far rails immediately
    // afterwards and the near rails after livestock, before speech bubbles.
    static f following(f actor) {
        if(actor.q==10)paint(false);
        return actor.next;
    }
    static f overlays(int group) {
        if(group==0)paint(true);
        return f.actors[group];
    }
    private static void paint(boolean front) {
        if(a.camera==null || a.b==null || a.b.length<=168 || g.screen==null)return;
        for(f pen=f.actors[0];pen!=null;pen=pen.next) {
            if(pen.q!=50 || pen.E!=167 || pen.y<20 || pen.y>21 || pen.a(4096))continue;
            int x=pen.r*a.B/100-a.camera.r,y=pen.s*a.B/100-a.camera.s;
            // Manic paints a larger surface before cropping it to the LCD.
            // A 12-tile side spans 216 px. Include the end posts, flowers
            // and 123 px sign even when their anchors lie outside that surface.
            if(x < -250 || x>g.K+250 || y < -240 || y>g.L+128)continue;
            if(!front && pen.a(16777216))piece(pen,167,0,0,0,0);
            boolean flowers=pen.y==21;
            int rail=flowers?165:161;
            int edge=front?12:0;
            for(int i=0;i<6;i++) {
                int across=2*i+(front?1:0);
                if(!front && i==0)piece(pen,flowers?163:164,0,0,0,-3);
                else piece(pen,rail,0,across,edge,0);
                piece(pen,rail+1,0,edge,2*i+1,0);
            }
            if(!flowers)continue;
            for(int i=3;i<12;i+=4) {
                piece(pen,168,2,i,edge,1);
                piece(pen,168,3,edge,i,1);
            }
            for(int i=0;i<FLOWERS.length;i+=2) {
                int tx=FLOWERS[i],ty=FLOWERS[i+1];
                if(front==(tx+ty>=12))piece(pen,168,(i/2)%2,tx,ty,13);
            }
        }
    }

    private static void piece(f pen,int slot,int frame,int tx,int ty,int shift) {
        e sprite=a.b[slot];
        if(sprite==null)return;
        // cGame.os: project the full world coordinate before rounding at
        // fractional zoom, so neighboring segments share one camera origin.
        int x=(pen.r+(tx-ty)*18)*a.B/100-a.camera.r;
        int y=(pen.s+(tx+ty)*9+shift)*a.B/100-a.camera.s;
        if(x < -72 || x>g.K+72 || y < -72 || y>g.L+128)return;
        if(a.B==100)sprite.a(g.screen,frame,x,y,0);
        else sprite.c(g.screen,frame,x,y,a.B);
    }
}
