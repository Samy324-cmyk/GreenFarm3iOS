import com.nokia.mid.ui.gestures.GestureEvent;
import com.nokia.mid.ui.gestures.GestureInteractiveZone;
import com.nokia.mid.ui.gestures.GestureListener;
import com.nokia.mid.ui.gestures.GestureRegistrationManager;

/** Optional listener loaded only on VMs offering Nokia gesture events. */
public final class GF3NokiaPinch implements GestureListener {
    public GF3NokiaPinch(){
        Object canvas=GF3Zoom.listenerCanvas;
        GestureInteractiveZone zone=new GestureInteractiveZone(GestureInteractiveZone.GESTURE_PINCH);
        if(GestureRegistrationManager.register(canvas,zone)){
            GestureRegistrationManager.setListener(canvas,this);
            GF3Fractional.useSheets=true;
        }
    }
    public void gestureAction(Object canvas,GestureInteractiveZone zone,GestureEvent event){
        if(canvas!=GF3Zoom.listenerCanvas || event.getType()!=GestureInteractiveZone.GESTURE_PINCH)return;
        int start=event.getPinchDistanceStarting();
        if(start>0){
            GF3Viewport.pinch((a)canvas,(float)event.getPinchDistanceCurrent()/start,
                event.getPinchCenterX(),event.getPinchCenterY(),
                event.getPinchCenterChangeX(),event.getPinchCenterChangeY());
        }else{
            // Manic leaves the Nokia pinch fields empty. Its generic event
            // carries the cumulative ratio, current centre and centre delta.
            GF3Viewport.pinch((a)canvas,event.getFlickDirection(),event.getStartX(),event.getStartY(),
                event.getDragDistanceX(),event.getDragDistanceY());
        }
    }
}
