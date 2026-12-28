'use strict';
const $=s=>document.querySelector(s), $$=s=>Array.from(document.querySelectorAll(s));
const icons={
  play:'M6 4.5Q6 2.5 8 3.7L21 11Q22.8 12 21 13L8 20.3Q6 21.5 6 19.5Z',
  pause:'M5 4H10V20H5ZM14 4H19V20H14Z',
  next:'M2 5L12 11.6V5L22 12L12 19V12.4L2 19Z',
  prev:'M22 5L12 11.6V5L2 12L12 19V12.4L22 19Z',
  heart:'M12 21C10 19 2 14 2 8.6C2 2.8 9 1.9 12 6.5C15 1.9 22 2.8 22 8.6C22 14 14 19 12 21Z',
  search:'M20.8 20.8L16 16M18 10.5A7.5 7.5 0 1 1 3 10.5A7.5 7.5 0 1 1 18 10.5Z',
  house:'M3.2 10.2L12 3L20.8 10.2V20.7H15V14H9V20.7H3.2Z',
  library:'M3 4V20M8 4V20M13 5L17 4L21 19L17 20Z',
  adjust:'M3 6H6M10 6H21M3 18H12M16 18H21M3 12H15M19 12H21M10 6A2 2 0 1 1 6 6A2 2 0 1 1 10 6M19 12A2 2 0 1 1 15 12A2 2 0 1 1 19 12M16 18A2 2 0 1 1 12 18A2 2 0 1 1 16 18',
  down:'M5 9L12 16L19 9',left:'M15 5L8 12L15 19',right:'M9 5L16 12L9 19',
  wave:'M2 11V13M6 7V17M10 3V21M14 6V18M18 9V15M22 11V13',
  close:'M5 5L19 19M19 5L5 19',
  drop:'M12 2C10 6 5 10 5 14A7 7 0 0 0 19 14C19 10 14 6 12 2ZM9 14Q9 16 11 17',
  contrast:'M12 3A9 9 0 1 0 12 21A9 9 0 1 0 12 3ZM12 3V21M9 4.5V19.5M6 5.5V18.5',
  shuffle:'M3 6H5Q8 6 12 12T19 18H21M18 15L21 18L18 21M3 18H5Q7 18 9 15M15 9Q17 6 19 6H21M18 3L21 6L18 9',
  repeat:'M3 11V9Q3 5 7 5H20L17 2M17 8L20 5M21 13V15Q21 19 17 19H4L7 22M7 16L4 19'
};
function icon(key,solid=['play','pause','prev','next'].includes(key)) {
 return '<svg viewBox="0 0 24 24" aria-hidden="true" fill="'+(solid?'currentColor':'none')+'" stroke="currentColor" stroke-linecap="round" stroke-linejoin="round" stroke-width="'+(solid?1.25:1.85)+'"><path d="'+icons[key]+'"/></svg>';
}
$$('[data-icon]').forEach(n=>n.innerHTML=icon(n.dataset.icon));
const songs=[['Sóng đêm','Nha Trang','#035b96'],['Mưa bên ô cửa','Hà Nội','#872056'],['Gió qua rừng','Đà Lạt','#206155'],['Bến chiều','Hội An','#944332'],['Thành phố ngủ','Sài Gòn','#573188'],['Nước chảy qua đá','Cao Bằng','#165667']];
const audio=$('#sound'),player=$('#player'),dock=$('#dock'),slider=$('#progress');
let index=0,lead=0,view=0,shuffled=false,stars=new Set([0,2]),timer,drag=false;
try{stars=new Set(JSON.parse(localStorage.getItem('liquidStars')||'[0,2]'))}catch{}
const art=i=>(i%3*50)+'% '+(i<3?'0%':'100%');
const time=t=>Math.floor(t/60)+':'+String(Math.floor(t%60)).padStart(2,'0');
function say(t) {
 const toast=$('#toast');toast.textContent=t;toast.classList.add('show');
 clearTimeout(timer);timer=setTimeout(()=>toast.classList.remove('show'),1550);
}
function clicked(node,name,title) {
 node.innerHTML=icon(name);
 node.setAttribute('aria-label',title);
}
function flip(el,b) {el.setAttribute('aria-pressed',String(b))}
function small(on){
 dock.classList.toggle('small',on);
 $('#dock nav').inert=on;
 $$('.tiny').forEach(b=>b.inert=!on);
}
function select(n,play=false) {
 if(n!==index || !audio.getAttribute('src')){
    index=n;
    audio.src='s'+index+'.m4a';
    seekUI(0);
 }
 const [title,place]=songs[index];
 $$('#open strong,#player h2').forEach(el=>el.textContent=title);
 $$('#open .city,#player .city').forEach(el=>el.textContent=place);
 $$('#open .art,.fog,.cover').forEach(n=>n.style.setProperty('--art',art(index)));
 $('#open').setAttribute('aria-label','Mở trình phát · '+title);
 if(play) audio.play().catch(e=>{if(e.name!=='AbortError')say('Chưa phát được, hãy thử lại')});
 refresh();
}
function refresh(){
 const active=!audio.paused;
 const leadOn=lead===index && active;
 clicked($('#playLead'),leadOn?'pause':'play',(leadOn?'Tạm dừng ':'Phát ')+songs[lead][0]);
 $$('.play').forEach(p=>clicked(p,active?'pause':'play',active?'Tạm dừng':'Phát'));
 document.body.classList.toggle('playing',active);
 $$('.row').forEach(row=>{
    const on=+row.dataset.i===index;
    row.classList.toggle('active',on);
    const status=row.querySelector('.status');
    status.innerHTML=on?(active?'<span class="bars"><i></i><i></i><i></i><i></i></span>':icon('play')):'';
 });
 $$('[data-save],#favorite').forEach(b=>{
   const liked=stars.has(+(b.dataset.save??index));
   b.classList.toggle('liked',liked);flip(b,liked);
   b.innerHTML=icon('heart',liked);b.setAttribute('aria-label',liked?'Bỏ yêu thích':'Yêu thích');
 });
}
function toggle(i){ if(index===i && !audio.paused) audio.pause();else select(i,true) }
function skip(d){ select((index+(shuffled&&d>0?1+Math.floor(Math.random()*(songs.length-1)):d)+songs.length)%songs.length,true) }
function seekUI(t){
 const total=audio.duration||36;
 slider.max=total;slider.value=t;
 document.documentElement.style.setProperty('--p',100*t/total+'%');
 const times=$$('.times time');times[0].textContent=time(t);times[1].textContent=time(Math.round(total));
}
slider.oninput=()=>{drag=true;seekUI(+slider.value)};
slider.onchange=()=>{audio.currentTime=+slider.value;drag=false};
slider.onpointercancel=()=>drag=false;
audio.ontimeupdate=()=>{if(!drag)seekUI(audio.currentTime)};
audio.onplay=audio.onpause=refresh;
audio.onended=()=>skip(1);
function favorite(i){
 if(stars.has(i))stars.delete(i);else stars.add(i);
 try{localStorage.setItem('liquidStars',JSON.stringify([...stars]))}catch{}
 if(view===1)renderOther();
 refresh();
}
function list(el,ids) {
 el.replaceChildren();
 ids.forEach(i=>{
   const [title,place]=songs[i], row=document.createElement('div');
   row.className='row';row.dataset.i=i;
   row.innerHTML='<button><span class="art" style="--art:'+art(i)+'"></span><span class="text"><strong>'+title+'</strong><span class="city">'+place+'</span></span><span class="status"></span></button><button data-save="'+i+'"></button>';
   row.firstChild.onclick=()=>toggle(i);
   row.lastChild.onclick=()=>favorite(i);
   el.append(row);
 });
}
function arrows(){
 const shelf=$('.shelf');
 $('#before').disabled=shelf.scrollLeft<2;
 $('#after').disabled=shelf.scrollLeft>=shelf.scrollWidth-shelf.clientWidth-2;
}
function feature(n) {
 lead=(n+songs.length)%songs.length;
 const [title,place,color]=songs[lead];
 $('.sky').style.setProperty('--shade',document.body.classList.contains('mono')?'#3c4452':color);
 $('.picture').style.setProperty('--art',art(lead));
 $('.picture').classList.remove('enter');void $('.picture').offsetWidth;$('.picture').classList.add('enter');
 $('#details strong').textContent=title;$('#details .city').textContent=place;
 $$('#dots button').forEach((b,i)=>b.classList.toggle('current',i===lead));
 const shelf=$('.shelf');shelf.replaceChildren();
 songs.forEach(([name,city],i)=>{
   if(i===lead)return;
   const tile=document.createElement('button');tile.className='tile';
   tile.innerHTML='<span class="art" style="--art:'+art(i)+'"></span><strong>'+name+'</strong><span class="city">'+city+'</span>';
   tile.onclick=()=>{select(i,true);expand()};shelf.append(tile);
 });
 shelf.scrollLeft=0;arrows();refresh();
}
function renderOther(){
 const fold=v=>v.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g,'').replaceAll('đ','d');
 $('#otherTitle').textContent=view===1?'Đã yêu thích':'Tìm kiếm';
 $('#search').hidden=view!==2;
 const ids=songs.map((_,i)=>i).filter(i=>view===1?stars.has(i):fold(songs[i].join(' ')).includes(fold($('#search input').value.trim())));
 list($('#results'),ids);
 if(!ids.length) $('#results').innerHTML='<p>'+(view===1?'Chạm trái tim để lưu âm thanh.':'Không có kết quả phù hợp.')+'</p>';
 refresh();
}
function page(n) {
 view=n;small(false);
 $('#home').hidden=n!==0;$('#other').hidden=!n;
 if(n)renderOther();else arrows();
 $('#lens').style.transform='translateX('+100*n+'%)';
 $$('nav button').forEach((b,i)=>b.setAttribute('aria-current',i===n?'page':'false'));
 window.scrollTo(0,0);
 if(n===2)$('#search input').focus();
}
function expand(){if(!player.open){player.showModal();$('.sheet').scrollTop=0}}
function collapse(){player.close();small(false)}
$('#search input').oninput=renderOther;
$$('nav button').forEach(b=>b.onclick=()=>page(+b.dataset.page));
$('#tinyHome').onclick=()=>page(0);$('#tinySearch').onclick=()=>page(2);
$('#adjust').onclick=()=>{
 const open=$('.tools').classList.toggle('show');
 clicked($('#adjust'),open?'close':'adjust',open?'Đóng tùy chỉnh':'Tùy chỉnh kính');$('#adjust').setAttribute('aria-expanded',open);
};
$('#clear').onclick=e=>{const on=document.body.classList.toggle('clear');flip(e.currentTarget,on);say(on?'Kính trong':'Kính tiêu chuẩn')};
$('#color').onclick=e=>{const off=document.body.classList.toggle('mono');flip(e.currentTarget,!off);$('.sky').style.setProperty('--shade',off?'#3c4452':songs[lead][2]);say(off?'Kính trung tính':'Kính xanh')};
$('#repeat').onclick=e=>{audio.loop=!audio.loop;flip(e.currentTarget,audio.loop)};
$('#shuffle').onclick=e=>{shuffled=!shuffled;flip(e.currentTarget,shuffled)};
$('#favorite').onclick=()=>favorite(index);
$$('.play').forEach(b=>b.onclick=()=>toggle(index));
$$('.next').forEach(b=>b.onclick=()=>skip(1));
$('#prev').onclick=()=>skip(-1);
$('#playLead').onclick=e=>{e.stopPropagation();toggle(lead)};
$('#hero').onclick=()=>{if(lead!==index)select(lead);expand()};
$('#open').onclick=expand;
$('#close').onclick=collapse;
player.addEventListener('click',e=>{if(e.target===player)collapse()});
$('#before').onclick=()=>$('.shelf').scrollBy({left:-$('.shelf').clientWidth*.73,behavior:'smooth'});
$('#after').onclick=()=>$('.shelf').scrollBy({left:$('.shelf').clientWidth*.73,behavior:'smooth'});
$('.shelf').onscroll=arrows;window.addEventListener('resize',arrows);
songs.forEach(([name],i)=>{
 const dot=document.createElement('button');dot.innerHTML='<i></i>';dot.setAttribute('aria-label',name);
 dot.onclick=()=>feature(i);$('#dots').append(dot);
});
function swipes(el,side,vertical){
 let p=null,block=false;
 el.addEventListener('pointerdown',e=>{p=[e.clientX,e.clientY];block=false;
   if(e.target.setPointerCapture)e.target.setPointerCapture(e.pointerId)});
 el.addEventListener('pointercancel',()=>p=null);
 el.addEventListener('pointerup',e=>{
   if(!p)return;
   const dx=e.clientX-p[0],dy=e.clientY-p[1];p=null;
   if(Math.abs(dx)>Math.abs(dy)&&Math.abs(dx)>38){side(dx<0?1:-1);block=true}
   else if(vertical&&Math.abs(dy)>48){vertical(dy);block=true}
 });
 el.addEventListener('click',e=>{if(block){block=false;e.stopPropagation();e.preventDefault()}},true);
}
swipes($('#hero'),d=>feature(lead+d));
swipes($('#mini'),skip,d=>{if(d<0)expand();else small(!dock.classList.contains('small'))});
swipes($('.cover'),skip,d=>{if(d>0)collapse()});
swipes($('.top'),()=>{},d=>{if(d>0)collapse()});
let y=0;
addEventListener('scroll',()=>{
 const pos=Math.max(0,scrollY);
 if(pos<20)small(false);
 if(Math.abs(pos-y)>9){small(pos>55&&pos>y);y=pos}
},{passive:true});
$$('.glass').forEach(el=>el.onpointermove=e=>{
 const r=el.getBoundingClientRect();
 el.style.setProperty('--x',100*(e.clientX-r.left)/r.width+'%');el.style.setProperty('--y',100*(e.clientY-r.top)/r.height+'%');
});
list($('#rows'),songs.map((_,i)=>i));select(0);feature(0);page(0);
swipes($('.handle'),()=>{},d=>{if(d>0)collapse()});
