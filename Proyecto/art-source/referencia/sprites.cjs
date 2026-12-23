const fs=require('fs'),z=require('zlib')
function u(i){let b=Buffer.alloc(4);b.writeUInt32BE(i>>>0);return b}
function chunk(t,x){let b=Buffer.concat([Buffer.from(t),x]),c=-1;for(let n of b){c^=n;for(let i=8;i--;)c=(c>>>1)^((c&1)?0xedb88320:0)}return Buffer.concat([u(x.length),b,u(~c)])}
let all={},csv=['id,archivo,ancho,alto,pivote_x,pivote_y,estado']
fs.mkdirSync('arte',{recursive:true})
for(let [o,colors] of Object.entries({onice:'d5abff 9c51d4 52237b 372e50 726684 bdb3cf',alba:'78eaff 4374d5 233a86 987252 e2bf78 fff8d0',raiz:'e8fa7e 7bb945 236041 654336 ae774a e7bb74',astro:'ffc867 eb632c 962b31 363767 595aa5 b1bbff'}))
for(let role of ['raso','jinete','pesado','lancero','reina','rey'])for(let set of ['campana','gala']){
let key=[o,role,set].join('_'),p=Array.from({length:32},()=>Array(32).fill('.')),pal=Object.fromEntries([...'abcsmh'].map((k,i)=>[k,colors.split(' ')[i]]))
Object.assign(pal,{k:'161324',d:'372233',r:'804634',f:'cc784a',l:'ffb774',g:'eea945',y:'fff093',w:'ffffef',t:'ad6852'})
function put(x,y,s){s.trim().split('/').forEach((line,j)=>[...line].forEach((v,i)=>{if(v!=='.')p[y+j][x+i]=v}))}
let horse=role==='jinete',big=role==='pesado',queen=role==='reina',king=role==='rey',royal=king||queen,x=horse?10:16,y=horse?10:big?14:royal?12:15,gala=set==='gala'
if(!horse){
put(10,24,'ssmmss..smms/smsss...ssms/ssms....ssms/ssgs....ssgs/ssms....ssmms/sssss...ssssss')
if(royal)put(7,14,'...cccccccccccc/...cbbbbbbbbbbc/..cbbbbbbbbbbbc/..cbabbbbbbbbcc/.ccbabbbbbbbcbcc/.cbbabbbbbbccbbc/.cbbbbbbbcccabbc/cbbbabbbcccaabbcc/cbbbabbcccbabbbbc/cbbbbcccccbabbbbc/cbbbcccccbbabbcbc/cbbcccccbbbabbcbcc/cbccccccbbbabccccc/cccccc..cccccccccc/gggg....gggggggggg')
}
put(x-7,y-2,'..cccccccccc/.cbababbbbbcc/cabbbbbbbbbbcc/cbbccccccccbbc/cbcsssssssscbc/bccssssssssccc/cccssssssssccc')
put(x-5,y,'ssmmmmmmss/smhmmmmmsm/hhhmmmmmms/hhmmmmsmss/hmmsssssss/ssmmssssss/ddddggdddd/mhmmssmmsm/mmmsbbssms/ssscbbcscs')
put(x-7,y,'shhms....shhms/hhmmm....hmmss/hmsss....mmsss/.sms......sms/.sss......sss/.rrr......rrr/.smm......smm')
if(gala)put(x-8,y-1,'.gggg......gggg/yhhmmg....ghhmmg/gggggggggggggggg/..gs.gyaagysg.g/....gmgaagmg/.....gmbbmg/......gggg/......gbbg/......gaag/......gbbg/......gbbg/......gggg')
if(big){put(6,12,'..hhhhhhh..hhhhh/.hhmmmmmmmmmmmmms/hhmmssssssssssssms/hmmmssssssssssssss/sssss..........sss');put(19,14,'hhhhhmmms/hhmmmmmms/ggggggggg/ssmmmmmss/.smmmmmms/.sssssss/.smhmmss/.smmmsss/.ssmmss/.sdrrrd/..srrs')}
if(queen)put(8,7,'..bbbbbbbbbb/.baabbbbbbbbc/baabbbbbbbbcc/babcccccccccbc/bbc........cbc/bbc........cbc/bc..........cc/bc..........cc/cc..........cc/cc..........cc')
if(royal||role==='raso'){
put(x-5,y-9,'..ddddddd/.ddrdddrdd/ddrrdddrddd/ddddrdddddd/ddflffffrd/ddfkkffkkd/.dflffffrd/.drffffrrd/..drfrrrd/...ccggc')
if(king)put(12,9,'rfffffrd/rrlrrlrd/rrddddrd/.rrrddd/..rrdd/...rd')
if(royal)put(10,1,queen?'.....y/y....g....y/gg..gyg..gg/.gggyagggg/.ygggbgggg/.ggggggggg':'y....y....y/gg..ggg..gg/gygggygggyg/gmggbabbgmg/gygggbgggyg/ggggggggggg')
else put(10,4,'....ddddd/..ddrrddddd/.drdddrddrdd/drdddrdddddd/ddddddddddd/dd.......dd')
}else{
put(x-5,y-8,'...hhmmms/..hhmmmms/.hhmmhmmms/hhmmmhmmmms/hmmssgssmms/sskkkkkkkss/.skaakkaks/.smssgssms/..sssgsss')
if(!big)put(x-2,y-9,'..abbc/.abbbc/..c..cc')
}
if(role==='lancero'){
for(let i=0;i<24;i++)put(26-Math.floor(i/5),6+i,'rg')
put(25,1,'..w/.wh/.hh/hhm/hms/.s/.g');put(22,8,'baabbb/..bbc/..c');put(23,19,'rrr/smm')}
if(role==='raso')put(8,17,'..gggg/.ghhhmg/ghmmmmsg/gmmbbssg/gmbabssg/gsbbbssg/.gssmsg/..gggg')
if(big)put(3,12,'..gggggggggg/.ghhhhhhhhhhg/ghmmmmmmmmmmmg/gmsggggggggsmg/gmgbbbbbbbbcsg/gmgbbbabbbbcsg/gmgbbaaabbbcsg/gmgbaayaabbcsg/gmgbbaaabbbcsg/gmgbbbabbbbcsg/gmgbbbabbbbcsg/gmgbbbabbbbcsg/gmgbbbabbbbcsg/gmgcccccccccsg/gmggggggggggsg/.gmmmmmmmmmgg/..gggggggggg')
if(king)put(24,10,'.y./ygy/.g/.g/.g/.g/.g/.g/rrr/rrr/.g/.g/.g/.g/.g/.g/.g/.g/.g/.g')
if(horse){
put(2,16,'..ddddrtttttttttrrrdd/..ddrrtlllltttttrrrrrd/.ddrrttttttttrrrrrrrrd/dddrtttttttrrrrrrrrdd/dddrttttrrrrrrrrddddd/dd.rrrddddddddddrrrd/d..rrd.rrd.....drrd/d.rrd..rrd.....drdrrd/..rrd..rrd.....drd.rrd/..rd...rrd....drd...rd/..rd...drd....drd...rd/..rd....rd....rd....rd/..ddd...ddd...ddd...ddd')
put(16,9,'....d...d/...dd..rd/..ddrrtrrd/.ddrrttttrd/ddrrttyyrrrd/ddrttgykrrrrd/ddrttggrrddrrd/drttgrrdd.drrd/rttgrrd....dd/rgggrd/ggbrd/gbbrd/bbbd/cccd')
put(6,15,'ggggggggggg/bbbbbbabbcg/bbbbaayabcg/bbbbbbabbcg/bbbbbbbbbcg/ggggggggggg/..smmss/...sssss')
}
if(big&&gala){put(19,14,"yyggggggg/yhhhhhhhg/ggggggggg/ssmmgmmss");put(5,16,"yyyyyyyyyy/gggggggggg/ggbbggbbgg/ggbgyygbgg/ggbbggbbgg/ggbbggbbgg/ggbbggbbgg/ggbbggbbgg/ggbbggbbgg/gggggggggg")}
let buf=[]
for(let j=0;j<32;j++){buf.push(0);for(let i=0;i<32;i++){let v=p[j][i];if(v==='.'&&[[1,0],[-1,0],[0,1],[0,-1]].some(([a,b])=>pal[p[j+b]?.[i+a]]))v='k';buf.push(...Buffer.from(pal[v]?pal[v]+'ff':'00000000','hex'))}}
let png=Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),chunk('IHDR',Buffer.concat([u(32),u(32),Buffer.from([8,6,0,0,0])])),chunk('IDAT',z.deflateSync(Buffer.from(buf))),chunk('IEND',Buffer.alloc(0))])
fs.writeFileSync('arte/'+key+'.png',png);all[key]=png.toString('base64');csv.push(key+',arte/'+key+'.png,32,32,16,30,candidato')
}
fs.writeFileSync('manifiesto.csv',csv.join('\n'));fs.writeFileSync('sprites.json',JSON.stringify(all))
