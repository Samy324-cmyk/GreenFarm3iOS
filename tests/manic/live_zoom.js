/* Measure the actual device LCD once per browser frame. Timing comes from
 * the browser. No JVM hooks, field writes or patches to the native canvas. */
window.liveZoom = (() => {
  const lcd=document.getElementById('canvas'), ctx=lcd.getContext('2d');
  const wait=ms=>new Promise(done=>setTimeout(done,ms));
  const clock=()=>performance.now();
  function point(identifier,x,y) {
    const b=lcd.getBoundingClientRect();
    const clientX=b.left+(479.5-y)*b.width/480,clientY=b.top+(x+.5)*b.height/800;
    return {identifier,target:lcd,clientX,clientY,pageX:clientX+scrollX,pageY:clientY+scrollY};
  }
  function send(type,touches,changedTouches) {
    const e=new Event(type,{bubbles:true,cancelable:true});
    Object.defineProperties(e,{touches:{value:touches},targetTouches:{value:touches},
                               changedTouches:{value:changedTouches}});
    lcd.dispatchEvent(e);
  }
  // A simultaneous 48 px pan allows distinct poses even while the final
  // percentage is quantized. Only the manor is sampled, not waving produce.
  const pair=t=>[point(1,340-23*t,270),point(2,540-73*t,270)];
  // Begin on clear grass, not on the ripe plants. Two horizontal round
  // trips, with the manor still intersecting the sample area at either end.
  const drag=t=>[point(1,580-90*(1-Math.abs(t*4%2-1)),379)];
  const sample=()=>ctx.getImageData(175,450,200,310).data;
  const pixel=(x,y)=>4*((x-450)*200+304-y);
  const original=sample();
  const templates=Array.from({length:26},(_,s)=>{
    const t=s/25, scale=1-.25*t, indices=[];
    for(let y=130;y<290;y+=6)for(let x=582;x<750;x+=6) {
      const u=Math.round(440+(x-440)*scale-48*t),v=Math.round(270+(y-270)*scale);
      indices.push(pixel(x,y),pixel(u,v));
    }
    return indices;
  });
  function score(bytes,indices) {
    let n=0;
    for(let i=0;i<indices.length;i+=2){
      const a=indices[i],b=indices[i+1];
      if(Math.abs(original[a]-bytes[b])<45 && Math.abs(original[a+1]-bytes[b+1])<45 &&
         Math.abs(original[a+2]-bytes[b+2])<45)n++;
    }
    return 2*n/indices.length;
  }
  function changed(a,b,pinch) {
    let n=0, count=0;
    for(let x=492;x<(pinch?690:550);x+=4)for(let y=157;y<269;y+=4) {
      const i=pixel(x,y);
      if(Math.abs(a[i]-b[i])>16 || Math.abs(a[i+1]-b[i+1])>16 ||
         Math.abs(a[i+2]-b[i+2])>16)n++;
      count++;
    }
    return n/count;
  }
  async function run({pinch,duration}) {
    const frames=[], moves=[], path=pinch?pair:drag;
    let tips=path(0);
    send('touchstart',[tips[0]],[tips[0]]);
    await wait(50);
    if(pinch)send('touchstart',tips,[tips[1]]);
    await wait(40);
    let prior=sample(), released=null, stop=false, matched=false, frame;
    const start=clock();
    function read() {
      const now=clock(), bytes=sample(), delta=changed(prior,bytes,pinch);
      let estimate=null, best=0, target=0;
      if(pinch) {
        target=score(bytes,templates[25]);
        if(delta>=.02) {
          for(let i=0;i<templates.length;i++){
            const s=score(bytes,templates[i]);
            if(s>best){estimate=100-i;best=s;}
          }
        }
        if(released!==null && target>.65)matched=true;
      }
      // The compositor may briefly use a full-size camera internally. Only
      // compare logical camera positions at the same magnification.
      const pose=frames.length%5===0 ? gf3Zoom.state() : null;
      const camera=pose && pose.zoom===75 ? pose.camera : null;
      frames.push({ms:now-start,delta,estimate,best,target,camera,cost:clock()-now});
      prior=bytes;
      if(!stop)frame=requestAnimationFrame(read);
    }
    frame=requestAnimationFrame(read);
    for(;;) {
      // setTimeout(16) can run at 30 Hz on WebKit. Schedule one move per
      // refresh so the input itself does not limit 60 Hz presentation.
      await new Promise(requestAnimationFrame);
      const elapsed=clock()-start,t=Math.min(1,elapsed/duration);
      tips=path(t);
      moves.push([elapsed,t]);
      send('touchmove',tips,tips);
      if(t>=1)break;
    }
    await wait(18);
    released=clock()-start;
    if(pinch){send('touchend',[tips[0]],[tips[1]]);await wait(22);}
    send('touchend',[],[tips[0]]);
    while(pinch && !matched && clock()-start-released<22000)await wait(30);
    await wait(120);
    stop=true;
    cancelAnimationFrame(frame);
    return {frames,moves,released};
  }
  return {run};
})();
