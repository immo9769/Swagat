(function(global){
'use strict';

// Realistic sculpted 3D car profiles (Maruti Ritz, Honda City, Toyota Innova, Maruti Swift, Mahindra Thar, Toyota Fortuner)
var MODELS={
  ritz:{
    name:'Maruti Suzuki Ritz',
    w:1.78, len:3.75, h:1.58, clearance:0.17,
    hoodZ:1.05, cabinStart:0.75, cabinEnd:-1.25, roofPeak:-0.15,
    hoodH:0.58, beltH:0.76, roofH:1.48, rearSlope:0.35,
    wheelZ:[1.18,-1.18], wheelR:0.32, boxy:false
  },
  city:{
    name:'Honda City',
    w:1.82, len:4.45, h:1.46, clearance:0.16,
    hoodZ:1.25, cabinStart:0.85, cabinEnd:-1.05, roofPeak:-0.05,
    hoodH:0.54, beltH:0.72, roofH:1.38, rearSlope:0.55,
    wheelZ:[1.36,-1.36], wheelR:0.34, boxy:false
  },
  innova:{
    name:'Toyota Innova',
    w:1.92, len:4.65, h:1.78, clearance:0.20,
    hoodZ:1.30, cabinStart:0.95, cabinEnd:-1.85, roofPeak:-0.30,
    hoodH:0.68, beltH:0.88, roofH:1.68, rearSlope:0.25,
    wheelZ:[1.42,-1.42], wheelR:0.38, boxy:false
  },
  swift:{
    name:'Maruti Swift',
    w:1.80, len:3.85, h:1.50, clearance:0.16,
    hoodZ:1.10, cabinStart:0.72, cabinEnd:-1.35, roofPeak:-0.20,
    hoodH:0.56, beltH:0.74, roofH:1.42, rearSlope:0.30,
    wheelZ:[1.22,-1.22], wheelR:0.33, boxy:false
  },
  thar:{
    name:'Mahindra Thar',
    w:1.94, len:4.05, h:1.86, clearance:0.26,
    hoodZ:1.10, cabinStart:0.75, cabinEnd:-1.75, roofPeak:-0.45,
    hoodH:0.84, beltH:0.96, roofH:1.78, rearSlope:0.08,
    wheelZ:[1.32,-1.32], wheelR:0.43, boxy:true
  },
  fortuner:{
    name:'Toyota Fortuner',
    w:1.98, len:4.75, h:1.84, clearance:0.24,
    hoodZ:1.35, cabinStart:0.90, cabinEnd:-1.85, roofPeak:-0.35,
    hoodH:0.76, beltH:0.94, roofH:1.76, rearSlope:0.20,
    wheelZ:[1.45,-1.45], wheelR:0.42, boxy:false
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

function buildSculptedMesh(m){
  var hw=m.w/2, hl=m.len/2, c=m.clearance;
  var taper=m.boxy?0.05:0.16;
  var faces=[];

  function quad(a,b,d,e,type){
    faces.push({pts:[a,b,d,e],type:type});
  }

  // Lower sculpted body (front bumper -> hood -> cabin -> rear)
  var zF=hl, zH=m.hoodZ, zCS=m.cabinStart, zCE=m.cabinEnd, zR=-hl;
  var yB=c, yH=m.hoodH, yBelt=m.beltH, yRoof=m.roofH;

  // Front fascia
  quad([-hw*0.92,yB,zF],[hw*0.92,yB,zF],[hw*0.90,yH*0.82,zF-0.06],[-hw*0.90,yH*0.82,zF-0.06],'paint');
  // Front grille
  quad([-hw*0.52,yB+0.08,zF+0.01],[hw*0.52,yB+0.08,zF+0.01],[hw*0.48,yH*0.72,zF-0.02],[-hw*0.48,yH*0.72,zF-0.02],'dark');

  // Hood
  quad([-hw*0.90,yH*0.82,zF-0.06],[hw*0.90,yH*0.82,zF-0.06],[hw*0.96,yBelt,zCS],[-hw*0.96,yBelt,zCS],'paint');

  // Windshield
  quad([-hw*0.94,yBelt,zCS],[hw*0.94,yBelt,zCS],[hw*(1-taper),yRoof,m.roofPeak+0.35],[-hw*(1-taper),yRoof,m.roofPeak+0.35],'glass');

  // Roof
  quad([-hw*(1-taper),yRoof,m.roofPeak+0.35],[hw*(1-taper),yRoof,m.roofPeak+0.35],[hw*(1-taper),yRoof*0.98,zCE+m.rearSlope],[-hw*(1-taper),yRoof*0.98,zCE+m.rearSlope],'paint');

  // Rear window
  quad([-hw*(1-taper),yRoof*0.98,zCE+m.rearSlope],[hw*(1-taper),yRoof*0.98,zCE+m.rearSlope],[hw*0.94,yBelt,zCE],[-hw*0.94,yBelt,zCE],'glass');

  // Trunk / Rear deck
  if(zCE>zR+0.25){
    quad([-hw*0.94,yBelt,zCE],[hw*0.94,yBelt,zCE],[hw*0.92,yBelt*0.94,zR+0.05],[-hw*0.92,yBelt*0.94,zR+0.05],'paint');
  }

  // Rear fascia
  quad([hw*0.92,yB,zR],[-hw*0.92,yB,zR],[-hw*0.92,yBelt*0.94,zR+0.05],[hw*0.92,yBelt*0.94,zR+0.05],'paint');
  // Rear bumper trim
  quad([hw*0.93,yB,zR-0.02],[-hw*0.93,yB,zR-0.02],[-hw*0.93,yB+0.16,zR-0.01],[hw*0.93,yB+0.16,zR-0.01],'trim');

  // Left & Right lower body sides
  [-1,1].forEach(function(s){
    var x=s*hw;
    var xTop=s*hw*0.95;
    var xRoof=s*hw*(1-taper);
    // Side body
    if(s===1){
      quad([x*0.92,yB,zF],[x*0.92,yB,zR],[xTop,yBelt*0.94,zR+0.05],[xTop,yBelt,zCS],'paint');
      quad([x*0.92,yB,zF],[xTop,yBelt,zCS],[x*0.90,yH*0.82,zF-0.06],[x*0.92,yB,zF],'paint');
      // Side windows
      quad([xTop,yBelt,zCS],[xTop,yBelt,zCE],[xRoof,yRoof*0.98,zCE+m.rearSlope],[xRoof,yRoof,m.roofPeak+0.35],'glass');
    }else{
      quad([x*0.92,yB,zR],[x*0.92,yB,zF],[xTop,yBelt,zCS],[xTop,yBelt*0.94,zR+0.05],'paint');
      quad([x*0.92,yB,zF],[x*0.90,yH*0.82,zF-0.06],[xTop,yBelt,zCS],[x*0.92,yB,zF],'paint');
      // Side windows
      quad([xTop,yBelt,zCE],[xTop,yBelt,zCS],[xRoof,yRoof,m.roofPeak+0.35],[xRoof,yRoof*0.98,zCE+m.rearSlope],'glass');
    }
    // Side mirror
    quad([xTop,yBelt+0.04,zCS-0.12],[xTop+s*0.14,yBelt+0.06,zCS-0.16],[xTop+s*0.14,yBelt+0.14,zCS-0.16],[xTop,yBelt+0.12,zCS-0.12],'paint');
  });

  return faces;
}

function Car3D(canvas, opts){
  this.canvas=canvas;
  this.ctx=canvas.getContext('2d');
  this.opts=opts||{};
  this.yaw=0.62;
  this.pitch=0.20;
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
    self.pitch=Math.max(0.05,Math.min(0.62,self.pitch+dy*0.008));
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
  return [w/2 + x1*scale*f, h*0.60 - y2*scale*f, z2, f];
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
    else if(this.autoSpin){this.yaw+=0.007;}
  }

  var m=MODELS[this.opts.model]||MODELS.ritz;
  var paintRgb=hexToRgb(this.opts.paint||'#AEB6C2');
  var accentRgb=hexToRgb(this.opts.accent||'#FFC53D');
  var scale=Math.min(W,H)*0.21;

  // Ground reflection & animated underglow
  var gx=W/2, gy=H*0.65;
  var glowR=scale*2.35;
  var grd=ctx.createRadialGradient(gx,gy,glowR*0.1,gx,gy,glowR);
  var pulse=0.22+0.08*Math.sin(this.t*1.6);
  grd.addColorStop(0,'rgba('+accentRgb[0]+','+accentRgb[1]+','+accentRgb[2]+','+(this.lights?pulse*1.6:pulse*0.65)+')');
  grd.addColorStop(0.55,'rgba(0,0,0,0.48)');
  grd.addColorStop(1,'rgba(0,0,0,0)');
  ctx.fillStyle=grd;
  ctx.beginPath();
  ctx.ellipse(gx,gy,glowR,glowR*0.30,0,0,Math.PI*2);
  ctx.fill();

  var allFaces=buildSculptedMesh(m);
  var self=this;
  var projected=allFaces.map(function(f){
    var pts=f.pts.map(function(p){return self.project(p,W,H,scale);});
    var avgZ=(pts[0][2]+pts[1][2]+pts[2][2]+pts[3][2])/4;
    return {pts:pts, z:avgZ, type:f.type};
  });

  projected.sort(function(a,b){return b.z - a.z;});

  var sheen=Math.sin(this.t*1.2 + this.yaw*2)*0.5+0.5;

  projected.forEach(function(f){
    var pts=f.pts;
    ctx.beginPath();
    ctx.moveTo(pts[0][0],pts[0][1]);
    ctx.lineTo(pts[1][0],pts[1][1]);
    ctx.lineTo(pts[2][0],pts[2][1]);
    ctx.lineTo(pts[3][0],pts[3][1]);
    ctx.closePath();

    var light=0.52 + 0.38*Math.sin(self.yaw + f.z*0.28);
    if(f.type==='paint'){
      ctx.fillStyle=shade(paintRgb, light, sheen*32);
      ctx.strokeStyle='rgba(255,255,255,0.18)';
    }else if(f.type==='glass'){
      ctx.fillStyle='rgba(16,30,54,0.86)';
      ctx.strokeStyle='rgba(190,225,255,0.42)';
    }else if(f.type==='trim'){
      ctx.fillStyle='rgb(28,32,40)';
      ctx.strokeStyle='rgba(255,255,255,0.08)';
    }else{
      ctx.fillStyle='rgb(14,16,22)';
      ctx.strokeStyle='rgba(255,255,255,0.06)';
    }
    ctx.lineWidth=Math.max(1,dpr*0.8);
    ctx.fill();
    ctx.stroke();
  });

  // 3D Alloy Wheels
  var wx=m.w*0.48;
  var wheelPts=[
    [-wx,m.wheelR*0.75,m.wheelZ[0]],
    [wx,m.wheelR*0.75,m.wheelZ[0]],
    [-wx,m.wheelR*0.75,m.wheelZ[1]],
    [wx,m.wheelR*0.75,m.wheelZ[1]]
  ];
  var wheels=wheelPts.map(function(w){
    var p=self.project(w,W,H,scale);
    return {p:p, r:m.wheelR*scale*p[3]};
  }).sort(function(a,b){return b.p[2]-a.p[2];});

  wheels.forEach(function(w){
    var x=w.p[0], y=w.p[1], r=w.r;
    ctx.beginPath();
    ctx.ellipse(x,y,r*0.76,r,0,0,Math.PI*2);
    ctx.fillStyle='#101319';
    ctx.fill();
    ctx.lineWidth=Math.max(1.5,dpr);
    ctx.strokeStyle='#2f3644';
    ctx.stroke();
    ctx.beginPath();
    ctx.ellipse(x,y,r*0.48,r*0.62,0,0,Math.PI*2);
    ctx.fillStyle='#b2bccb';
    ctx.fill();
    ctx.beginPath();
    ctx.ellipse(x,y,r*0.18,r*0.24,0,0,Math.PI*2);
    ctx.fillStyle='#222';
    ctx.fill();
  });

  // Headlights & Taillights
  var frontZ=m.len/2;
  var hl=[[-m.w*0.36,m.hoodH*0.68,frontZ],[m.w*0.36,m.hoodH*0.68,frontZ]];
  var tl=[[-m.w*0.36,m.beltH*0.80,-frontZ],[m.w*0.36,m.beltH*0.80,-frontZ]];
  hl.forEach(function(pt){
    var p=self.project(pt,W,H,scale);
    if(p[2]<0.8){
      ctx.beginPath();
      ctx.arc(p[0],p[1],scale*0.085*p[3],0,Math.PI*2);
      ctx.fillStyle=self.lights?'#fffbe6':'#dce5f0';
      ctx.fill();
      if(self.lights){
        var lg=ctx.createRadialGradient(p[0],p[1],2,p[0],p[1],scale*0.58);
        lg.addColorStop(0,'rgba(255,248,200,0.88)');
        lg.addColorStop(1,'rgba(255,248,200,0)');
        ctx.fillStyle=lg;
        ctx.beginPath();
        ctx.arc(p[0],p[1],scale*0.58,0,Math.PI*2);
        ctx.fill();
      }
    }
  });
  tl.forEach(function(pt){
    var p=self.project(pt,W,H,scale);
    if(p[2]<0.8){
      ctx.beginPath();
      ctx.arc(p[0],p[1],scale*0.08*p[3],0,Math.PI*2);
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
