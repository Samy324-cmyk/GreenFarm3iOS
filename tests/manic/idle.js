/* Observe the level-three farm on Manic's LCD. Timing and pixel readback use
 * separate passes. Only the walk pass sends touches. No game fields change
 * through this observer, and no browser frame counts as an LCD presentation. */
() => {
  const lcd=document.getElementById('canvas'), ctx=lcd.getContext('2d');
  if(lcd.width!==480 || lcd.height!==800)throw Error('Expected the native 480x800 LCD');
  const sample=()=>ctx.getImageData(0,0,480,800).data;
  const perf=CLASSES.getClass('GF3Presentation'), f=CLASSES.getClass('f');
  const rt=[...J2ME.RuntimeTemplate.all].find(r=>r.staticObjectAddresses[perf.id]);
  const offset=(cls,name,type)=>cls.getFieldByName(J2ME.toUTF8(name),J2ME.toUTF8(type),false).byteOffset;
  const read=(p,index)=>i32[(p+index)>>>2];
  const ticks=offset(perf,'ticks','I'), layers=offset(f,'a','[Lf;'),next=offset(f,'a','Lf;');
  const [r,s,q]=['r','s','q'].map(n=>offset(f,n,'I'));
  function actors(camera,scale){
    const result={};
    const ids=J2ME.getArrayFromAddr(read(rt.staticObjectAddresses[f.id],layers));
    for(let p of ids){
      for(let i=0;p && i<4096;i++,p=read(p,next)){
        const kind=read(p,q);
        if(kind===42 || kind===54 || kind===34){
          const x=read(p,r),y=read(p,s);
          const u=x*scale-camera[0],v=y*scale-camera[1];
          if(u>=0 && u<800 && v>=0 && v<480)result[kind]=[x,y];
        }
      }
    }
    return result;
  }
  // Compare RGB at every second pixel of the native, rotated LCD. Ignore
  // one-pixel noise and never add up changes from overlapping regions.
  function changed(a,b,x0,y0,x1,y1) {
    let count=0;
    for(let x=Math.max(0,x0>>1);x<Math.min(400,x1>>1);x++){
      for(let y=Math.max(0,y0>>1);y<Math.min(240,y1>>1);y++){
        const p=4*(960*x+479-2*y);
        if(Math.abs(a[p]-b[p])>12 || Math.abs(a[p+1]-b[p+1])>12 ||
           Math.abs(a[p+2]-b[p+2])>12)count++;
      }
    }
    return count;
  }
  const wait=ms=>new Promise(done=>setTimeout(done,ms));
  window.measureIdle = async ({duration,visual,walk,home})=>{
    const {zoom,camera}=gf3Zoom.state(),scale=zoom/100;
    const xs=x=>(x+home.camera[0])*scale-camera[0];
    const ys=y=>(y+home.camera[1])*scale-camera[1];
    const frames=[],touches=[];
    let prior=visual?sample():null,previous=actors(camera,scale),error;
    if(!previous[42] || !previous[54])throw Error('Level-three farmer or cow missing');
    const start=performance.now(),draw=ctx.drawImage;
    ctx.drawImage=function(...args){
      const value=draw.apply(this,args);
      if(error)return value;
      try{
        const now=performance.now();
        const frame={ms:now-start,tick:read(rt.staticObjectAddresses[perf.id],ticks)};
        if(visual){
          const bytes=sample(),pose=actors(camera,scale);
          const diff=(x,y,X,Y)=>changed(prior,bytes,x,y,X,Y);
          const around=(kind,w,h,below)=>{
            const p=pose[kind],last=previous[kind]||p;
            if(!p)return 0;
            return diff((Math.min(p[0],last[0])-w)*scale-camera[0],
                        (Math.min(p[1],last[1])-h)*scale-camera[1],
                        (Math.max(p[0],last[0])+w)*scale-camera[0],
                        (Math.max(p[1],last[1])+below)*scale-camera[1]);
          };
          frame.changed={
            farm:diff(90,90,740,396)+diff(110,396,680,480),
            farmer:around(42,32,84,8),cow:around(54,55,68,16),
            crops:diff(xs(218),ys(352),xs(480),ys(470)),
            feedBubble:diff(xs(153),ys(135),xs(230),ys(207)),
            ducks:around(34,112,64,55)
          };
          frame.farmer=pose[42];frame.cow=pose[54];
          frame.ducks=!!pose[34];
          prior=bytes;previous=pose;
          frame.cost=performance.now()-now;
        }
        frames.push(frame);
      }catch(e){error=String(e);}
      return value;
    };
    try{
      if(walk){
        // Open grass below the manor. The first tap brings the farmer out
        // from behind the stand. Subsequent short trips stay on this plot.
        for(let i=0;i<10;i++){
          const x=i%2===0?580:605,y=379;
          const tap=[Math.round(479-ys(y)),Math.round(xs(x))];
          touches.push({ms:performance.now()-start,tap});
          await gf3Scenes.press({tap});
          await wait(i===0?930:240);
        }
      }else await wait(duration);
    }finally{ctx.drawImage=draw;}
    if(error)throw Error(error);
    return {frames,durationMs:performance.now()-start,touches,zoom,camera};
  };
}
