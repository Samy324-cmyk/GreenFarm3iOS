import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.recompile.mobile.Mobile;

/** Inspect one copied profile without relying on emulator-specific RMS filenames. */
final class UpgradeProbe {
    private static Class<?> game, actor;

    private static Object get(Class<?> cls,Object receiver,String name,Class<?> result)throws Exception {
        return MarketProbe.field(cls,receiver,name,result);
    }
    private static Object call(String name,Class<?> result,Class<?>[] types,Object... arguments)throws Exception {
        return MarketProbe.method(game,name,result,types).invoke(null,arguments);
    }
    private static int number(String name)throws Exception {
        return (Integer)call(name,int.class,new Class<?>[0]);
    }

    private static Object place(int type,int row)throws Exception {
        Object point=call("a",actor,new Class<?>[]{int.class,int.class},type,row);
        call("a",void.class,new Class<?>[]{actor,boolean.class},point,false);
        call("fI",void.class,new Class<?>[0]);
        return point;
    }

    static void run(boolean seed)throws Exception {
        ClassLoader loader=Mobile.getPlatform().loader;
        game=Class.forName("a",true,loader);
        actor=Class.forName("f",true,loader);
        Class<?> dogNames=Class.forName("GF3PetNames",true,loader);
        Class<?> presentation=Class.forName("GF3Presentation",true,loader);
        synchronized(presentation){
            if(number("a")!=17)throw new AssertionError("Farm was not open when checking the save");
            if(seed){
                // Prepare a high-level fixture using the OLD game's actual
                // methods and RecordStore writer, never a user's save.
                int[] done=(int[])get(game,null,"cc",int[].class);
                for(int i=0;i<7;i++)done[297+i]=new int[]{9297,9299,9301,9302,9303,9304,9305}[i];
                call("X",void.class,new Class<?>[]{int.class},43);
                call("Y",void.class,new Class<?>[]{int.class},121);
                call("W",void.class,new Class<?>[]{int.class},87);
                Object pet=place(0,72);
                Object hive=place(2,22), tree=place(2,12);
                Object wind=place(3,20), flowers=place(3,21);
                if((Integer)get(actor,hive,"J",int.class)!=3022 ||
                        (Integer)get(actor,tree,"J",int.class)!=3012 ||
                        (Integer)get(actor,wind,"J",int.class)!=1010 ||
                        (Integer)get(actor,flowers,"J",int.class)!=1011)
                    throw new AssertionError("Expected an apiary, apple tree and both fence types");
                MarketProbe.variable(dogNames,"pending",actor).set(null,null);
                ((String[])get(dogNames,null,"names",String[].class))[2]="Sol";
                Class<?> dogs=Class.forName("GF3Dogs",true,loader);
                MarketProbe.method(dogs,"finishToy",void.class,actor,int.class,int.class).invoke(null,pet,48,2);
                MarketProbe.method(presentation,"saveNow",void.class).invoke(null);
                System.out.println("UPGRADE_SEEDED");
                return;
            }
            int[] ids=((int[])get(game,null,"bD",int[].class)).clone();
            int[] statuses=((int[])get(game,null,"cb",int[].class)).clone();
            // Compare ordinary missions. The new diary card is a projection,
            // and may occupy a visible slot without replacing its saved data.
            try {
                Class<?> diary=Class.forName("GF3WatermillJournal",true,loader);
                int[] displaced=(int[])get(diary,null,"displaced",int[].class);
                for(int i=0;i<ids.length;i++) {
                    if(!(Boolean)MarketProbe.method(diary,"owns",boolean.class,int.class).invoke(null,ids[i]))continue;
                    if(displaced!=null) {ids[i]=displaced[0];statuses[i]=displaced[2];}
                    else {
                        System.arraycopy(ids,i+1,ids,i,ids.length-i-1);
                        System.arraycopy(statuses,i+1,statuses,i,statuses.length-i-1);
                        ids[ids.length-1]=-1;statuses[statuses.length-1]=0;
                    }
                    break;
                }
            } catch(ClassNotFoundException historicalBuild) {}
            Object[] layers=(Object[])get(actor,null,"a",Array.newInstance(actor,0).getClass());
            List<String> farm=new ArrayList<>();
            for(int layer=0;layer<2;layer++){
                for(Object f=layers[layer];f!=null;f=get(actor,f,"a",actor)){
                    int kind=(Integer)get(actor,f,"q",int.class);
                    if((kind==49 || kind==50 || kind==52 || kind==54) &&
                            (Boolean)MarketProbe.method(actor,"a",boolean.class,int.class).invoke(f,512)){
                        int id=(Integer)get(actor,f,"J",int.class);
                        if(id!=2073 && id!=2074){
                            // Livestock walks on its own. Fixed objects must
                            // keep their saved world position, not only exist.
                            farm.add(kind+":"+id+(kind==54?"":"@"+
                                get(actor,f,"r",int.class)+","+get(actor,f,"s",int.class)));
                        }
                    }
                }
            }
            Collections.sort(farm);
            System.out.println("UPGRADE level="+number("f")+" xp="+number("x")+
                " coins="+number("d")+" bills="+number("e"));
            System.out.println("UPGRADE slots="+Arrays.toString(ids)+"/"+Arrays.toString(statuses));
            System.out.println("UPGRADE journal="+Arrays.toString((int[])get(game,null,"cc",int[].class)));
            System.out.println("UPGRADE silo="+Arrays.toString((int[])get(game,null,"G",int[].class)));
            System.out.println("UPGRADE inventory="+Arrays.deepToString((int[][])get(game,null,"j",int[][].class)));
            System.out.println("UPGRADE farm="+farm);
            System.out.println("UPGRADE dogNames="+Arrays.toString((String[])get(dogNames,null,"names",String[].class)));
            Class<?> doghouse=Class.forName("GF3Doghouse",true,loader);
            Object dog=MarketProbe.method(doghouse,"resident",actor,actor).invoke(null,new Object[]{null});
            if(dog!=null){
                Class<?> dogs=Class.forName("GF3Dogs",true,loader);
                System.out.println("UPGRADE dogXP="+MarketProbe.method(dogs,"xp",int.class,actor).invoke(null,dog));
            }else System.out.println("UPGRADE dogXP=none");
        }
    }
}
