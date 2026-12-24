// Original march poses (32x32). Run with node art-source/fase8/march.cjs from Proyecto.
// Escribe la referencia 32x32 en art-source/referencia/atlas_32; el lote 2.5D la
// convierte en el atlas publicado de 64x64 por celda.
const fs=require('fs'),path=require('path'),z=require('zlib')
function u(i){let b=Buffer.alloc(4);b.writeUInt32BE(i>>>0);return b}
function chunk(t,x){let b=Buffer.concat([Buffer.from(t),x]),c=-1;for(let n of b){c^=n;for(let i=8;i--;)c=(c>>>1)^((c&1)?0xedb88320:0)}return Buffer.concat([u(x.length),b,u(~c)])}

// Columns: standard classes then eight founder pawns. Each uniform uses five rows.
const W=14*32, H=8*5*32, sheet=Buffer.alloc(W*H*4)
const roles=['raso','jinete','pesado','lancero','reina','rey',...Array(8).fill('raso')]
let uniform=0
for(let [o,colors] of Object.entries({onice:'d5abff 9c51d4 52237b 372e50 726684 bdb3cf',alba:'78eaff 4374d5 233a86 987252 e2bf78 fff8d0',raiz:'e8fa7e 7bb945 236041 654336 ae774a e7bb74',astro:'ffc867 eb632c 962b31 363767 595aa5 b1bbff'}))
for (const set of ['campana','gala']){
for (let col=0;col<14;col++)for(let pose=1;pose<=5;pose++){
const role=roles[col],n=col-6
const gait=[0,-1,-2,1,2,0][pose],rise=[0,0,1,1,0,0][pose]
let key=[o,role,set].join('_'),p=Array.from({length:32},()=>Array(32).fill('.')),pal=Object.fromEntries([...'abcsmh'].map((k,i)=>[k,colors.split(' ')[i]]))
Object.assign(pal,{k:'161324',d:'372233',r:'804634',f:'cc784a',l:'ffb774',g:'eea945',y:'fff093',w:'ffffef',t:'ad6852'})
function put(x,y,s){
 s.split('/').forEach((line,j)=>[...line].forEach((v,i)=>{
  if(v==='.')return
  let a=x+i,b=y+j
  if(y===14 && x===7 && j>6) a-=Math.round((j-6)*Math.abs(gait)/6) // cape
  if(x===8 && y===17 || x===10 && y===20 || big && (x===3 || x===5)) {
   a-=big?Math.sign(gait):Math.abs(gait); b-=rise
  }
  if(horse && x===16 && y===9)b-=rise
  if(king && x===24)b-=rise
  if(a<0||a>31||b<0||b>31)throw Error(key+' '+a+','+b)
  p[b][a]=v
 }))
}
let horse=role==='jinete',big=role==='pesado',queen=role==='reina',king=role==='rey',royal=king||queen,x=horse?10:16,y=horse?10:big?14:royal?12:15,gala=set==='gala'
if(!horse){
// Two separate planted and flexed legs, with knee, greave and sole.
for(const side of [-1,1]){
 const forward=side*gait, lift=forward<0?rise+1:0
 const ankle=(side<0?10:18)+forward
 put(side<0?10:18,23,'smmss/ssmss')
 put(ankle,25-lift,'smms/sggs/ssms/ssmms/sssss')
}
if(royal)put(7,14,'...cccccccccccc/...cbbbbbbbbbbc/..cbbbbbbbbbbbc/..cbabbbbbbbbcc/.ccbabbbbbbbcbcc/.cbbabbbbbbccbbc/.cbbbbbbbcccabbc/cbbbabbbcccaabbcc/cbbbabbcccbabbbbc/cbbbbcccccbabbbbc/cbbbcccccbbabbcbc/cbbcccccbbbabbcbcc/cbccccccbbbabccccc/cccccc..cccccccccc/gggg....gggggggggg')
}
put(x-7,y-2,'..cccccccccc/.cbababbbbbcc/cabbbbbbbbbbcc/cbbccccccccbbc/cbcsssssssscbc/bccssssssssccc/cccssssssssccc')
put(x-5,y,'ssmmmmmmss/smhmmmmmsm/hhhmmmmmms/hhmmmmsmss/hmmsssssss/ssmmssssss/ddddggdddd/mhmmssmmsm/mmmsbbssms/ssscbbcscs')
put(x-7,y,'shhms....shhms/hhmmm....hmmss/hmsss....mmsss/.sms......sms/.sss......sss/.rrr......rrr/.smm......smm')
if(gala)put(x-8,y-1,'.gggg......gggg/yhhmmg....ghhmmg/gggggggggggggggg/..gs.gyaagysg.g/....gmgaagmg/.....gmbbmg/......gggg/......gbbg/......gaag/......gbbg/......gbbg/......gggg')
if(big){put(6,12,'..hhhhhhh..hhhhh/.hhmmmmmmmmmmmmms/hhmmssssssssssssms/hmmmssssssssssssss/sssss..........sss');put(19,14,'hhhhhmmms/hhmmmmmms/ggggggggg/ssmmmmmss/.smmmmmms/.sssssss/.smhmmss/.smmmsss/.ssmmss/.sdrrrd/..srrs')}
if(queen)put(8,7,'..bbbbbbbbbb/.baabbbbbbbbc/baabbbbbbbbcc/babcccccccccbc/bbc........cbc/bbc........cbc/bc..........cc/bc..........cc/cc..........cc/cc..........cc')
if(n>=0){
const [dark,lit,skin,light,shade]=[
'202139 424b84 b9643b ffb969 713325','822637 dc5933 fba376 ffd2a5 bd5742',
'91392d e86c2d de8051 ffb47a 963523','c78852 ffe698 f6ab7b ffe3a3 b95a44',
'291934 57324f b96239 ffab62 79322b','2e202f 764138 df8453 ffb974 91372a',
'8e89b1 e5e3fa da7847 ffbc81 8c4035','342a43 6b647e 874332 c97544 572839'
][n].split(' ')
Object.assign(pal,{D:dark,H:lit,F:skin,L:light,R:shade})
put(11,7,'.DDDDDDDD/.DFFFFFFFR/DRFLFFFFFRD/DRkkFFkkFRD/DRFLFFFFFRD/.RFFFRFFRR/..RFFFFRR/...RRRRR')
const styles=[
'...DDDDDDDD/..DHHDDDDDDD/.DDDDDDDDDDD/aaaaaaaaaaaa/bbbbbbbbbbbb/bb........b/b..',
'...DDDDDD/...DHHHHDDD/..DHHDDHHDDD/.DHHD..DDHHDD/.DHD......DDD/.DD........DD/.DD........DD/DH.........HD/.DH.......HD/.gg.......gg/.HD.......HD',
'....FFFFF/...FLLFFFF/..FLLLFFFFR/.DFFFFFFFFRD/.DD.......DD/.DD.......DD/.DD.......DD/.DD.......DD/.DHHDDDDDHHD/.DHHHDDHHHDD/..DHHHHHHDD/...DDHHHDD/....DDDD',
'..HHHHHHHH/.HHHHHHHHHH/HHHHHHHHHHD/HHHHHHHHDDD/HHHHHD...DD/DHHD......DD/DHD.......DD/DHD.......DD/DHD.......DD/DHD.......DD',
'...DDDD.DD/.DDHHDDDDDD/DDHDDDHHDDDD/DHDDD.DDDDHDD/DDDD......DDD/DDD.......DDD/DD.........DD/DDD.......DDD/.gD.......DgD/DD.........DD',
'...DDDDDDD/..DHHDDDHDD/.DHHDDDDHHDD/DDDDDDDDDDHD/DDD.......DD/DD.........D/.D........DD/.DD.......DD/..DDDDDDDDD/..DDDFFDDDD/...DDDDDDD',
'.......HHHHHH/....HHHHHHHD/..HHHHHHHHD/.HHHHHHHDDD/DHHHDDD...D/DHDD......DD/DD.........D/D',
'...DDDDDDD/..DHHDDDHDD/.DDDDDDDDDDD/.DDDDDDDDDDD/.DD.......DD/.DD.......DD/.DD.......DD/.HH.......HH/.HHHDDDDHHHH/..HHHFFHHHH/...HHHHHHH/....HHHHH'
]
put(10,4,styles[n])

}else if(royal||role==='raso'){
put(x-5,y-9,'..ddddddd/.ddrdddrdd/ddrrdddrddd/ddddrdddddd/ddflffffrd/ddfkkffkkd/.dflffffrd/.drffffrrd/..drfrrrd/...ccggc')
if(king)put(12,9,'rfffffrd/rrlrrlrd/rrddddrd/.rrrddd/..rrdd/...rd')
if(royal)put(10,1,queen?'.....y/y....g....y/gg..gyg..gg/.gggyagggg/.ygggbgggg/.ggggggggg':'y....y....y/gg..ggg..gg/gygggygggyg/gmggbabbgmg/gygggbgggyg/ggggggggggg')
else put(10,4,'....ddddd/..ddrrddddd/.drdddrddrdd/drdddrdddddd/ddddddddddd/dd.......dd')
}else{
put(x-5,y-8,'...hhmmms/..hhmmmms/.hhmmhmmms/hhmmmhmmmms/hmmssgssmms/sskkkkkkkss/.skaakkaks/.smssgssms/..sssgsss')
if(!big)put(x-2,y-9,'..abbc/.abbbc/..c..cc')
}
if(role==='lancero'){
for(let i=0;i<24;i++)put(26-Math.floor(i/5)+Math.round((12-i)*gait/20),6+i,'rg')
put(25+Math.sign(gait),1,'..w/.wh/.hh/hhm/hms/.s/.g');put(22+Math.sign(gait),8,'baabbb/..bbc/..c');put(23,19,'rrr/smm')}
if(role==='raso')put(8,17,'..gggg/.ghhhmg/ghmmmmsg/gmmbbssg/gmbabssg/gsbbbssg/.gssmsg/..gggg')
if(big)put(3,12,'..gggggggggg/.ghhhhhhhhhhg/ghmmmmmmmmmmmg/gmsggggggggsmg/gmgbbbbbbbbcsg/gmgbbbabbbbcsg/gmgbbaaabbbcsg/gmgbaayaabbcsg/gmgbbaaabbbcsg/gmgbbbabbbbcsg/gmgbbbabbbbcsg/gmgbbbabbbbcsg/gmgbbbabbbbcsg/gmgcccccccccsg/gmggggggggggsg/.gmmmmmmmmmgg/..gggggggggg')
if(king)put(24,10,'.y./ygy/.g/.g/.g/.g/.g/.g/rrr/rrr/.g/.g/.g/.g/.g/.g/.g/.g/.g/.g')
if(horse){
put(2,16,'..ddddrtttttttttrrrdd/..ddrrtlllltttttrrrrrd/.ddrrttttttttrrrrrrrrd/dddrtttttttrrrrrrrrdd/dddrttttrrrrrrrrddddd/dd.rrrddddddddddrrrd/d..rrd.rrd.....drrd/d.rrd..rrd.....drdrrd/..rrd..rrd.....drd.rrd/..rd...rrd....drd...rd/..rd...drd....drd...rd/..rd....rd....rd....rd/..ddd...ddd...ddd...ddd'.split('/').slice(0,6).join('/'))
// Near and far legs fold in opposing pairs during the jump.
for (const [index,start] of [5,10,18,23].entries()){
 const dx=index%2?gait:-gait, lift=rise*2+(dx<0?1:0)
 put(start,21,'rrd/rrd/rdd')
 put(start+Math.sign(dx),23,'rd/rd/rd')
 put(start+dx,25-lift,'rd/rd/rd/ddd/kkk')
}
put(16,9,'....d...d/...dd..rd/..ddrrtrrd/.ddrrttttrd/ddrrttyyrrrd/ddrttgykrrrrd/ddrttggrrddrrd/drttgrrdd.drrd/rttgrrd....dd/rgggrd/ggbrd/gbbrd/bbbd/cccd')
put(6,15,'ggggggggggg/bbbbbbabbcg/bbbbaayabcg/bbbbbbabbcg/bbbbbbbbbcg/ggggggggggg/..smmss/...sssss')
}
if(n>=0)put(10,20,['aaa/aba/aaa','.a/aa/.a','aa/.a/.a','.a/aaa/.a','aa/a/aa','a.a/.a/a.a','a.a/aaa/a.a','aa/aaa/aa'][n])
if(big&&gala){put(19,14,"yyggggggg/yhhhhhhhg/ggggggggg/ssmmgmmss");put(5,16,"yyyyyyyyyy/gggggggggg/ggbbggbbgg/ggbgyygbgg/ggbbggbbgg/ggbbggbbgg/ggbbggbbgg/ggbbggbbgg/ggbbggbbgg/gggggggggg")}

// Follow-through glint on the guard, weapon or harness.
if(pose===5){
 const [a,b]=horse?[14,15]:big?[10,16]:royal?[15,4]:role==='lancero'?[26,5]:[11,18]
 put(a-1,b-1,'.y/ywy/.y')
}
for(let j=0;j<32;j++)for(let i=0;i<32;i++){
 let v=p[j][i]
 if(v==='.'&&[[1,0],[-1,0],[0,1],[0,-1]].some(([a,b])=>pal[p[j+b]?.[i+a]]))v='k'
 if(pal[v])Buffer.from(pal[v]+'ff','hex').copy(sheet,4*((32*(uniform*5+pose-1)+j)*W+32*col+i))
}
}
uniform++
}
const raw=Buffer.concat(Array.from({length:H},(_,i)=>Buffer.concat([Buffer.alloc(1),sheet.subarray(i*W*4,(i+1)*W*4)])))
fs.writeFileSync(path.join(__dirname,'../referencia/atlas_32/march_units.png'),Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),chunk('IHDR',Buffer.concat([u(W),u(H),Buffer.from([8,6,0,0,0])])),chunk('IDAT',z.deflateSync(raw)),chunk('IEND',Buffer.alloc(0))]))
