(function(){
'use strict';
var N=window.Native;
var D={name:'Imran',message:'{greeting}, {name}. Welcome back!',sound:'chime_voice',theme:'raat',pins:[],carName:'Maruti Suzuki Ritz',plate:'',welcomeGap:1,askedHome:false,saverAfter:120,saverMessage:'Hello {name}.',byeMessage:'Bye {name}, see you soon.',fullscreen:true,tripStart:0};
var THEMES={raat:['#0B1530','#1A2C59','#FFC53D','#fff','#1c1400'],laal:['#17070B','#42101B','#FF5A5F','#fff','#2a0003'],sabz:['#04201A','#0C4636','#3DDC97','#fff','#00210f'],neela:['#041826','#0C4163','#4CC9F0','#fff','#001b26'],jamni:['#130B2C','#331F68','#B794FF','#fff','#180836'],din:['#E8ECF4','#FFFFFF','#1D4ED8','#0F1A2E','#fff']};
var OPTS={sound:{chime_voice:'Chime + voice',voice:'Voice',cabin:'Flight style',chime:'Chime',audio:'My audio',off:'Off'},theme:THEMES,welcomeGap:{0:0,1:1,5:5,30:30},saverAfter:{0:0,30:30,120:120,300:300}};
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
function car(){var sh='<i class="shadow"></i>';if(spin.length)return '<img class="spin" alt="My car 360" src="'+spin[fi%spin.length]+'">'+sh;
if(photo)return '<div class="hero"><img alt="My car" src="'+photo+'"></div>'+sh;
return '<div class="hero def"><img alt="My car" src="car.jpg"><i class="spot" style="left:36%;top:48%"></i><i class="spot" style="left:11%;top:47%"></i></div>';}
var icons={},pinning=false,list=[];
function icon(key,f){if(!(key in icons))icons[key]=f();return icons[key];}
function tile(attr,src,label){return '<div class="btn app" '+attr+'>'+(src?'<img alt="" src="'+src+'">':'')+'<span>'+esc(label)+'</span></div>';}
function shortcuts(){var h='';['maps','music','phone'].forEach(function(k){h+=tile('data-open="'+k+'"',icon(k,function(){return N.kindIcon(k);}),k.charAt(0).toUpperCase()+k.slice(1));});
S.pins.forEach(function(a,i){h+=tile('data-pin="'+i+'"',icon(a.p+a.c,function(){return N.icon(a.p,a.c);}),a.n);});$('short').innerHTML=h+tile('data-do="apps"','','All apps');}
function playing(){var o={};try{o=JSON.parse(N.now())||{};}catch(e){}
var h=o.access===false?'<span data-do="access">Song name dikhane ke liye yahan tap karo</span>':o.t?esc(o.t)+(o.a?' <small>'+esc(o.a)+'</small>':''):'';
Array.prototype.forEach.call(document.querySelectorAll('.np'),function(e){if(e.innerHTML!==h)e.innerHTML=h;});}
function drawApps(){$('dtitle').textContent=pinning?'Tap to add / remove (max 4)':'All apps';
$('grid').innerHTML=list.map(function(a,i){var on=S.pins.some(function(p){return p.p===a.p&&p.c===a.c;});return '<div class="tile'+(on&&pinning?' on btn':'')+'" data-app="'+i+'"><img alt="" src="'+icon(a.p+a.c,function(){return N.icon(a.p,a.c);})+'">'+esc(a.n)+'</div>';}).join('');}
function turn(d){if(!spin.length)return;fi=(fi+d+spin.length)%spin.length;Array.prototype.forEach.call(document.querySelectorAll('img.spin'),function(e){e.src=spin[fi];});}
function tick(){var d=new Date(),h=d.getHours(),m=('0'+d.getMinutes()).slice(-2);
$('clock').innerHTML=N.is24h()?h+':'+m:(h%12||12)+':'+m+'<small> '+(h<12?'AM':'PM')+'</small>';
$('greet').textContent=greeting()+', '+S.name;$('date').textContent=d.toDateString();$('trip').textContent=drive();playing();if(mode==='saver')$('sClock').innerHTML=$('clock').innerHTML;}
function home(){$('homeCar').innerHTML=car();$('carName').textContent=S.carName;shortcuts();tick();}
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
function apps(){list=JSON.parse(N.apps()||'[]');pinning=false;panel('drawer');drawApps();
$('grid').onclick=function(e){var t=e.target.closest('[data-app]');if(!t)return;var a=list[t.getAttribute('data-app')];
if(pinning){var i=-1;S.pins.forEach(function(p,n){if(p.p===a.p&&p.c===a.c)i=n;});if(i>=0)S.pins.splice(i,1);else if(S.pins.length<4)S.pins.push(a);save();drawApps();}else{panel('');N.openApp(a.p,a.c);}};}
var ACT={access:function(){N.mediaAccess();},pinmode:function(){pinning=!pinning;drawApps();},bye:bye,settings:function(){panel('settings');sync();},done:function(){if(!S.name)S.name=D.name;save();panel('');},close:function(){panel('');},apps:apps,preview:welcome,
audio:function(){N.pickAudio();},spin:function(){N.pickSpin();},nospin:function(){N.removeSpin();spin=[];home();},noaudio:function(){N.removeAudio();if(S.sound==='audio')S.sound=D.sound;save();sync();},photo:function(){N.pickPhoto();},nophoto:function(){N.removePhoto();photo='';home();},
home:function(){N.setHome(!N.isHome());},android:function(){N.open('android');}};
document.addEventListener('click',function(e){
if(mode&&!e.target.closest('[data-media]')){N.stop();end();return;}
var t=e.target.closest('.btn,.greet,[data-do]');if(!t){arm();return;}
var a=t.getAttribute('data-do'),v=t.getAttribute('data-val');
if(t.id==='greet')welcome();else if(a)ACT[a]();else if(v!==null){var key=t.parentNode.getAttribute('data-key');S[key]=typeof D[key]==='number'?Number(v):v;save();theme();sync();}
else if(t.getAttribute('data-pin')){var p=S.pins[t.getAttribute('data-pin')];N.openApp(p.p,p.c);}else if(t.getAttribute('data-open'))N.open(t.getAttribute('data-open'));else if(t.getAttribute('data-media'))N.media(t.getAttribute('data-media'));arm();});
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
