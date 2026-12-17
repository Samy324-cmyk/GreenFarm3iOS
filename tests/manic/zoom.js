/* Send contacts to Manic's LCD. Observe the MIDlet without calling its zoom
 * methods or changing its fields, browser scaling or native event handlers. */
window.gf3Zoom = (() => {
  const canvas=document.getElementById("canvas");
  const game=CLASSES.getClass("a"), actor=CLASSES.getClass("f");
  const rt=[...J2ME.RuntimeTemplate.all].find(r=>r.staticObjectAddresses[game.id]);
  const offset=(cls,name,type)=>cls.getFieldByName(J2ME.toUTF8(name),J2ME.toUTF8(type),false).byteOffset;
  const perf=CLASSES.getClass("GF3Presentation");
  const renderer=CLASSES.getClass("GF3Camera");
  const field=(cls,name,type)=>i32[(rt.staticObjectAddresses[cls.id]+offset(cls,name,type))>>>2];
  function state() {
    const pos=field(game,"c","Lf;");
    // WebKit can yield halfway through a render. In that interval the
    // engine is drawing the overscan buffer, not the logical viewport.
    const drawing=field(renderer,"projecting","I");
    return {zoom:drawing?field(renderer,"lastZoom","I"):field(game,"B","I"),screen:gf3Scenes.state().screen,
            ticks:field(perf,"ticks","I"),
            camera:drawing?[field(renderer,"lastX","I"),field(renderer,"lastY","I")]:
              [i32[(pos+offset(actor,"r","I"))>>>2],i32[(pos+offset(actor,"s","I"))>>>2]]};
  }
  const read=()=>canvas.getContext("2d").getImageData(0,0,480,800).data;
  const original=read(), home=state();
  // Check that the actual pixels of the manor followed the projection. The
  // LCD can be a full paint behind the camera field during a costly redraw.
  function manorScore() {
    const pixels=read(), now=state(), scale=now.zoom/home.zoom;
    let good=0,total=0;
    for(let x=580;x<760;x+=2)for(let y=120;y<292;y+=2) {
      const u=Math.round((x+home.camera[0])*scale)-now.camera[0];
      const v=Math.round((y+home.camera[1])*scale)-now.camera[1];
      const src=4*(480*x+479-y),dst=4*(480*u+479-v);
      if(Math.max(...[0,1,2].map(i=>Math.abs(original[src+i]-pixels[dst+i])))<45)good++;
      total++;
    }
    return good/total;
  }
  const wait=ms=>new Promise(done=>setTimeout(done,ms));
  function point(identifier,x,y) {
    // The MIDlet draws its 800 x 480 world in a rotated, letterboxed LCD.
    const rect=canvas.getBoundingClientRect();
    const scale=Math.min(canvas.width/480,canvas.height/800);
    const u=(canvas.width-480*scale)/2+(479.5-y)*scale;
    const v=(canvas.height-800*scale)/2+(x+0.5)*scale;
    const clientX=rect.left+u*rect.width/canvas.width,clientY=rect.top+v*rect.height/canvas.height;
    return {identifier,target:canvas,clientX,clientY,pageX:clientX+scrollX,pageY:clientY+scrollY};
  }
  function send(kind,touches,changedTouches) {
    const event=new Event(kind,{bubbles:true,cancelable:true});
    Object.defineProperties(event,{touches:{value:touches},targetTouches:{value:touches},
                                  changedTouches:{value:changedTouches}});
    canvas.dispatchEvent(event);
  }
  async function pinch(ratio,firstUp,dx=0,dy=0) {
    const trace=[];
    // Start over the produce stand. A stray first release opens its menu.
    const pair=t=>{
      const x=440+dx*t,y=270+dy*t,span=100*(1+(ratio-1)*t);
      return [point(1,x-span,y),point(2,x+span,y)];
    };
    let both=pair(0);
    send("touchstart",[both[0]],[both[0]]);
    await wait(40);
    send("touchstart",both,[both[1]]);
    for(let i=1;i<=6;i++){
      await wait(110);
      both=pair(i/6);
      send("touchmove",both,both);
      trace.push(state());
    }
    await wait(120);
    trace.push(state());
    // Manic promotes the second contact to a new pen when the first lifts.
    const [up,remaining]=firstUp?both:[both[1],both[0]];
    send("touchend",[remaining],[up]);
    await wait(45);
    send("touchend",[],[remaining]);
    return trace;
  }
  function sidingIntact() {
    // The joints in both grey walls used to leak one row of green grass
    // at 75%. Follow the camera if its origin rounded by one pixel.
    const pixels=read(), [cx,cy]=state().camera;
    for(const [x,y,width] of [[598,229,21],[657,260,36]]) {
      const u=x+1207-cx,v=y+275-cy;
      for(let row=v-1;row<=v+1;row++) {
        let grass=0;
        for(let col=u;col<u+width;col++) {
          const i=4*(480*col+479-row);
          if(pixels[i+1]-pixels[i+2]>75)grass++;
        }
        if(2*grass>=width)return false;
      }
    }
    return true;
  }
  return {state,pinch,manorScore,sidingIntact};
})();
