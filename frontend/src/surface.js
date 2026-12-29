const calendarDay=()=>calendarNow().slice(0,10)
const calendarNow=()=>new Date(Date.now()+28800000).toISOString().slice(0,16)
// Tileable relief: light the slopes of a softened random height field.
function glassTile(){
 const n=256, c=document.createElement('canvas')
 c.width=c.height=n
 const ctx=c.getContext('2d'), pixels=ctx.createImageData(n,n)
 let field=Float32Array.from({length:n*n},()=>Math.random())
 const at=(x,y)=>field[(x&255)+((y&255)<<8)]
 for(let j=0;j<3;j++)field=field.map((v,i)=>{
  const x=i%256,y=i>>8
  return (v*4+at(x+1,y)+at(x-1,y)+at(x,y-1)+at(x,y+1))/8
 })
 field.forEach((v,i)=>{
  const x=i%256,y=i>>8
  const slope=at(x-1,y-1)-at(x+1,y+1)
  const level=Math.max(-1,Math.min(1,slope*4+(Math.random()-.5)*.36))
  const tone=level>0?255:25
  pixels.data.set([tone,tone,tone,Math.abs(level)*(level>0?235:108)],4*i)
 })
 ctx.putImageData(pixels,0,0)
 return 'url('+c.toDataURL()+')'
}

const dateField={
 inheritAttrs:false,props:['modelValue','time'],emits:['update:modelValue','change'],
 data:()=>({month:'',today:calendarDay()}),
 computed:{
  days(){
   if(!this.month)return []
   const d=new Date(this.month+'-01T00:00:00Z')
   const count=new Date(Date.UTC(d.getUTCFullYear(),d.getUTCMonth()+1,0)).getUTCDate()
   return [...Array((d.getUTCDay()+6)%7).fill(null),...Array.from({length:count},(_,i)=>this.month+'-'+String(i+1).padStart(2,'0'))]
  }
 },
 methods:{
  show(){
   const pop=this.$refs.pop
   if(pop.matches(':popover-open'))return pop.hidePopover()
   this.today=calendarDay()
   this.month=(this.modelValue||this.today).slice(0,7)
   this.$nextTick(()=>{
    const rect=this.$refs.field.getBoundingClientRect()
    pop.showPopover()
    pop.style.left=Math.max(8,Math.min(innerWidth-pop.offsetWidth-8,rect.left))+'px'
    pop.style.top=Math.max(6,rect.bottom+pop.offsetHeight+8>innerHeight?rect.top-pop.offsetHeight-6:rect.bottom+6)+'px'
    ;(pop.querySelector('[aria-pressed=true]')||pop.querySelector('.days button'))?.focus({preventScroll:true})
   })
  },
  step(by){
   const d=new Date(this.month+'-01T00:00:00Z')
   d.setUTCMonth(d.getUTCMonth()+by)
   this.month=d.toISOString().slice(0,7)
  },
  choose(d){
   this.$emit('update:modelValue',d&&this.time?d+'T'+(this.modelValue||calendarNow()).slice(11,16):d)
   this.$emit('change')
   this.$refs.pop.hidePopover()
   this.$refs.field.focus()
  }
 },
 template:`<span class="dateField">
 <input ref="field" v-bind="$attrs" :type="time?'datetime-local':'date'" :value="modelValue" @input="$emit('update:modelValue',$event.target.value)" @change="$emit('change',$event)">
 <button type="button" class="calendarKey" @mousedown.prevent aria-label="打开日历" @click.prevent="show"><svg width="18" height="18" viewBox="0 0 24 24" stroke="currentColor" fill="none" stroke-width="1.7"><rect x="3" y="5" width="18" height="16" rx="3"/><path d="M3 10H21M8 2V8M16 2V8M7 14H10M13 14H16"/></svg></button>
 <span ref="pop" popover="auto" role="dialog" aria-label="选择日期" class="calendar" @click.stop.prevent @keydown.esc.stop>
 <span class="between"><button type="button" aria-label="上一月" @click="step(-1)">‹</button><b>{{month.replace('-',' 年 ')}} 月</b><button type="button" aria-label="下一月" @click="step(1)">›</button></span>
 <span class="days"><small v-for="w in '一二三四五六日'">{{w}}</small><template v-for="d in days"><button type="button" v-if="d" :aria-label="d" :aria-pressed="modelValue?.slice(0,10)===d" :class="{today:d===today}" @click="choose(d)">{{+d.slice(-2)}}</button><span v-else></span></template></span>
 <span class="between"><button type="button" @click="choose(today)">今天</button><button type="button" v-if="!time" @click="choose('')">清空</button></span>
 </span></span>`
}
export function installSurface(app){
 document.documentElement.style.setProperty('--relief',glassTile())
 app.config.globalProperties.haloStyle=n=>({
  left:n*37%101+'%',top:n*71%103+'%',width:(n%4===0?96+n*7%160:4+n*11%24)+'px',
  animationDuration:26+n%17+'s',animationDelay:-n*2+'s'
 })
 app.component('date-field',dateField)
}
