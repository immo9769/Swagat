(function(){
'use strict';
var N=window.Native;
var D={
  name:'Imran',
  message:'{greeting}, {name}. Welcome back!',
  sound:'chime_voice',
  theme:'Midnight',
  paint:'silver',
  customPaint:'#AEB6C2',
  carModel:'ritz',
  carName:'Maruti Suzuki Ritz',
  plate:'',
  cars:[{id:1,carName:'Maruti Suzuki Ritz',carModel:'ritz',paint:'silver',customPaint:'#AEB6C2',plate:''}],
  activeCar:0,
  shortcuts:[
    {label:'Maps',open:'maps'},
    {label:'Music',open:'music'},
    {label:'Phone',open:'phone'}
  ],
  welcomeGap:1,
  askedHome:false,
  saverAfter:120,
  saverMessage:'Hello {name}.',
  byeMessage:'Bye {name}, see you soon.',
  fullscreen:true,
  tripStart:0
};
var THEMES={
  Midnight:['#0B1530','#1A2C59','#FFC53D','#fff','#1c1400'],
  Crimson:['#17070B','#42101B','#FF5A5F','#fff','#2a0003'],
  Emerald:['#04201A','#0C4636','#3DDC97','#fff','#00210f'],
  Ocean:['#041826','#0C4163','#4CC9F0','#fff','#001b26'],
  Violet:['#130B2C','#331F68','#B794FF','#fff','#180836'],
  Daylight:['#DCE4F2','#F4F7FC','#1D4ED8','#0F1A2E','#fff'],
  Sunset:['#230C18','#591D33','#FF9F43','#fff','#291100'],
  Graphite:['#11141B','#242B38','#A0AEC0','#fff','#11141B'],
  Rose:['#240B1A','#541B3C','#FF75A0','#fff','#2b0012'],
  Cyber:['#050816','#101B3B','#00F5D4','#fff','#00241e']
};
var PAINT={red:'#C8202F',white:'#E9EDF2',silver:'#AEB6C2',grey:'#5C6573',black:'#20252f',blue:'#1F4FB8'};
var CAR_MODELS={ritz:'Maruti Ritz',city:'Honda City',innova:'Toyota Innova',swift:'Maruti Swift',thar:'Mahindra Thar',fortuner:'Fortuner'};
var OPTS={
  sound:{chime_voice:'Chime + voice',voice:'Voice',cabin:'Flight style',chime:'Chime',audio:'My audio',off:'Off'},
  carModel:CAR_MODELS,
  paint:PAINT,
  theme:THEMES,
  welcomeGap:{0:0,1:1,5:5,30:30},
  saverAfter:{0:0,30:30,120:120,300:300}
};

var S={},saved={},k,timers=[],idle,mode='',paused=false,lightsOn=false,pickMode=false;
try{saved=JSON.parse(N.load())||{};}catch(e){}
for(k in D)S[k]=saved.hasOwnProperty(k)?saved[k]:JSON.parse(JSON.stringify(D[k]));
if(!Array.isArray(S.cars)||!S.cars.length)S.cars=JSON.parse(JSON.stringify(D.cars));
if(typeof S.activeCar!=='number'||S.activeCar<0||S.activeCar>=S.cars.length)S.activeCar=0;
if(!Array.isArray(S.shortcuts))S.shortcuts=JSON.parse(JSON.stringify(D.shortcuts));

function $(i){return document.getElementById(i);}
function save(){N.save(JSON.stringify(S));}
function esc(s){return String(s).replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/"/g,'&quot;');}
function greeting(){var h=new Date().getHours();return h>=4&&h<12?'Good morning':h>=12&&h<17?'Good afternoon':'Good evening';}
function fill(t){return String(t).replace(/\{name\}/g,function(){return S.name;}).replace(/\{greeting\}/g,greeting());}
function drive(){var m=Math.max(0,Math.floor((Date.now()-S.tripStart)/60000));return m<60?m+' min':Math.floor(m/60)+' h '+m%60+' min';}

var carHome={setOptions:function(){},render:function(){},lights:false};
var carShow={setOptions:function(){},render:function(){},lights:false};

function syncActiveCarToRoot(){
  var c=S.cars[S.activeCar]||S.cars[0];
  S.carName=c.carName;S.carModel=c.carModel;S.paint=c.paint;S.customPaint=c.customPaint||PAINT[c.paint]||PAINT.silver;S.plate=c.plate;
}
function syncRootToActiveCar(){
  var c=S.cars[S.activeCar];
  if(c){c.carName=S.carName;c.carModel=S.carModel;c.paint=S.paint;c.customPaint=S.customPaint;c.plate=S.plate;}
}
syncActiveCarToRoot();

function updateCar3D(){
  var t=THEMES[S.theme]||THEMES.Midnight;
  var paintHex=S.customPaint||PAINT[S.paint]||PAINT.silver;
  var opts={model:S.carModel,paint:paintHex,plate:S.plate,accent:t[2]};
  carHome.setOptions(opts);
  carShow.setOptions(opts);
  carHome.lights=lightsOn;
}

function theme(){
  var t=THEMES[S.theme]||THEMES.Midnight;
  var bg=S.bgImage?'url('+S.bgImage+') center/cover no-repeat':'radial-gradient(rgba(255,255,255,0.06) 1px, transparent 1px) 0 0/24px 24px, linear-gradient(145deg,'+t[1]+'cc,'+t[0]+'ee 75%)';
  $('theme').textContent=
    '.screen,.panel{color:'+t[3]+';background:'+bg+'}'+
    '.btn,input{color:'+t[3]+'}'+
    '.btn.primary,.btn.on{background:'+t[2]+';color:'+t[4]+';border-color:transparent}'+
    '.lane{background:linear-gradient(90deg,transparent,'+t[2]+',transparent)}';
  updateCar3D();
}

function renderDock(){
  $('dockApps').innerHTML=S.shortcuts.map(function(sc,i){
    var ic=sc.pkg?'<img class="sc-icon" src="'+N.icon(sc.pkg,sc.cls)+'" alt="">':'';
    return '<div class="btn glass" data-sc="'+i+'">'+ic+esc(sc.label)+'</div>';
  }).join('');
}

function tick(){
  var d=new Date(),h=d.getHours(),m=('0'+d.getMinutes()).slice(-2);
  $('clock').innerHTML=N.is24h()?h+':'+m:(h%12||12)+':'+m+'<small> '+(h<12?'AM':'PM')+'</small>';
  $('greet').textContent=greeting()+', '+S.name;
  $('date').textContent=d.toDateString();
  var np=(N.nowPlaying&&N.nowPlaying())||'Music: Ready (BT / YouTube / Saavn)';
  if($('nowPlaying'))$('nowPlaying').textContent=np;
  if($('sNowPlaying'))$('sNowPlaying').textContent=np;
  if(mode==='saver')$('sClock').innerHTML=$('clock').innerHTML;
}

function home(){
  syncActiveCarToRoot();
  $('carName').textContent=S.carName;
  updateCar3D();
  renderDock();
  tick();
}

function arm(){
  clearTimeout(idle);
  if(!paused&&!mode&&S.saverAfter>0&&$('settings').className.indexOf('hidden')>0&&$('drawer').className.indexOf('hidden')>0){
    idle=setTimeout(saver,S.saverAfter*1000);
  }
}
function later(ms,f){timers.push(setTimeout(f,ms));}
function firstHome(){if(!S.askedHome&&!N.isHome()){S.askedHome=true;save();N.setHome(true);}}
function end(){
  var first=mode==='welcome';
  timers.forEach(clearTimeout);timers=[];mode='';
  $('show').className='overlay hidden';
  carShow.lights=false;
  arm();
  if(first)firstHome();
}
function open(type,head,sub){
  end();clearTimeout(idle);mode=type;
  updateCar3D();
  $('head').textContent=head;$('sub').textContent=sub;$('sClock').innerHTML='';
  $('show').className='overlay '+type;
}
function panel(id){
  end();N.stop();
  ['settings','drawer'].forEach(function(p){$(p).classList.toggle('hidden',p!==id);});
  N.editing(id==='settings');
  if(!id){theme();home();}
  arm();
}

function welcome(){
  panel('');S.tripStart=Date.now();save();
  var line=fill(S.message);
  open('welcome dim',line,S.carName);mode='welcome';
  var c=$('show').classList;
  later(250,function(){
    carShow.lights=true;
    N.play(S.sound,S.sound==='cabin'?'Welcome aboard, Captain '+S.name+'. Please fasten your seat belt, and enjoy the ride.':line);
  });
  later(450,function(){carShow.lights=false;});
  later(650,function(){carShow.lights=true;c.remove('dim');});
  later(6500,end);
}
function bye(){
  var line=fill(S.byeMessage);
  open('bye',line,'Drive time '+drive());
  S.tripStart=Date.now();save();
  var c=$('show').classList;
  carShow.lights=true;
  if(S.sound!=='off')N.play('chime_voice',line);
  [1300,1900].forEach(function(t){
    later(t,function(){carShow.lights=false;});
    later(t+250,function(){carShow.lights=true;});
  });
  later(6000,function(){carShow.lights=false;c.add('dim');});
}
function saver(){
  open('saver',S.name,'Tap to return');
  carShow.lights=true;tick();
  if(S.saverMessage)N.play('voice',fill(S.saverMessage));
}

function renderGarage(){
  if(!$('garageList'))return;
  $('garageList').innerHTML=S.cars.map(function(c,i){
    return '<div class="btn glass'+(i===S.activeCar?' on':'')+'" data-car="'+i+'">'+esc(c.carName||'Car '+(i+1))+'</div>';
  }).join('');
}
function renderDockCrud(){
  $('dockCrud').innerHTML=S.shortcuts.map(function(sc,i){
    return '<div class="btn glass" data-sc-edit="'+i+'">'+esc(sc.label)+' <span data-sc-del="'+i+'" style="margin-left:1.2vmin;opacity:.75">&times;</span></div>';
  }).join('');
}

function sync(){
  syncActiveCarToRoot();
  renderGarage();
  renderDockCrud();
  Array.prototype.forEach.call(document.querySelectorAll('[data-key]'),function(e){
    var key=e.getAttribute('data-key');
    if(e.tagName==='INPUT'){e.value=S[key]||'';return;}
    e.innerHTML=Object.keys(OPTS[key]).map(function(v){
      var label=OPTS[key][v];
      if(key==='theme'||key==='welcomeGap'||key==='saverAfter')label=v;
      if(key==='paint')label='<span style="display:inline-block;width:3vmin;height:3vmin;border-radius:50%;background:'+OPTS[key][v]+';margin-right:1vmin;border:1px solid #fff"></span>'+v;
      return '<div class="btn glass'+(String(S[key])===v?' on':'')+'" data-val="'+v+'">'+label+'</div>';
    }).join('');
  });
  $('info').textContent='My audio: '+(N.hasAudio()?'added':'none')+' | Home screen: '+(N.isHome()?'on':'off')+' | Swagat '+N.version();
}

function apps(forShortcut){
  pickMode=!!forShortcut;
  $('drawerTitle').textContent=pickMode?'Pick app for Dock':'All apps';
  var list=JSON.parse(N.apps()||'[]');
  panel('drawer');
  $('grid').innerHTML=list.map(function(a,i){
    return '<div class="tile" data-app="'+i+'"><img alt="" src="'+N.icon(a.p,a.c)+'">'+esc(a.n)+'</div>';
  }).join('');
  $('grid').onclick=function(e){
    var t=e.target.closest('[data-app]');
    if(!t)return;
    var a=list[t.getAttribute('data-app')];
    if(pickMode){
      S.shortcuts.push({label:a.n,pkg:a.p,cls:a.c});
      save();
      panel('settings');
      sync();
    }else{
      panel('');
      N.openApp(a.p,a.c);
    }
  };
}

var ACT={
  nextTheme:function(){
    var keys=Object.keys(THEMES);
    var idx=(keys.indexOf(S.theme)+1)%keys.length;
    S.theme=keys[idx];save();theme();
  },
  lights:function(){lightsOn=!lightsOn;updateCar3D();},
  bye:bye,
  settings:function(){panel('settings');sync();},
  done:function(){if(!S.name)S.name=D.name;syncRootToActiveCar();save();panel('');},
  close:function(){panel(pickMode?'settings':'');if(pickMode)sync();},
  apps:function(){apps(false);},
  addShortcut:function(){apps(true);},
  preview:welcome,
  carNew:function(){
    var idx=S.cars.length+1;
    S.cars.push({id:Date.now(),carName:'Custom Car '+idx,carModel:'coupe',paint:'blue',plate:''});
    S.activeCar=S.cars.length-1;
    syncActiveCarToRoot();save();sync();theme();
  },
  carDel:function(){
    if(S.cars.length<=1)return;
    S.cars.splice(S.activeCar,1);
    S.activeCar=Math.max(0,S.activeCar-1);
    syncActiveCarToRoot();save();sync();theme();
  },
  resetBg:function(){S.bgImage='';save();theme();},
  audio:function(){N.pickAudio();},
  noaudio:function(){N.removeAudio();if(S.sound==='audio')S.sound=D.sound;save();sync();},
  home:function(){N.setHome(!N.isHome());sync();},
  android:function(){N.open('android');}
};

document.addEventListener('click',function(e){
  var navBtn=e.target.closest('[data-nav]');
  if(navBtn){N.open('maps');arm();return;}
  var med=e.target.closest('[data-media]');
  if(med){N.media(med.getAttribute('data-media'));setTimeout(tick,300);arm();return;}
  if(mode){N.stop();end();return;}
  var delSc=e.target.closest('[data-sc-del]');
  if(delSc){
    var di=Number(delSc.getAttribute('data-sc-del'));
    S.shortcuts.splice(di,1);save();sync();renderDock();return;
  }
  var editSc=e.target.closest('[data-sc-edit]');
  if(editSc){
    var ei=Number(editSc.getAttribute('data-sc-edit'));
    var nl=prompt('Rename shortcut:',S.shortcuts[ei].label);
    if(nl&&nl.trim()){S.shortcuts[ei].label=nl.trim();save();sync();renderDock();}
    return;
  }
  var carSel=e.target.closest('[data-car]');
  if(carSel){
    S.activeCar=Number(carSel.getAttribute('data-car'));
    syncActiveCarToRoot();save();sync();theme();return;
  }
  var scBtn=e.target.closest('[data-sc]');
  if(scBtn){
    var sc=S.shortcuts[Number(scBtn.getAttribute('data-sc'))];
    if(sc){if(sc.open)N.open(sc.open);else if(sc.pkg)N.openApp(sc.pkg,sc.cls);}
    arm();return;
  }
  var t=e.target.closest('.btn,.greet');
  if(!t){arm();return;}
  var a=t.getAttribute('data-do'),v=t.getAttribute('data-val');
  if(t.id==='greet')welcome();
  else if(a&&ACT[a])ACT[a]();
  else if(v!==null){
    var key=t.parentNode.getAttribute('data-key');
    S[key]=typeof D[key]==='number'?Number(v):v;
    syncRootToActiveCar();save();theme();sync();
  }
  else if(t.getAttribute('data-media'))N.media(t.getAttribute('data-media'));
  arm();
});

document.addEventListener('change',function(e){
  if(e.target&&e.target.id==='bgFile'&&e.target.files&&e.target.files[0]){
    var r=new FileReader();
    r.onload=function(){S.bgImage=r.result;save();theme();};
    r.readAsDataURL(e.target.files[0]);
  }
});

function loop(){
  if(!paused){
    if(mode)carShow.render();
    else if($('settings').className.indexOf('hidden')>0&&$('drawer').className.indexOf('hidden')>0)carHome.render();
  }
  requestAnimationFrame(loop);
}
requestAnimationFrame(loop);

window.App={
  welcome:welcome,
  home:function(){panel('');},
  back:function(){
    if(mode){N.stop();end();return true;}
    if(document.querySelector('.panel:not(.hidden)')){panel('');return true;}
    return false;
  },
  pause:function(){paused=true;clearTimeout(idle);},
  resume:function(){paused=false;tick();arm();},
  photoChanged:function(){},
  spinChanged:function(){},
  audioChanged:function(){S.sound='audio';save();sync();}
};

theme();home();setInterval(tick,1000);
if(!S.tripStart){S.tripStart=Date.now();save();}
N.consumeWelcome();welcome();
})();
