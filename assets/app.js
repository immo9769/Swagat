(function(){
'use strict';
var N=window.Native;
var D={name:'Imran',message:'{greeting}, {name}. Welcome back!',sound:'chime_voice',theme:'raat',paint:'silver',carName:'Maruti Suzuki Ritz',plate:'',welcomeGap:1,askedHome:false,saverAfter:120,saverMessage:'Hello {name}.',byeMessage:'Bye {name}, see you soon.',fullscreen:true,tripStart:0};
var THEMES={raat:['#0B1530','#1A2C59','#FFC53D','#fff','#1c1400'],laal:['#17070B','#42101B','#FF5A5F','#fff','#2a0003'],sabz:['#04201A','#0C4636','#3DDC97','#fff','#00210f'],neela:['#041826','#0C4163','#4CC9F0','#fff','#001b26'],jamni:['#130B2C','#331F68','#B794FF','#fff','#180836'],din:['#E8ECF4','#FFFFFF','#1D4ED8','#0F1A2E','#fff']};
var PAINT={red:'#C8202F',white:'#E9EDF2',silver:'#AEB6C2',grey:'#5C6573',black:'#20252f',blue:'#1F4FB8'};
var OPTS={sound:{chime_voice:'Chime + voice',voice:'Voice',cabin:'Flight style',chime:'Chime',audio:'My audio',off:'Off'},paint:PAINT,theme:THEMES,welcomeGap:{0:0,1:1,5:5,30:30},saverAfter:{0:0,30:30,120:120,300:300}};
var S={},saved={},k,photo=N.photo(),timers=[],idle,mode='',paused=false,seq=0,spin=JSON.parse(N.spin()||'[]'),fi=0,dragX=null,held=0;
try{saved=JSON.parse(N.load())||{};}catch(e){}
for(k in D)S[k]=saved.hasOwnProperty(k)?saved[k]:D[k];
function $(i){return document.getElementById(i);}
function save(){N.save(JSON.stringify(S));}
function esc(s){return String(s).replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/"/g,'&quot;');}
function greeting(){var h=new Date().getHours();return h>=4&&h<12?'Good morning':h>=12&&h<17?'Good afternoon':'Good evening';}
function fill(t){return String(t).replace(/\{name\}/g,function(){return S.name;}).replace(/\{greeting\}/g,greeting());}
function drive(){var m=Math.max(0,Math.floor((Date.now()-S.tripStart)/60000));return m<60?m+' min':Math.floor(m/60)+' h '+m%60+' min';}
function theme(){var t=THEMES[S.theme]||THEMES.raat;$('theme').textContent='.screen,.panel{color:'+t[3]+';background:linear-gradient('+t[1]+','+t[0]+' 75%)}.btn,input{background:rgba(128,140,170,.22);color:'+t[3]+'}.btn.primary,.btn.on{background:'+t[2]+';color:'+t[4]+'}.lane,.tint{background:'+t[2]+';fill:'+t[2]+'}';}
function svg(){var p=PAINT[S.paint]||PAINT.red,id='h'+(++seq);
return '<svg viewBox="0 0 400 240"><defs><radialGradient id="'+id+'"><stop offset="0" stop-color="#fff7d1" stop-opacity=".9"/><stop offset="1" stop-color="#ffedb0" stop-opacity="0"/></radialGradient></defs><g class="shell">'+
'<rect x="58" y="170" width="46" height="48" rx="12" fill="#111"/><rect x="296" y="170" width="46" height="48" rx="12" fill="#111"/>'+
'<path fill="'+p+'" d="M80 118L112 46Q120 30 140 30H260Q280 30 288 46L320 118ZM52 96L92 92V112L60 112ZM348 96L308 92V112L340 112Z"/><path fill="#1b2740" d="M98 108L123 52Q128 42 140 42H260Q272 42 277 52L302 108Z"/>'+
'<path fill="'+p+'" d="M46 140Q48 110 82 108H318Q352 110 354 140L356 180Q356 200 336 200H64Q44 200 44 180Z"/><path fill="#141821" d="M142 132H258L246 160H154Z"/><circle class="tint" cx="200" cy="124" r="6"/>'+
(S.plate?'<rect x="146" y="170" width="108" height="24" rx="3" fill="#fff"/><text x="200" y="187" font-size="14" font-weight="700" text-anchor="middle" textLength="96" lengthAdjust="spacingAndGlyphs">'+esc(S.plate.toUpperCase())+'</text>':'')+
'</g><path class="lamp" d="M60 126L126 133L116 150L60 147ZM340 126L274 133L284 150L340 147Z"/><circle class="glow" cx="92" cy="139" r="62" fill="url(#'+id+')"/><circle class="glow" cx="308" cy="139" r="62" fill="url(#'+id+')"/></svg>';}
function car(){var sh='<i class="shadow"></i>';if(spin.length)return '<img class="spin" alt="My car 360" src="'+spin[fi%spin.length]+'">'+sh;
return (photo?'<img alt="My car" src="'+photo+'">'+(S.plate?'<div class="plate">'+esc(S.plate.toUpperCase())+'</div>':''):svg())+sh;}
function turn(d){if(!spin.length)return;fi=(fi+d+spin.length)%spin.length;Array.prototype.forEach.call(document.querySelectorAll('img.spin'),function(e){e.src=spin[fi];});}
function tick(){var d=new Date(),h=d.getHours(),m=('0'+d.getMinutes()).slice(-2);
$('clock').innerHTML=N.is24h()?h+':'+m:(h%12||12)+':'+m+'<small> '+(h<12?'AM':'PM')+'</small>';
$('greet').textContent=greeting()+', '+S.name;$('date').textContent=d.toDateString();$('trip').textContent=drive();if(mode==='saver')$('sClock').innerHTML=$('clock').innerHTML;}
function home(){$('homeCar').innerHTML=car();$('carName').textContent=S.carName;tick();}
function arm(){clearTimeout(idle);if(!paused&&!mode&&S.saverAfter>0&&$('settings').className.indexOf('hidden')>0&&$('drawer').className.indexOf('hidden')>0)idle=setTimeout(saver,S.saverAfter*1000);}
function later(ms,f){timers.push(setTimeout(f,ms));}
function firstHome(){if(!S.askedHome&&!N.isHome()){S.askedHome=true;save();N.setHome(true);}}
function end(){var first=mode==='welcome';timers.forEach(clearTimeout);timers=[];mode='';$('show').className='overlay hidden';arm();if(first)firstHome();}
function open(type,head,sub){end();clearTimeout(idle);mode=type;$('showCar').innerHTML=car();$('head').textContent=head;$('sub').textContent=sub;$('sClock').innerHTML='';$('show').className='overlay '+type;}
function panel(id){end();N.stop();['settings','drawer'].forEach(function(p){$(p).classList.toggle('hidden',p!==id);});N.editing(id==='settings');if(!id){theme();home();}arm();}
function welcome(){panel('');S.tripStart=Date.now();save();var line=fill(S.message);open('welcome dim',line,S.carName);mode='welcome';
var c=$('show').classList;later(250,function(){c.add('lights');N.play(S.sound,S.sound==='cabin'?'Welcome aboard, Captain '+S.name+'. Please fasten your seat belt, and enjoy the ride.':line);});
later(450,function(){c.remove('lights');});later(650,function(){c.add('lights');c.remove('dim');});later(6500,end);}
function bye(){var line=fill(S.byeMessage);open('bye',line,'Drive time '+drive());S.tripStart=Date.now();save();var c=$('show').classList;
c.add('lights');if(S.sound!=='off')N.play('chime_voice',line);[1300,1900].forEach(function(t){later(t,function(){c.remove('lights');});later(t+250,function(){c.add('lights');});});later(6000,function(){c.remove('lights');c.add('dim');});}
function saver(){open('saver',S.name,'Tap to return');$('show').classList.add('lights');tick();if(S.saverMessage)N.play('voice',fill(S.saverMessage));}
function sync(){Array.prototype.forEach.call(document.querySelectorAll('[data-key]'),function(e){var key=e.getAttribute('data-key');if(e.tagName==='INPUT'){e.value=S[key];return;}
e.innerHTML=Object.keys(OPTS[key]).map(function(v){return '<div class="btn'+(String(S[key])===v?' on':'')+'" data-val="'+v+'">'+(key==='sound'?OPTS[key][v]:v)+'</div>';}).join('');});
$('info').textContent='My audio: '+(N.hasAudio()?'added':'none')+' | Home screen: '+(N.isHome()?'on':'off')+' | Swagat '+N.version();}
function apps(){var list=JSON.parse(N.apps()||'[]');panel('drawer');$('grid').innerHTML=list.map(function(a,i){return '<div class="tile" data-app="'+i+'"><img alt="" src="'+N.icon(a.p,a.c)+'">'+esc(a.n)+'</div>';}).join('');
$('grid').onclick=function(e){var t=e.target.closest('[data-app]');if(t){var a=list[t.getAttribute('data-app')];panel('');N.openApp(a.p,a.c);}};}
var ACT={bye:bye,settings:function(){panel('settings');sync();},done:function(){if(!S.name)S.name=D.name;save();panel('');},close:function(){panel('');},apps:apps,preview:welcome,
audio:function(){N.pickAudio();},spin:function(){N.pickSpin();},nospin:function(){N.removeSpin();spin=[];home();},noaudio:function(){N.removeAudio();if(S.sound==='audio')S.sound=D.sound;save();sync();},photo:function(){N.pickPhoto();},nophoto:function(){N.removePhoto();photo='';home();},
home:function(){N.setHome(!N.isHome());},android:function(){N.open('android');}};
document.addEventListener('click',function(e){
if(mode){N.stop();end();return;}
var t=e.target.closest('.btn,.greet');if(!t){arm();return;}
var a=t.getAttribute('data-do'),v=t.getAttribute('data-val');
if(t.id==='greet')welcome();else if(a)ACT[a]();else if(v!==null){var key=t.parentNode.getAttribute('data-key');S[key]=typeof D[key]==='number'?Number(v):v;save();theme();sync();}
else if(t.getAttribute('data-open'))N.open(t.getAttribute('data-open'));else if(t.getAttribute('data-media'))N.media(t.getAttribute('data-media'));arm();});
document.addEventListener('input',function(e){var key=e.target.getAttribute('data-key');if(key){S[key]=e.target.value;save();}});
document.addEventListener('touchstart',function(e){arm();dragX=e.touches[0].clientX;});
document.addEventListener('touchmove',function(e){if(dragX===null||!e.target.classList.contains('spin'))return;var x=e.touches[0].clientX;if(Math.abs(x-dragX)>14){turn(x>dragX?1:-1);dragX=x;held=Date.now();}});
setInterval(function(){if(!paused&&Date.now()-held>3000)turn(1);},180);
window.App={welcome:welcome,home:function(){panel('');},back:function(){if(mode){N.stop();end();return true;}if(document.querySelector('.panel:not(.hidden)')){panel('');return true;}return false;},
pause:function(){paused=true;clearTimeout(idle);},resume:function(){paused=false;tick();arm();},
photoChanged:function(){photo=N.photo();home();},spinChanged:function(){spin=JSON.parse(N.spin());fi=0;home();},audioChanged:function(){S.sound='audio';save();sync();}};
theme();home();setInterval(tick,1000);if(!S.tripStart){S.tripStart=Date.now();save();}
if(N.consumeWelcome())welcome();else arm();
})();
