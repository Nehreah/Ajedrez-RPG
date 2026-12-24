// Node smoke test for the offline gallery, with a minimal DOM and a deterministic clock.
const fs=require('node:fs'),assert=require('node:assert/strict'),vm=require('node:vm')
process.chdir(require('node:path').resolve(__dirname,'../..'))
const html=fs.readFileSync('docs/GALERIA.html','utf8')
class Item{
 children=[];style={};selectedIndex=0;value=32
 append(...x){this.children.push(...x)}
 setAttribute(k,v){this[k]=v}
 getContext(){return {clearRect(){},drawImage:(im,...a)=>{
  this.source=im;this.rect=a
  if(a.length===8)assert(a[0]>=0&&a[1]>=0&&a[0]+a[2]<=im.width&&a[1]+a[3]<=im.height)
 }}}
}
const nodes={},document={addEventListener(){},createElement:()=>new Item(),getElementById:n=>{
 assert(html.includes('id="'+n+'"'));return nodes[n]??=new Item()
}}
class Image{set src(p){const f=fs.readFileSync(p);this.width=f.readUInt32BE(16);this.height=f.readUInt32BE(20);this.onload()}}
let clock=null
const scope=vm.createContext({window:{matchMedia:()=>({matches:false})},document,Image,console,
 setTimeout:fn=>{clock=fn},clearTimeout:()=>{clock=null}})
vm.runInContext(html.split('<script>')[1].split('</script>')[0],scope)
setImmediate(()=>{
 const q=document.getElementById,buttons=[...q('strip').children,...q('officers').children]
 assert.equal(buttons.length,16)
 for(let order=0;order<4;order++){
  q('order').selectedIndex=order;q('order').onchange()
  buttons.forEach((button,i)=>{
   button.onclick()
   assert.equal(q('name').textContent,button.children[1])
   for(let g=0;g<2;g++){
    q('gear').selectedIndex=g;q('gear').onchange()
    q('play').onclick()
    for(let f=1;f<=5;f++){
     clock()
     const col=[6,7,8,9,10,11,12,13,2,1,3,4,5,3,1,2][i]
     assert.deepEqual(q('hero').source.rect,[col*64,((order*2+g)*5+f-1)*64,64,64,0,0,32,32])
    }
    clock();assert.equal(clock,null)
    assert.equal(q('hero').source,q('poses').children[0].children[0])
   }
  })
 }
 q('play').onclick();clock();q('reduce').checked=true;q('reduce').onchange()
 assert.equal(clock,null);assert(q('play').disabled)
 q('poses').children[3].onclick();assert.equal(clock,null)
 console.log('OK: 128 sequences, 640 poses, stop and reduced motion')
})
