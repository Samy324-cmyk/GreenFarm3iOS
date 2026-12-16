/** Wind and Flower fences constrain livestock roaming, without blocking farm paths. */
final class GF3Enclosures {
    private static final int SIDE=12, CAPACITY=5;
    private static final int[] world=new int[2], tile=new int[2];
    private GF3Enclosures() {}

    static boolean enclosure(f actor) {
        return actor!=null && actor.q==50 && (actor.y==20 || actor.y==21);
    }
    private static boolean livestock(f actor) {
        return actor.q==54 && actor.J!=2073 && actor.J!=2074 && !actor.a(4096);
    }
    private static void grid(int x,int y) {
        world[0]=x; world[1]=y;
        a.c(world,tile);
    }
    private static void grid(f actor) {grid(actor.r,actor.s);}
    static boolean inside(int x,int y,int left,int top) {
        return x>=left && x<left+SIDE && y>=top && y<top+SIDE;
    }
    private static f at(int x,int y) {
        if(f.heads==null)return null;
        for(int layer=0;layer<Math.min(2,f.heads.length);layer++)
            for(f obj=f.heads[layer];obj!=null;obj=obj.next)
                if(enclosure(obj) && obj!=a.placing && !obj.a(4096)) {
                    grid(obj);
                    if(inside(x,y,tile[0],tile[1]))return obj;
                }
        return null;
    }
    // APK cGame.Pa/Zr recompute membership from the actor's grid tile.
    static f owner(f animal) {
        if(!livestock(animal))return null;
        grid(animal);
        return at(tile[0],tile[1]);
    }
    static int occupants(f pen,f exclude) {
        if(pen==null || f.heads==null)return 0;
        grid(pen);
        int left=tile[0],top=tile[1],count=0;
        for(int layer=0;layer<Math.min(2,f.heads.length);layer++)
            for(f obj=f.heads[layer];obj!=null;obj=obj.next)
                if(obj!=exclude && livestock(obj)) {
                    grid(obj);
                    if(inside(tile[0],tile[1],left,top))count++;
                }
        return count;
    }
    static boolean full(f animal) {
        return livestock(animal) && occupants(owner(animal),animal)>=CAPACITY;
    }
    static boolean collision(f actor) {
        if(a.gf3PenNativeCollision(actor))return true;
        if(enclosure(actor)) {
            grid(actor);
            int x=tile[0],y=tile[1];
            for(int layer=0;layer<Math.min(2,f.heads.length);layer++)
                for(f obj=f.heads[layer];obj!=null;obj=obj.next)
                    if(obj!=actor && enclosure(obj) && !obj.a(4096)) {
                        grid(obj);
                        if(Math.abs(tile[0]-x)<SIDE && Math.abs(tile[1]-y)<SIDE)return true;
                    }
            return occupants(actor,null)>CAPACITY;
        }
        return full(actor);
    }
    // APK cGame.vs/ys use a separate enclosure grid bit. The fence's full
    // inside area is not an obstacle for livestock or the player's paths.
    static void register(f actor) {
        if(!enclosure(actor))a.gf3PenNativeRegister(actor);
    }
    static void unregister(f actor) {
        if(!enclosure(actor))a.gf3PenNativeUnregister(actor);
    }
    // Match cGame.bv: reserve the destination of a walking animal as well
    // as the footprints of stationary animals.
    private static boolean occupied(f animal,int x,int y) {
        int left=x-(animal.w>>1),top=y-(animal.x>>1);
        for(int layer=0;layer<Math.min(2,f.heads.length);layer++)
            for(f other=f.heads[layer];other!=null;other=other.next){
                if(other==animal || !livestock(other) || other==a.placing)continue;
                if(other.D==1)grid(other.A,other.B);
                else grid(other);
                int ox=tile[0]-(other.w>>1),oy=tile[1]-(other.x>>1);
                if(left<ox+other.w && left+animal.w>ox &&
                   top<oy+other.x && top+animal.x>oy)return true;
            }
        return false;
    }

    // An outside-to-outside path may still cut through a corner of the pen.
    // Sample the crossed grid cells, including a long step after a slow frame.
    private static boolean crosses(int x,int y,int tx,int ty) {
        int dx=tx-x,dy=ty-y;
        int steps=Math.max(Math.abs(dx),Math.abs(dy));
        if(steps==0 || f.heads==null)return false;
        for(int layer=0;layer<Math.min(2,f.heads.length);layer++)
            for(f pen=f.heads[layer];pen!=null;pen=pen.next){
                if(!enclosure(pen) || pen==a.placing || pen.a(4096))continue;
                grid(pen);
                int left=tile[0],top=tile[1];
                boolean start=inside(x,y,left,top),end=inside(tx,ty,left,top);
                if(start!=end)return true;
                if(start || Math.max(x,tx)<left || Math.min(x,tx)>=left+SIDE ||
                   Math.max(y,ty)<top || Math.min(y,ty)>=top+SIDE)continue;
                for(int i=1;i<steps;i++)
                    if(inside(x+dx*i/steps,y+dy*i/steps,left,top))return true;
            }
        return false;
    }
    static boolean roamBlocked(f animal,int x,int y) {
        if(a.a(x,y,animal.w<<1,animal.x<<1))return true;
        if(!livestock(animal) || f.heads==null)return false;
        grid(animal);
        return crosses(tile[0],tile[1],x,y) || occupied(animal,x,y);
    }

    // The MIDP pathfinder can route around a solid object and leave the
    // enclosure even when both endpoints are inside. Validate each step.
    static void walk(f animal) {
        int r=animal.r,s=animal.s;
        animal.L();
        if(!livestock(animal) || animal==a.placing || animal.scripted)return;
        grid(r,s);
        int x=tile[0],y=tile[1];
        grid(animal);
        if(crosses(x,y,tile[0],tile[1])){
            animal.r=animal.A=r;
            animal.s=animal.B=s;
            // The native arrival branch now returns the animal to idle.
        }
    }
}
