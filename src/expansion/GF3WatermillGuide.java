/** Borrow the stock blue, animated world guide without replacing its owner. */
final class GF3WatermillGuide {
    private static f owned, anchor;
    private static int offsetX, offsetY;

    private GF3WatermillGuide() {}

    static boolean point(f target,int dx,int dy) {
        if(target==null) {clear();return false;}
        if(a.F!=0 || a.C!=-1 || a.a()!=17 || a.guideControl!=-1 ||
                a.guideTarget!=null && a.guideTarget!=owned) {
            clear();
            return false;
        }
        if(a.controls==null || a.controls[1]==null || a.controls[1].length<=9)return false;
        // Don't restart clip 3 each tick. The stock projector follows the
        // target's world position, pan and zoom on every frame.
        if(a.guideTarget!=target || dx!=offsetX || dy!=offsetY || a.controls[1][9][10]!=1){
            a.a(target,dx,dy);
            owned=target;offsetX=dx;offsetY=dy;
        }
        return true;
    }

    static boolean pointAt(f landmark,int worldDx,int worldDy,int lift) {
        if(landmark==null){clear();return false;}
        // A plain actor object is never inserted in a farm layer or saved.
        // fQ only reads its r/s coordinates, independent of sprite or type.
        if(anchor==null)anchor=new f();
        anchor.r=landmark.r+worldDx;
        anchor.s=landmark.s+worldDy;
        return point(anchor,0,-lift);
    }

    static void clear() {
        if(owned!=null && a.guideTarget==owned && a.guideControl==-1)a.clearGuide();
        owned=null;
    }
}
