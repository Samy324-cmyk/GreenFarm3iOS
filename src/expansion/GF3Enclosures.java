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
    private static void grid(f actor) {
        world[0]=actor.r; world[1]=actor.s;
        a.c(world,tile);
    }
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
    // APK s1.u only chooses a roaming destination in the same enclosure.
    // This native call is the random idle movement branch, not feeding,
    // manual farm edits, guided pet movement or combat pathfinding.
    static boolean roamBlocked(f animal,int x,int y) {
        if(a.a(x,y,animal.w<<1,animal.x<<1))return true;
        return livestock(animal) && owner(animal)!=at(x,y);
    }
}
