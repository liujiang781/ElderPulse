const calendarDay=()=>calendarNow().slice(0,10)
const calendarNow=()=>new Date(Date.now()+28800000).toISOString().slice(0,16)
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
// Adapted from DavidHDev/vue-bits AnimatedList: staggered entrance, spring and arrow navigation.
// Native radios provide form validation and keyboard selection without external icon dependencies.
/*
MIT + Commons Clause License Condition v1.0

Copyright (c) 2025 David Haz

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, and distribute the Software **as part of an application, website, or product**, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

## Commons Clause Restriction

You may use this Software, including for any commercial purpose, **so long as you do not sell, sublicense, or redistribute the components themselves-whether alone, in a bundle, template, or as a ported version.**

## No Warranty

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.

*/
const contactList={
 props:['modelValue','people','roles','label','disabled','required','status'],
 emits:['update:modelValue'],
 template:`<fieldset class="contactList" :disabled="disabled">
 <legend>{{label}}</legend>
 <div v-if="people.length" class="contactChoices">
 <label v-for="(person,i) in people" :key="person.userId" :style="{animationDelay:Math.min(i,5)*50+'ms'}">
 <input type="radio" :name="label" :value="person.userId" :checked="modelValue===person.userId" :required="required" @change="$emit('update:modelValue',person.userId)">
 <span>{{person.displayName}}</span><small>{{roles[person.role]}}</small>
 </label>
 </div>
 <small v-else role="status">{{status}}</small>
 </fieldset>`
}
export function installSurface(app){
 app.component('contact-list',contactList)
 app.component('date-field',dateField)
}
