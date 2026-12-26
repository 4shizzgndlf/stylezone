const {spawn,execFileSync}=require("child_process");
const ff=require("path").resolve("target/hero-tools/node_modules/@ffmpeg-installer/win32-x64/ffmpeg.exe");
const w=1536,h=864;
async function render(name){
 const front=name==="front",path="src/main/resources/static/images/"+name;
 const base=execFileSync(ff,["-loglevel","error","-i",path+".jpg","-vf","scale=1536:864","-pix_fmt","rgb24","-f","rawvideo","-"],{maxBuffer:8000000});
 const p=spawn(ff,["-loglevel","error","-y","-f","rawvideo","-pix_fmt","rgb24","-s","1536x864","-r","24","-i","-","-c:v","libx264","-preset","veryfast","-crf","19","-pix_fmt","yuv420p","-movflags","+faststart",path+".mp4"],{stdio:["pipe","ignore","inherit"]});
 const drops=Array.from({length:front?1050:140},()=>[Math.random()*w,Math.random()*h,Math.random()]);
 for(let f=0;f<168;f++){
  const frame=Buffer.from(base),t=f/168;
  const glow=Array.from({length:w},(_,x)=>Math.exp(-((x/w-1.6*t+.3)**2)*55));
  for(let y=0;y<h;y++){
   let amount=(front?32:22)*Math.exp(-((y/h-.68)**2)*12);
   for(let x=0,i=y*w*3;x<w;x++,i+=3){
    const l=glow[x]*amount;
    frame[i]=Math.min(255,frame[i]+l);
    frame[i+1]=Math.min(255,frame[i+1]+l*.79);
    frame[i+2]=Math.min(255,frame[i+2]+l*.54);
   }
  }
  for(const [a,b,z] of drops){
    const x=(a+(front?1:-1)*t*w+w)%w, y=(b+h*t*(front?Math.round(6+z*9):1))%h;
    for(let j=0;j<(front?6+z*19:2);j++){
     const i=(Math.floor(y+j)*w+Math.floor(x+j*.105))*3;
     for(let c=0;c<3;c++)frame[i+c]=Math.min(255,frame[i+c]+z*(front?32:60));
    }
  }
  if(!p.stdin.write(frame))await require("events").once(p.stdin,"drain");
 }
 p.stdin.end();
 console.log(name,await require("events").once(p,"exit"));
}
render("front");render("inside");
