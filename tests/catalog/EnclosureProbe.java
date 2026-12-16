import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Exercise both original enclosure rows in the running MIDP class loader. */
final class EnclosureProbe {
    static void check(ClassLoader loader)throws Exception {
        synchronized(Class.forName("GF3Presentation",false,loader)) {
            Class<?> game=Class.forName("a",true,loader), actor=Class.forName("f",true,loader);
            Class<?> helper=Class.forName("GF3Enclosures",true,loader);
            Method create=MarketProbe.method(game,"a",actor,int.class,int.class);
            Method toWorld=MarketProbe.method(game,"d",void.class,int[].class,int[].class);
            Method occupant=MarketProbe.method(helper,"occupants",int.class,actor,actor);
            Method owner=MarketProbe.method(helper,"owner",actor,actor);
            Method roam=MarketProbe.method(helper,"roamBlocked",boolean.class,actor,int.class,int.class);
            Method collision=MarketProbe.method(game,"a",boolean.class,actor);
            Method rawCollision=MarketProbe.method(game,"gf3PenNativeCollision",boolean.class,actor);
            Method register=MarketProbe.method(game,"a",void.class,actor);
            Method blocked=MarketProbe.method(game,"a",boolean.class,int.class,int.class,int.class,int.class);
            Method flags=MarketProbe.method(actor,"k",void.class,int.class);
            Field heads=MarketProbe.variable(actor,"a",Array.newInstance(actor,0).getClass());
            Field link=MarketProbe.variable(actor,"a",actor);
            Field r=MarketProbe.variable(actor,"r",int.class),s=MarketProbe.variable(actor,"s",int.class);
            Object[] originals=(Object[])heads.get(null);
            Object[] controlled=(Object[])Array.newInstance(actor,originals.length);
            try {
                for(int row=20;row<=21;row++) {
                    System.out.println("ENCLOSURE_STEP start "+row);
                    Object pen=create.invoke(null,3,row);
                    if(MarketProbe.variable(actor,"J",int.class).getInt(pen)!=1010+row-20 ||
                            MarketProbe.variable(actor,"F",int.class).getInt(pen)!=0)
                        throw new AssertionError("Original object/art row " + row);
                    Object newcomer=create.invoke(null,0,64);
                    int w=MarketProbe.variable(actor,"w",int.class).getInt(newcomer)<<1;
                    int h=MarketProbe.variable(actor,"x",int.class).getInt(newcomer)<<1;
                    int freeX=-1,freeY=-1;
                    for(int y=1;y<83 && freeX<0;y++)
                        for(int x=1;x<83 && freeX<0;x++) {
                            place(newcomer,toWorld,r,s,x+4,y+4);
                            if(!(Boolean)rawCollision.invoke(null,newcomer)
                                    && !(Boolean)blocked.invoke(null,x+4,y+4,w,h)
                                    && !(Boolean)blocked.invoke(null,x+12,y+4,w,h)) {
                                freeX=x;freeY=y;
                            }
                        }
                    if(freeX<0)throw new AssertionError("Could not find a clear farm tile");
                    int x=freeX,y=freeY;
                    System.out.println("ENCLOSURE_STEP grid "+x+","+y);
                    place(pen,toWorld,r,s,x,y);
                    place(newcomer,toWorld,r,s,x+4,y+4);
                    Object chain=pen;
                    Object[] animals=new Object[5];
                    int[] types={64,65,66,67,68};
                    for(int i=0;i<animals.length;i++)
                        animals[i]=create.invoke(null,0,types[i]);
                    link.set(pen,null);
                    for(int i=0;i<animals.length;i++) {
                        Object animal=animals[i];
                        place(animal,toWorld,r,s,x+3+(i%3),y+4+(i/3));
                        link.set(animal,chain);chain=animal;
                    }
                    controlled[0]=chain;heads.set(null,controlled);
                    System.out.println("ENCLOSURE_STEP check "+row);
                    if(owner.invoke(null,newcomer)!=pen || !(Boolean)collision.invoke(null,newcomer))
                        throw new AssertionError("Sixth animal allowed");
                    if((Integer)occupant.invoke(null,pen,null)!=5 ||
                            (Boolean)MarketProbe.method(helper,"full",boolean.class,actor).invoke(null,animals[0]))
                        throw new AssertionError("Moving an existing animal inside its full pen was blocked");
                    flags.invoke(animals[4],4096);
                    if((Integer)occupant.invoke(null,pen,null)!=4 || (Boolean)collision.invoke(null,newcomer))
                        throw new AssertionError("Stored animal still counted");
                    register.invoke(null,pen);
                    if((Boolean)rawCollision.invoke(null,newcomer))
                        throw new AssertionError("Fence footprint became a solid obstacle");
                    if(!(Boolean)roam.invoke(null,newcomer,x+4,y+4))
                        throw new AssertionError("Occupied animal tile accepted");
                    controlled[0]=pen;
                    if((Boolean)roam.invoke(null,newcomer,x+4,y+4)
                            || !(Boolean)roam.invoke(null,newcomer,x+12,y+4))
                        throw new AssertionError("Enclosure edge failed to restrict roaming");
                    Method walk=MarketProbe.method(helper,"walk",void.class,actor);
                    int[][] paths={{4,4,13,4},{-1,4,2,4},{-1,2,2,-1},{5,11,5,12},{4,0,4,-1}};
                    for(int[] path:paths){
                        place(newcomer,toWorld,r,s,x+path[0],y+path[1]);
                        int oldX=r.getInt(newcomer),oldY=s.getInt(newcomer);
                        int[] dest=new int[2];
                        toWorld.invoke(null,new int[]{x+path[2],y+path[3]},dest);
                        MarketProbe.variable(actor,"A",int.class).setInt(newcomer,dest[0]);
                        MarketProbe.variable(actor,"B",int.class).setInt(newcomer,dest[1]);
                        // Native L snaps to its target on a zero-speed step.
                        MarketProbe.variable(actor,"ao",int.class).setInt(newcomer,0);
                        walk.invoke(null,newcomer);
                        if(r.getInt(newcomer)!=oldX || s.getInt(newcomer)!=oldY)
                            throw new AssertionError("Animal crossed a fence: "+java.util.Arrays.toString(path));
                    }
                    place(newcomer,toWorld,r,s,x+4,y+4);
                    place(pen,toWorld,r,s,x+14,y);
                    if(owner.invoke(null,newcomer)!=null)
                        throw new AssertionError("Moving the enclosure did not recompute membership");
                    heads.set(null,originals);
                    System.out.println("ENCLOSURE row="+row+" capacity=5 overflow=blocked stored=excluded crossings=blocked");
                }
            } finally {heads.set(null,originals);}
            System.out.println("ENCLOSURES_OK");
        }
    }

    private static void place(Object obj,Method toWorld,Field r,Field s,int x,int y)throws Exception {
        int[] world=new int[2];
        toWorld.invoke(null,new int[]{x,y},world);
        r.setInt(obj,world[0]); s.setInt(obj,world[1]);
    }
}
