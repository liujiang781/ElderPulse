// Reproducible landscape, drawn once per viewport. Palette lives in CSS.
export function landscape(){
 let seed=44
 const rand=()=> (seed=seed*16807%2147483647)/2147483647
 let s='<svg viewBox="0 0 1600 1000" preserveAspectRatio="xMidYMid slice" width="100%" height="100%"><defs><linearGradient id="sky" x2="0" y2="1"><stop stop-color="var(--sky)"/><stop offset=".38" stop-color="var(--light)"/><stop offset="1" stop-color="var(--hill)"/></linearGradient><radialGradient id="halo"><stop stop-color="#fffadc"/><stop offset="1" stop-color="#fff7cb" stop-opacity="0"/></radialGradient></defs><path fill="url(#sky)" d="M0 0H1600V1000H0Z"/><circle cx="1060" cy="193" r="273" fill="url(#halo)"/><circle cx="1060" cy="193" r="59" fill="#fffce9"/>'
 for(let j=0;j<7;j++){
  let path='M-10 1100',trees=''
  for(let x=-10;x<1620;x+=4){
   const d=Math.abs(x-1030)/1000
   let y=293+j*89-d*(132+42*j)+Math.sin(x/112+j*4)*33+Math.sin(x/54-j*5)*12+Math.sin(x/18+j)*4+rand()*4
   path+='L'+x+' '+y.toFixed(0)
   if(j>1&&rand()>.19){
    const h=Math.floor((j-1)*(2+rand()*8)),w=h*.21
    trees+='<path d="M'+x+' '+(y+6).toFixed(0)+' l'+w+' -'+h+' l'+w+' '+h+'Z"/>'
   }
  }
  s+='<g fill="var(--hill)" opacity="'+(.12+j*.09)+'"><path d="'+path+'L1620 1100Z"/>'+trees+'</g>'
 }
 for(let i=0;i<8;i++)s+='<path transform="translate('+(775+rand()*180)+' '+(132+rand()*75)+') scale('+(.3+rand()*.65)+')" d="M-13 -5Q-4 -5 0 1Q5 -6 14 -4Q4 -3 0 4Q-4 -2 -13 -5" fill="var(--hill)"/>'
 return s+'</svg>'
}
export const palettes=[
 ['杏雨','#efae8c','#ffe9c9','#426b66','#b44727','#273d39'],
 ['青岚','#7ec5c6','#e9f6ed','#204958','#12696a','#153441'],
 ['藤雾','#c6acd9','#ffe3e0','#59496e','#754694','#382843'],
 ['落日','#f78c70','#ffdf96','#613655','#a52a46','#432539'],
 ['海盐','#93b6e3','#eef3fe','#31558a','#245ba6','#182d52']
]
export const paths={
 home:'M3 10L12 3l9 7v11h-6v-7H9v7H3Z',
 records:'M12 4v16M4 12h16 M3 3h18v18H3Z',
 stats:'M3 3v18h18M6 15l5-6 4 3 6-8',
 reports:'M5 2h10l4 4v16H5Z M9 10h6M9 14h6M9 18h3',
 chat:'M21 11a9 8 0 1 1-17 4l-1 6 6-2 M4 15a9 8 0 1 1 17-4 M8 11h.1M12 11h.1M16 11h.1',
 notices:'M3 9h5l12-5v16L8 15H3ZM8 9v6l2 6H6l-2-6',
 archive:'M2 5h7l3 3h10v12H2ZM12 11v6M9 14h6',
 alerts:'M12 3L2 21h20ZM12 10v4M12 17v.2',
 users:'M16 8a4 4 0 1 1-8 0a4 4 0 1 1 8 0M4 21a8 7 0 0 1 16 0',
 relations:'M8 14l6-6M9 6l2-2a6 6 0 0 1 9 9l-2 2M15 18l-2 2a6 6 0 0 1-9-9l2-2',
 color:'M12 21a9 9 0 1 1 9-9q0 4-4 4h-3q-3 0-1 3t-1 2M7 11h.5M10 7h.5M15 8h.5M17 12h.5',
 bell:'M4 18q2-3 2-9a6 6 0 1 1 12 0q0 6 2 9ZM10 21h4',
 plus:'M12 4v16M4 12h16',exit:'M11 3H4v18h7M9 12h13l-5-5M22 12l-5 5',
 arrow:'M4 12h16l-6-6M20 12l-6 6',close:'M5 5l14 14M5 19L19 5',
 logo:'M2 12Q2 2 12 2T22 12T12 22T2 12M2 12h5l3-6 4 12 3-6h5'
}
