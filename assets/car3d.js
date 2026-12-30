(function(global){
'use strict';

var MODELS={
  hatch:{
    name:'Compact Hatch',
    body:[
      // Lower chassis
      {x:0,y:0.25,z:0, w:1.85,h:0.42,d:3.7, type:'paint'},
      // Cabin
      {x:0,y:0.68,z:-0.22, w:1.58,h:0.48,d:2.15, type:'glass', taper:0.18},
      // Roof
      {x:0,y:0.93,z:-0.26, w:1.42,h:0.06,d:1.65, type:'paint'},
      // Hood
      {x:0,y:0.48,z:1.22, w:1.72,h:0.12,d:1.15, type:'paint', slope:-0.14},
      // Front grille
      {x:0,y:0.24,z:1.86, w:1.15,h:0.22,d:0.06, type:'dark'},
      // Front bumper
      {x:0,y:0.12,z:1.88, w:1.82,h:0.14,d:0.1, type:'trim'},
      // Rear bumper
      {x:0,y:0.12,z:-1.88, w:1.82,h:0.16,d:0.1, type:'trim'}
    ],
    wheels:[[-0.88,0.16,1.15],[0.88,0.16,1.15],[-0.88,0.16,-1.15],[0.88,0.16,-1.15]],
    wheelR:0.34
  },
  sedan:{
    name:'Executive Sedan',
    body:[
      {x:0,y:0.24,z:0, w:1.9,h:0.40,d:4.35, type:'paint'},
      {x:0,y:0.65,z:-0.15, w:1.60,h:0.44,d:2.10, type:'glass', taper:0.20},
      {x:0,y:0.88,z:-0.18, w:1.42,h:0.06,d:1.55, type:'paint'},
      {x:0,y:0.45,z:1.42, w:1.78,h:0.10,d:1.42, type:'paint', slope:-0.12},
      {x:0,y:0.46,z:-1.65, w:1.76,h:0.10,d:0.95, type:'paint', slope:0.08},
      {x:0,y:0.24,z:2.18, w:1.25,h:0.22,d:0.06, type:'dark'},
      {x:0,y:0.11,z:2.20, w:1.88,h:0.14,d:0.1, type:'trim'},
      {x:0,y:0.11,z:-2.20, w:1.88,h:0.14,d:0.1, type:'trim'}
    ],
    wheels:[[-0.92,0.16,1.35],[0.92,0.16,1.35],[-0.92,0.16,-1.35],[0.92,0.16,-1.35]],
    wheelR:0.35
  },
  suv:{
    name:'Urban SUV',
    body:[
      {x:0,y:0.34,z:0, w:2.02,h:0.52,d:4.30, type:'paint'},
      {x:0,y:0.84,z:-0.20, w:1.78,h:0.52,d:2.55, type:'glass', taper:0.14},
      {x:0,y:1.11,z:-0.22, w:1.64,h:0.07,d:2.20, type:'paint'},
      {x:0,y:0.62,z:1.42, w:1.88,h:0.12,d:1.35, type:'paint', slope:-0.10},
      {x:0,y:0.34,z:2.16, w:1.35,h:0.28,d:0.08, type:'dark'},
      {x:0,y:0.15,z:2.18, w:1.98,h:0.18,d:0.12, type:'trim'},
      {x:0,y:0.15,z:-2.18, w:1.98,h:0.18,d:0.12, type:'trim'}
    ],
    wheels:[[-0.98,0.20,1.35],[0.98,0.20,1.35],[-0.98,0.20,-1.35],[0.98,0.20,-1.35]],
    wheelR:0.42
  },
  coupe:{
    name:'Aero Coupe',
    body:[
      {x:0,y:0.20,z:0, w:1.98,h:0.34,d:4.25, type:'paint'},
      {x:0,y:0.55,z:-0.22, w:1.58,h:0.38,d:1.90, type:'glass', taper:0.24},
      {x:0,y:0.75,z:-0.26, w:1.36,h:0.05,d:1.25, type:'paint'},
      {x:0,y:0.38,z:1.38, w:1.84,h:0.09,d:1.45, type:'paint', slope:-0.16},
      {x:0,y:0.52,z:-1.92, w:1.68,h:0.05,d:0.26, type:'trim'},
      {x:0,y:0.20,z:2.13, w:1.35,h:0.18,d:0.06, type:'dark'},
      {x:0,y:0.09,z:2.15, w:1.96,h:0.12,d:0.12, type:'trim'},
      {x:0,y:0.09,z:-2.15, w:1.96,h:0.12,d:0.12, type:'trim'}
    ],
    wheels:[[-0.96,0.14,1.32],[0.96,0.14,1.32],[-0.96,0.14,-1.32],[0.96,0.14,-1.32]],
    wheelR:0.35
  },
  offroad:{
    name:'4x4 Off-Roader',
    body:[
      {x:0,y:0.42,z:0, w:2.08,h:0.54,d:4.45, type:'paint'},
      {x:0,y:0.94,z:0.10, w:1.82,h:0.52,d:1.95, type:'glass', taper:0.08},
      {x:0,y:1.21,z:0.10, w:1.74,h:0.07,d:1.85, type:'paint'},
      {x:0,y:0.70,z:1.50, w:1.94,h:0.12,d:1.35, type:'paint', slope:-0.08},
      {x:0,y:0.42,z:2.23, w:1.40,h:0.30,d:0.08, type:'dark'},
      {x:0,y:0.20,z:2.26, w:2.06,h:0.20,d:0.14, type:'trim'},
      {x:0,y:0.20,z:-2.26, w:2.06,h:0.20,d:0.14, type:'trim'}
    ],
    wheels:[[-1.02,0.22,1.42],[1.02,0.22,1.42],[-1.02,0.22,-1.42],[1.02,0.22,-1.42]],
    wheelR:0.46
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

function makeBox(b){
  var hw=b.w/2, hh=b.h/2, hd=b.d/2, tp=b.taper||0, sl=b.slope||0;
  var x0=b.x-hw, x1=b.x+hw, y0=b.y-hh, y1=b.y+hh, z0=b.z-hd, z1=b.z+hd;
  var v=[
    [x0, y0, z1], [x1, y0, z1], [x1-tp, y1+sl, z1-tp], [x0+tp, y1+sl, z1-tp], // front
    [x0, y0, z0], [x1, y0, z0], [x1-tp, y1, z0+tp], [x0+tp, y1, z0+tp]  // back
  ];
  var faces=[
    [0,1,2,3], // front (+z)
    [5,4,7,6], // back (-z)
    [4,0,3,7], // left (-x)
    [1,5,6,2], // right (+x)
    [3,2,6,7], // top (+y)
    [4,5,1,0]  // bottom (-y)
  ];
  return faces.map(function(f){
    return {pts:[v[f[0]],v[f[1]],v[f[2]],v[f[3]]], type:b.type};
  });
}

function Car3D(canvas, opts){
  this.canvas=canvas;
  this.ctx=canvas.getContext('2d');
  this.opts=opts||{};
  this.yaw=0.55;
  this.pitch=0.22;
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
    self.pitch=Math.max(0.05,Math.min(0.65,self.pitch+dy*0.008));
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
  var dist=6.5;
  var f=dist/(dist+z2);
  return [w/2 + x1*scale*f, h*0.56 - y2*scale*f, z2, f];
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
    else if(this.autoSpin){this.yaw+=0.008;}
  }

  var model=MODELS[this.opts.model]||MODELS.hatch;
  var paintRgb=hexToRgb(this.opts.paint||'#AEB6C2');
  var accentRgb=hexToRgb(this.opts.accent||'#FFC53D');
  var scale=Math.min(W,H)*0.22;

  // Animated underglow & ground shadow
  var gx=W/2, gy=H*0.64;
  var glowR=scale*2.2;
  var grd=ctx.createRadialGradient(gx,gy,glowR*0.1,gx,gy,glowR);
  var pulse=0.22+0.08*Math.sin(this.t*1.6);
  grd.addColorStop(0,'rgba('+accentRgb[0]+','+accentRgb[1]+','+accentRgb[2]+','+(this.lights?pulse*1.6:pulse*0.6)+')');
  grd.addColorStop(0.55,'rgba(0,0,0,0.45)');
  grd.addColorStop(1,'rgba(0,0,0,0)');
  ctx.fillStyle=grd;
  ctx.beginPath();
  ctx.ellipse(gx,gy,glowR,glowR*0.32,0,0,Math.PI*2);
  ctx.fill();

  // Build faces
  var allFaces=[];
  model.body.forEach(function(b){
    allFaces=allFaces.concat(makeBox(b));
  });

  var self=this;
  var projected=allFaces.map(function(f){
    var pts=f.pts.map(function(p){return self.project(p,W,H,scale);});
    var avgZ=(pts[0][2]+pts[1][2]+pts[2][2]+pts[3][2])/4;
    // Normal in screen space for backface culling & lighting
    var ax=pts[1][0]-pts[0][0], ay=pts[1][1]-pts[0][1];
    var bx=pts[2][0]-pts[0][0], by=pts[2][1]-pts[0][1];
    var cross=ax*by - ay*bx;
    return {pts:pts, z:avgZ, type:f.type, cross:cross};
  });

  projected.sort(function(a,b){return b.z - a.z;});

  // Animated sheen factor
  var sheen=Math.sin(this.t*1.2 + this.yaw*2)*0.5+0.5;

  projected.forEach(function(f){
    var pts=f.pts;
    ctx.beginPath();
    ctx.moveTo(pts[0][0],pts[0][1]);
    ctx.lineTo(pts[1][0],pts[1][1]);
    ctx.lineTo(pts[2][0],pts[2][1]);
    ctx.lineTo(pts[3][0],pts[3][1]);
    ctx.closePath();

    var light=0.55 + 0.35*Math.sin(self.yaw + f.z*0.3);
    if(f.type==='paint'){
      ctx.fillStyle=shade(paintRgb, light, sheen*26);
      ctx.strokeStyle='rgba(255,255,255,0.16)';
    }else if(f.type==='glass'){
      ctx.fillStyle='rgba(18,32,56,0.82)';
      ctx.strokeStyle='rgba(180,220,255,0.35)';
    }else if(f.type==='trim'){
      ctx.fillStyle='rgb(32,36,44)';
      ctx.strokeStyle='rgba(255,255,255,0.08)';
    }else{
      ctx.fillStyle='rgb(16,18,24)';
      ctx.strokeStyle='rgba(255,255,255,0.06)';
    }
    ctx.lineWidth=Math.max(1,dpr*0.8);
    ctx.fill();
    ctx.stroke();
  });

  // Draw 3D Wheels
  var wheels=model.wheels.map(function(w){
    var p=self.project(w,W,H,scale);
    return {p:p, r:model.wheelR*scale*p[3]};
  }).sort(function(a,b){return b.p[2]-a.p[2];});

  wheels.forEach(function(w){
    var x=w.p[0], y=w.p[1], r=w.r;
    ctx.beginPath();
    ctx.ellipse(x,y,r*0.78,r,0,0,Math.PI*2);
    ctx.fillStyle='#11141a';
    ctx.fill();
    ctx.lineWidth=Math.max(1.5,dpr);
    ctx.strokeStyle='#2b313d';
    ctx.stroke();
    // Alloy rim
    ctx.beginPath();
    ctx.ellipse(x,y,r*0.45,r*0.58,0,0,Math.PI*2);
    ctx.fillStyle='#9aa4b5';
    ctx.fill();
    ctx.beginPath();
    ctx.ellipse(x,y,r*0.18,r*0.24,0,0,Math.PI*2);
    ctx.fillStyle='#222';
    ctx.fill();
  });

  // Headlights & Taillights
  var frontZ=model.body[0].d/2;
  var hl=[[-0.68,0.28,frontZ],[0.68,0.28,frontZ]];
  var tl=[[-0.68,0.28,-frontZ],[0.68,0.28,-frontZ]];
  hl.forEach(function(pt){
    var p=self.project(pt,W,H,scale);
    if(p[2]<0.8){
      ctx.beginPath();
      ctx.arc(p[0],p[1],scale*0.09*p[3],0,Math.PI*2);
      ctx.fillStyle=self.lights?'#fffbe6':'#cfd8e3';
      ctx.fill();
      if(self.lights){
        var lg=ctx.createRadialGradient(p[0],p[1],2,p[0],p[1],scale*0.55);
        lg.addColorStop(0,'rgba(255,248,200,0.85)');
        lg.addColorStop(1,'rgba(255,248,200,0)');
        ctx.fillStyle=lg;
        ctx.beginPath();
        ctx.arc(p[0],p[1],scale*0.55,0,Math.PI*2);
        ctx.fill();
      }
    }
  });
  tl.forEach(function(pt){
    var p=self.project(pt,W,H,scale);
    if(p[2]<0.8){
      ctx.beginPath();
      ctx.arc(p[0],p[1],scale*0.08*p[3],0,Math.PI*2);
      ctx.fillStyle=self.lights?'#ff2a4b':'#7a1c28';
      ctx.fill();
    }
  });

  // License plate
  if(this.opts.plate){
    var pp=this.project([0,0.16,frontZ+0.04],W,H,scale);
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
