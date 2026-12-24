// Original pixel drawing. Run with node art-source/fase8/line.cjs from Proyecto.
// Escribe la referencia 32x32 en art-source/referencia/atlas_32; el lote 2.5D
// (art-source/export-tools/build_pixel_art.py) genera el atlas publicado 64x64.
const fs=require('fs'),path=require('path'),z=require('zlib')
function u(i){let b=Buffer.alloc(4);b.writeUInt32BE(i>>>0);return b}
function chunk(t,x){let b=Buffer.concat([Buffer.from(t),x]),c=-1;for(let n of b){c^=n;for(let i=8;i--;)c=(c>>>1)^((c&1)?0xedb88320:0)}return Buffer.concat([u(x.length),b,u(~c)])}
const sheets=Buffer.alloc(256*256*4)
let row=0
for(let [o,colors] of Object.entries({onice:'d5abff 9c51d4 52237b 372e50 726684 bdb3cf',alba:'78eaff 4374d5 233a86 987252 e2bf78 fff8d0',raiz:'e8fa7e 7bb945 236041 654336 ae774a e7bb74',astro:'ffc867 eb632c 962b31 363767 595aa5 b1bbff'}))
for (let set of ['campana','gala']){
for(let n=0;n<8;n++){
const role='raso'
let key=[o,role,set].join('_'),p=Array.from({length:32},()=>Array(32).fill('.')),pal=Object.fromEntries([...'abcsmh'].map((k,i)=>[k,colors.split(' ')[i]]))
Object.assign(pal,{k:'161324',d:'372233',r:'804634',f:'cc784a',l:'ffb774',g:'eea945',y:'fff093',w:'ffffef',t:'ad6852'})
function put(x,y,s){s.trim().split('/').forEach((line,j)=>[...line].forEach((v,i)=>{if(v!=='.')p[y+j][x+i]=v}))}
let horse=role==='jinete',big=role==='pesado',queen=role==='reina',king=role==='rey',royal=king||queen,x=horse?10:16,y=horse?10:big?14:royal?12:15,gala=set==='gala'
put(10,24,'ssmmss..smms/smsss...ssms/ssms....ssms/ssgs....ssgs/ssms....ssmms/sssss...ssssss')
put(x-7,y-2,'..cccccccccc/.cbababbbbbcc/cabbbbbbbbbbcc/cbbccccccccbbc/cbcsssssssscbc/bccssssssssccc/cccssssssssccc')
put(x-5,y,'ssmmmmmmss/smhmmmmmsm/hhhmmmmmms/hhmmmmsmss/hmmsssssss/ssmmssssss/ddddggdddd/mhmmssmmsm/mmmsbbssms/ssscbbcscs')
put(x-7,y,'shhms....shhms/hhmmm....hmmss/hmsss....mmsss/.sms......sms/.sss......sss/.rrr......rrr/.smm......smm')
if(gala)put(x-8,y-1,'.gggg......gggg/yhhmmg....ghhmmg/gggggggggggggggg/..gs.gyaagysg.g/....gmgaagmg/.....gmbbmg/......gggg/......gbbg/......gaag/......gbbg/......gbbg/......gggg')
put(x-5,y-9,'..ddddddd/.ddrdddrdd/ddrrdddrddd/ddddrdddddd/ddflffffrd/ddfkkffkkd/.dflffffrd/.drffffrrd/..drfrrrd/...ccggc')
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
put(8,17,'..gggg/.ghhhmg/ghmmmmsg/gmmbbssg/gmbabssg/gsbbbssg/.gssmsg/..gggg')
put(10,20,['aaa/aba/aaa','.a/aa/.a','aa/.a/.a','.a/aaa/.a','aa/a/aa','a.a/.a/a.a','a.a/aaa/a.a','aa/aaa/aa'][n])
for(let j=0;j<32;j++)for(let i=0;i<32;i++){
let v=p[j][i];if(v==='.'&&[[1,0],[-1,0],[0,1],[0,-1]].some(([a,b])=>pal[p[j+b]?.[i+a]]))v='k'
if(pal[v])Buffer.from(pal[v]+'ff','hex').copy(sheets,4*((32*row+j)*256+32*n+i))
}
}
row++
}
const raw=Buffer.concat(Array.from({length:256},(_,i)=>Buffer.concat([Buffer.alloc(1),sheets.subarray(i*1024,(i+1)*1024)])))
fs.writeFileSync(path.join(__dirname,'../referencia/atlas_32/line_units.png'),Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),chunk('IHDR',Buffer.concat([u(256),u(256),Buffer.from([8,6,0,0,0])])),chunk('IDAT',z.deflateSync(raw)),chunk('IEND',Buffer.alloc(0))]))
