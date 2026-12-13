// Texture review evidence: the Iron Crafting Barrel with a wood-heavy recipe, on the current board and on candidate boards.
const fs=require('fs'),path=require('path');
const {png,hash}=require('E:/Repos/Flight Goggles Compat/design/models/process-box.lib.js');
const A='cb/assets/comedymonkeysaddons';
const rgb=(h)=>[1,3,5].map(i=>parseInt(h.slice(i,i+2),16));
function board(P){const d=new Uint8Array(1024);for(let y=0;y<16;y++)for(let x=0;x<16;x++){
  const line=x%5===0||y%5===0||x===15||y===15;const r=hash(x,y,7);
  const c=line?P.groove:r>0.85?P.hi:r<0.15?P.lo:P.mid;d.set([...rgb(c),255],(y*16+x)*4);}return png(16,16,d);}
const boards={
  current:{lo:'#9d7f57',mid:'#a5875e',hi:'#ad8f66',groove:'#5a4431'},
  ash:{lo:'#8f887a',mid:'#979080',hi:'#9f9888',groove:'#4e4a42'},
};
for(const[k,P]of Object.entries(boards))fs.writeFileSync(path.join(A,`textures/block/review_board_${k}.png`),board(P));
const base=JSON.parse(fs.readFileSync(path.join(A,'models/block/crafting_barrel_iron.json')));
// crafting table (planks 2x2), a stick, an ingot, a torch's coal
const items=['block/oak_planks','block/oak_planks','item/iron_ingot','block/oak_planks','block/oak_planks','item/stick','item/coal',null,'block/spruce_planks'];
const out={parent:'minecraft:block/block',textures:{},elements:[]};
Object.keys(boards).forEach((k,bi)=>{
  const p=k+'_';for(const[t,v]of Object.entries(base.textures))out.textures[p+t]=v;
  out.textures[p+'board']=`comedymonkeysaddons:block/review_board_${k}`;
  const dx=bi*20;
  for(const e of base.elements){const c=JSON.parse(JSON.stringify(e));c.name=p+c.name;c.from[0]+=dx;c.to[0]+=dx;
    for(const f of Object.values(c.faces)){f.texture='#'+p+f.texture.slice(1);delete f.cullface;}out.elements.push(c);}
  const X=[13,8,3],Z=[13,8,3];
  items.forEach((it,i)=>{if(!it)return;const cx=X[i%3]+dx,cz=Z[Math.floor(i/3)];out.textures[p+'i'+i]='minecraft:'+it;
    out.elements.push({name:`${p}item_${i}`,from:[cx-1.75,16,cz-1.75],to:[cx+1.75,16,cz+1.75],
      faces:{up:{texture:`#${p}i${i}`,uv:[0,0,16,16],rotation:180},down:{texture:`#${p}i${i}`,uv:[0,0,16,16]}}});});
});
fs.writeFileSync(path.join(A,'models/block/review_boards.json'),JSON.stringify(out));
