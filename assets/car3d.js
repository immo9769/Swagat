(function(global){
'use strict';

// Realistic 3D Car Profiles: Maruti Ritz, Honda City, Toyota Innova, Maruti Swift, Mahindra Thar, Toyota Fortuner
var MODELS={
  ritz:{
    name:'Maruti Suzuki Ritz',
    w:1.78, len:3.75, clearance:0.17, wheelR:0.32, wheelZ:[1.18,-1.18],
    // Side profile: [z, y] from front bumper to rear bumper
    profile:[[1.88,0.22],[1.85,0.48],[1.62,0.58],[1.05,0.68],[0.52,1.22],[-0.15,1.46],[-1.15,1.40],[-1.68,0.82],[-1.86,0.52],[-1.88,0.22]],
    beltY:0.74, roofRails:false, spareWheel:false
  },
  city:{
    name:'Honda City',
    w:1.82, len:4.45, clearance:0.16, wheelR:0.34, wheelZ:[1.36,-1.36],
    profile:[[2.22,0.20],[2.18,0.44],[1.85,0.54],[1.15,0.64],[0.55,1.18],[-0.15,1.36],[-0.95,1.28],[-1.65,0.82],[-2.18,0.74],[-2.22,0.20]],
    beltY:0.70, roofRails:false, spareWheel:false
  },
  innova:{
    name:'Toyota Innova',
    w:1.92, len:4.65, clearance:0.20, wheelR:0.38, wheelZ:[1.42,-1.42],
    profile:[[2.32,0.24],[2.28,0.58],[1.95,0.70],[1.22,0.82],[0.65,1.42],[-0.20,1.66],[-1.75,1.60],[-2.18,1.02],[-2.30,0.62],[-2.32,0.24]],
    beltY:0.86, roofRails:true, spareWheel:false
  },
  swift:{
    name:'Maruti Swift',
    w:1.80, len:3.85, clearance:0.16, wheelR:0.33, wheelZ:[1.22,-1.22],
    profile:[[1.92,0.20],[1.88,0.46],[1.62,0.56],[1.05,0.66],[0.48,1.18],[-0.20,1.40],[-1.25,1.32],[-1.75,0.80],[-1.90,0.50],[-1.92,0.20]],
    beltY:0.72, roofRails:false, spareWheel:false
  },
  thar:{
    name:'Mahindra Thar',
    w:1.94, len:4.05, clearance:0.26, wheelR:0.43, wheelZ:[1.32,-1.32],
    profile:[[2.02,0.30],[1.98,0.72],[1.78,0.84],[1.05,0.90],[0.78,1.64],[-0.20,1.76],[-1.78,1.74],[-1.96,1.05],[-2.00,0.68],[-2.02,0.30]],
    beltY:0.94, roofRails:false, spareWheel:true
  },
  fortuner:{
    name:'Toyota Fortuner',
    w:1.98, len:4.75, clearance:0.24, wheelR:0.42, wheelZ:[1.45,-1.45],
    profile:[[2.38,0.28],[2.34,0.66],[2.02,0.78],[1.25,0.90],[0.68,1.52],[-0.25,1.74],[-1.85,1.66],[-2.25,1.08],[-2.35,0.68],[-2.38,0.28]],
    beltY:0.92, roofRails:true, spareWheel:false
  }
};

function hexToRgb(hex){
  hex=String(hex||'#AEB6C2').replace('#','');
  if(hex.length===3)hex=hex[0]+hex[0]+hex[1]+hex[1]+hex[2]+hex[2];
  var n=parseInt(hex,16)||0;
  return [(n>>16)&255,(n>>8)&255,n&255];
}

function shade(rgb,k,spec){
  var r=Math.min(255,Math.max(0,Math.round(rgb[0]*k+spec)));
  var g=Math.min(255,Math.max(0,Math.round(rgb[1]*k+spec)));
  var b=Math.min(255,Math.max(0,Math.round(rgb[2]*k+spec)));
  return 'rgb('+r+','+g+','+b+')';
}

function buildRealisticMesh(m){
  var hw=m.w/2;
  var p=m.profile;
  var faces=[];

  function quad(a,b,c,d,type,n){
    faces.push({pts:[a,b,c,d],type:type,n:n||[0,1,0]});
  }

  // Extrude smooth profile across width with shoulder taper
  for(var i=0;i<p.length-1;i++){
    var z0=p[i][0], y0=p[i][1];
    var z1=p[i+1][0], y1=p[i+1][1];
    var t0=y0>m.beltY?0.82:0.96;
    var t1=y1>m.beltY?0.82:0.96;
    var isGlass=(i===3||i===6); // windshield & rear window
    var type=isGlass?'glass':'paint';

    // Top/center strip
    quad([-hw*t0,y0,z0],[hw*t0,y0,z0],[hw*t1,y1,z1],[-hw*t1,y1,z1],type,[0,0.8,0.2]);
    // Left & Right side panels
    [-1,1].forEach(function(s){
      var x0=s*hw*t0, x1=s*hw*t1;
      var xb=s*hw*0.98;
      if(y0>m.beltY && y1>m.beltY){
        // Side window
        quad([x0,y0,z0],[x1,y1,z1],[s*hw*0.95,m.beltY,z1],[s*hw*0.95,m.beltY,z0],'glass',[s,0.2,0]);
      }else{
        // Lower body side
        quad([xb,m.clearance,z0],[xb,m.clearance,z1],[x1,y1,z1],[x0,y0,z0],'paint',[s,0.1,0]);
      }
    });
  }

  // Front & Rear bumpers
  var fz=p[0][0], fy=p[0][1];
  quad([-hw*0.94,m.clearance,fz],[hw*0.94,m.clearance,fz],[hw*0.94,fy,fz],[-hw*0.94,fy,fz],'trim',[0,0,1]);
  // Grille
  quad([-hw*0.52,m.clearance+0.06,fz+0.02],[hw*0.52,m.clearance+0.06,fz+0.02],[hw*0.48,fy+0.12,fz+0.01],[-hw*0.48,fy+0.12,fz+0.01],'dark',[0,0,1]);

  var rz=p[p.length-1][0], ry=p[p.length-1][1];
  quad([hw*0.94,m.clearance,rz],[-hw*0.94,m.clearance,rz],[-hw*0.94,ry,rz],[hw*0.94,ry,rz],'trim',[0,0,-1]);

  // Side mirrors
  [-1,1].forEach(function(s){
    var mz=p[3][0]-0.15, my=m.beltY+0.05;
    quad([s*hw*0.95,my,mz],[s*(hw+0.14),my+0.03,mz-0.06],[s*(hw+0.14),my+0.11,mz-0.06],[s*hw*0.95,my+0.08,mz],'paint',[s,0,0]);
  });

  // Roof rails for SUV/MPV
  if(m.roofRails){
    [-1,1].forEach(function(s){
      var rx=s*hw*0.72, ry=p[5][1]+0.03;
      quad([rx,ry,p[4][0]],[rx+s*0.04,ry,p[4][0]],[rx+s*0.04,ry,p[6][0]],[rx,ry,p[6][0]],'trim',[0,1,0]);
    });
  }

  return faces;
}

function Car3D(canvas, opts){
  this.canvas=canvas;
  this.ctx=canvas.getContext('2d');
  this.opts=opts||{};
  this.yaw=0.62;
  this.pitch=0.18;
  this.velYaw=0;
  this.autoSpin=true;
  this.lights=false;
  this.t=0;
  this.drag=false;
  this.lastX=0;
  this.lastY=0;
  this._bind();
}

Car3D.prototype._bind=function(){
  var self=this, c=this.canvas;
  function down(x,y){self.drag=true;self.lastX=x;self.lastY=y;self.velYaw=0;}
  function move(x,y){
    if(!self.drag)return;
    var dx=x-self.lastX, dy=y-self.lastY;
    self.yaw+=dx*0.012;
    self.pitch=Math.max(0.04,Math.min(0.58,self.pitch+dy*0.008));
    self.velYaw=dx*0.008;
    self.lastX=x;self.lastY=y;
  }
  function up(){self.drag=false;}
  c.addEventListener('mousedown',function(e){down(e.clientX,e.clientY);});
  window.addEventListener('mousemove',function(e){move(e.clientX,e.clientY);});
  window.addEventListener('mouseup',up);
  c.addEventListener('touchstart',function(e){if(e.touches.length){down(e.touches[0].clientX,e.touches[0].clientY);}},{passive:true});
  c.addEventListener('touchmove',function(e){if(e.touches.length){move(e.touches[0].clientX,e.touches[0].clientY);}},{passive:true});
  c.addEventListener('touchend',up);
};

Car3D.prototype.setOptions=function(opts){
  for(var k in opts)this.opts[k]=opts[k];
};

Car3D.prototype.project=function(p,w,h,scale){
  var cy=Math.cos(this.yaw), sy=Math.sin(this.yaw);
  var cp=Math.cos(this.pitch), sp=Math.sin(this.pitch);
  var x1=p[0]*cy - p[2]*sy;
  var z1=p[0]*sy + p[2]*cy;
  var y2=p[1]*cp - z1*sp;
  var z2=p[1]*sp + z1*cp;
  var dist=6.8;
  var f=dist/(dist+z2);
  return [w/2 + x1*scale*f, h*0.61 - y2*scale*f, z2, f];
};

Car3D.prototype.render=function(){
  var c=this.canvas, ctx=this.ctx;
  var dpr=window.devicePixelRatio||1;
  var rect=c.getBoundingClientRect();
  if(!rect.width||!rect.height)return;
  var W=Math.round(rect.width*dpr), H=Math.round(rect.height*dpr);
  if(c.width!==W||c.height!==H){c.width=W;c.height=H;}
  ctx.clearRect(0,0,W,H);

  this.t+=0.03;
  if(!this.drag){
    if(Math.abs(this.velYaw)>0.0005){this.yaw+=this.velYaw;this.velYaw*=0.94;}
    else if(this.autoSpin){this.yaw+=0.006;}
  }

  var m=MODELS[this.opts.model]||MODELS.ritz;
  var paintRgb=hexToRgb(this.opts.paint||'#AEB6C2');
  var accentRgb=hexToRgb(this.opts.accent||'#FFC53D');
  var scale=Math.min(W,H)*0.21;

  // Studio floor shadow & animated underglow
  var gx=W/2, gy=H*0.66;
  var glowR=scale*2.45;
  var grd=ctx.createRadialGradient(gx,gy,glowR*0.1,gx,gy,glowR);
  var pulse=0.20+0.07*Math.sin(this.t*1.6);
  grd.addColorStop(0,'rgba('+accentRgb[0]+','+accentRgb[1]+','+accentRgb[2]+','+(this.lights?pulse*1.6:pulse*0.55)+')');
  grd.addColorStop(0.55,'rgba(0,0,0,0.55)');
  grd.addColorStop(1,'rgba(0,0,0,0)');
  ctx.fillStyle=grd;
  ctx.beginPath();
  ctx.ellipse(gx,gy,glowR,glowR*0.28,0,0,Math.PI*2);
  ctx.fill();

  var allFaces=buildRealisticMesh(m);
  var self=this;
  var projected=allFaces.map(function(f){
    var pts=f.pts.map(function(p){return self.project(p,W,H,scale);});
    var avgZ=(pts[0][2]+pts[1][2]+pts[2][2]+pts[3][2])/4;
    return {pts:pts, z:avgZ, type:f.type};
  });

  projected.sort(function(a,b){return b.z - a.z;});
  var sheen=Math.sin(this.t*1.1 + this.yaw*2)*0.5+0.5;

  projected.forEach(function(f){
    var pts=f.pts;
    ctx.beginPath();
    ctx.moveTo(pts[0][0],pts[0][1]);
    ctx.lineTo(pts[1][0],pts[1][1]);
    ctx.lineTo(pts[2][0],pts[2][1]);
    ctx.lineTo(pts[3][0],pts[3][1]);
    ctx.closePath();

    var light=0.48 + 0.42*Math.sin(self.yaw + f.z*0.25);
    if(f.type==='paint'){
      var minY=Math.min(pts[0][1],pts[1][1],pts[2][1],pts[3][1]);
      var maxY=Math.max(pts[0][1],pts[1][1],pts[2][1],pts[3][1]);
      var cg=ctx.createLinearGradient(0,minY,0,maxY+1);
      cg.addColorStop(0,shade(paintRgb, light+0.15, sheen*42));
      cg.addColorStop(0.5,shade(paintRgb, light, sheen*18));
      cg.addColorStop(1,shade(paintRgb, light*0.72, 0));
      ctx.fillStyle=cg;
      ctx.strokeStyle='rgba(255,255,255,0.12)';
    }else if(f.type==='glass'){
      ctx.fillStyle='rgba(14,26,48,0.88)';
      ctx.strokeStyle='rgba(190,225,255,0.38)';
    }else if(f.type==='trim'){
      ctx.fillStyle='rgb(24,28,36)';
      ctx.strokeStyle='rgba(255,255,255,0.08)';
    }else{
      ctx.fillStyle='rgb(12,14,20)';
      ctx.strokeStyle='rgba(255,255,255,0.06)';
    }
    ctx.lineWidth=Math.max(0.8,dpr*0.6);
    ctx.fill();
    ctx.stroke();
  });

  // Detailed Multi-Spoke Alloy Wheels
  var wx=m.w*0.48;
  var wheelPts=[
    [-wx,m.wheelR*0.72,m.wheelZ[0]],
    [wx,m.wheelR*0.72,m.wheelZ[0]],
    [-wx,m.wheelR*0.72,m.wheelZ[1]],
    [wx,m.wheelR*0.72,m.wheelZ[1]]
  ];
  var wheels=wheelPts.map(function(w){
    var p=self.project(w,W,H,scale);
    return {p:p, r:m.wheelR*scale*p[3]};
  }).sort(function(a,b){return b.p[2]-a.p[2];});

  wheels.forEach(function(w){
    var x=w.p[0], y=w.p[1], r=w.r;
    // Tire
    ctx.beginPath();
    ctx.ellipse(x,y,r*0.78,r,0,0,Math.PI*2);
    ctx.fillStyle='#0e1117';
    ctx.fill();
    ctx.lineWidth=Math.max(1.5,dpr);
    ctx.strokeStyle='#2a303c';
    ctx.stroke();
    // Alloy rim
    ctx.beginPath();
    ctx.ellipse(x,y,r*0.52,r*0.66,0,0,Math.PI*2);
    ctx.fillStyle='#bcc6d4';
    ctx.fill();
    // Spokes
    ctx.strokeStyle='#2a303c';
    ctx.lineWidth=Math.max(1.2,dpr*0.9);
    for(var s=0;s<5;s++){
      var ang=self.t*0.5 + s*(Math.PI*2/5);
      ctx.beginPath();
      ctx.moveTo(x,y);
      ctx.lineTo(x+Math.cos(ang)*r*0.48, y+Math.sin(ang)*r*0.62);
      ctx.stroke();
    }
    // Center cap
    ctx.beginPath();
    ctx.ellipse(x,y,r*0.16,r*0.20,0,0,Math.PI*2);
    ctx.fillStyle='#181c24';
    ctx.fill();
  });

  // Headlights & Taillights
  var frontZ=m.profile[0][0];
  var rearZ=m.profile[m.profile.length-1][0];
  var hl=[[-m.w*0.36,m.profile[1][1],frontZ],[m.w*0.36,m.profile[1][1],frontZ]];
  var tl=[[-m.w*0.36,m.beltY*0.86,rearZ],[m.w*0.36,m.beltY*0.86,rearZ]];
  hl.forEach(function(pt){
    var p=self.project(pt,W,H,scale);
    if(p[2]<0.8){
      ctx.beginPath();
      ctx.arc(p[0],p[1],scale*0.09*p[3],0,Math.PI*2);
      ctx.fillStyle=self.lights?'#fffbe6':'#dce5f0';
      ctx.fill();
      if(self.lights){
        var lg=ctx.createRadialGradient(p[0],p[1],2,p[0],p[1],scale*0.62);
        lg.addColorStop(0,'rgba(255,248,200,0.9)');
        lg.addColorStop(1,'rgba(255,248,200,0)');
        ctx.fillStyle=lg;
        ctx.beginPath();
        ctx.arc(p[0],p[1],scale*0.62,0,Math.PI*2);
        ctx.fill();
      }
    }
  });
  tl.forEach(function(pt){
    var p=self.project(pt,W,H,scale);
    if(p[2]<0.8){
      ctx.beginPath();
      ctx.arc(p[0],p[1],scale*0.085*p[3],0,Math.PI*2);
      ctx.fillStyle=self.lights?'#ff2a4b':'#8a1c28';
      ctx.fill();
    }
  });

  // License plate
  if(this.opts.plate){
    var pp=this.project([0,m.clearance+0.12,frontZ+0.04],W,H,scale);
    if(pp[2]<0.6){
      var pw=scale*0.62*pp[3], ph=scale*0.16*pp[3];
      ctx.fillStyle='#ffffff';
      ctx.fillRect(pp[0]-pw/2,pp[1]-ph/2,pw,ph);
      ctx.fillStyle='#111111';
      ctx.font='700 '+Math.max(9,Math.round(ph*0.72))+'px R,sans-serif';
      ctx.textAlign='center';
      ctx.textBaseline='middle';
      ctx.fillText(String(this.opts.plate).toUpperCase(),pp[0],pp[1]+1);
    }
  }
};

Car3D.MODELS=MODELS;
global.Car3D=Car3D;
})(window);
