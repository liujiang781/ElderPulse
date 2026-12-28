import {createApp} from 'vue'
import {client} from './api.js'
import {people,sample,records} from './mock.js'
import {roles,menu,resolve,routes} from './routes.js'

const api=client()
const path=()=>location.hash.slice(1)||'home'
const metrics={SYS_BP:['收缩压','mmHg',50,260],DIA_BP:['舒张压','mmHg',30,160],GLU:['空腹血糖','mmol/L',1,33],HR:['心率','bpm',30,220],WEIGHT:['体重','kg',20,250]}
createApp({
 data:()=>({people,roles,metrics,uid:'1',path:path(),sample,status:'离线样例',pending:false,
  metric:'SYS_BP',value:'',time:'',extra:[],notice:'',advice:'',recipient:'',reports:[],
  sources:{ELDER:'老人自测',FAMILY:'家属代录',DOCTOR:'医生补录',DEVICE:'设备'}}),
 computed:{
  user(){return people.find(p=>p.userId===this.uid)},
  links(){return menu(this.user)},
  page(){return resolve(this.user,this.path)},
  current(){return routes.find(r=>r.path===this.page)},
  elder(){return people.find(p=>p.userId===this.user?.elderId)},
  doctor(){return this.user?.role==='DOCTOR'},
  rows(){
    if(!this.elder)return []
    return [...records(this.user,this.elder.userId),...this.extra.filter(r=>r.elderId===this.elder.userId)]
      .filter(r=>r.metric===this.metric).sort((a,b)=>Date.parse(a.measuredAt)-Date.parse(b.measuredAt))
  },
  summary(){
    if(!this.rows.length)return '暂无记录'
    const avg=this.rows.reduce((sum,r)=>sum+r.value,0)/this.rows.length
    return this.rows.length+' 条 · 均值 '+avg.toFixed(2)+' '+metrics[this.metric][1]+' · 异常 '+this.rows.filter(r=>r.abnormal).length+' 次'
  },
  recipients(){return this.doctor?people.filter(p=>['FAMILY','ELDER'].includes(p.role)&&!p.disabled&&p.elderId===this.user.elderId):[]},
  inbox(){return this.reports.filter(r=>r.to===this.uid)}
 },
 mounted(){window.addEventListener('hashchange',()=>{this.path=path();this.notice=''})},
 methods:{
  reset(){this.notice='';this.metric='SYS_BP';this.value=this.time=this.advice=this.recipient='';this.path='home';location.hash='home'},
  async connect(){
   this.pending=true;this.sample=[];this.status='连接中'
   try{
    const items=await api.demo()
    if(!Array.isArray(items)||items.length!==3||items.some((r,i)=>['source','heartRate','measuredAt'].some(k=>k==='measuredAt'?Date.parse(r[k])!==Date.parse(sample[i][k]):r[k]!==sample[i][k])))throw Error()
    this.sample=items;this.status='后端样例已核对'
   }catch{this.status='未连接或数据不符，请检查 8080 端口及 demo 配置'}
   finally{this.pending=false}
  },
  offline(){this.sample=sample;this.status='离线样例'},
  save(){
    if(!this.elder||this.page!=='records')return
    const [,,min,max]=metrics[this.metric]
    if(!Number.isFinite(this.value)||this.value<min||this.value>max||!this.time)return
    const measuredAt=this.time+':00+08:00'
    if(this.rows.some(r=>Date.parse(r.measuredAt)===Date.parse(measuredAt))&&!confirm('同一时间已有该指标，仍要录入吗？'))return
    const bounds=({'3SYS_BP':[90,140],'4SYS_BP':[95,145],'3GLU':[3.9,7]})[this.user.elderId+this.metric]
    this.extra.push({elderId:this.user.elderId,metric:this.metric,value:this.value,measuredAt,source:this.user.role,abnormal:bounds?(this.value<bounds[0]||this.value>bounds[1]):null})
    this.notice='已在本页模拟保存';this.value=''
  },
  send(){
    const target=this.recipients.find(p=>p.userId===this.recipient)
    if(!target||!this.rows.length||!this.advice.trim()||!confirm('模拟发送给'+target.displayName+'？'))return
    this.reports.push({to:this.recipient,text:this.elder.displayName+' · '+metrics[this.metric][0]+' · '+this.summary+' · '+this.advice})
    this.notice='已模拟发送，可切换收件人查看';this.advice=''
  }
 },
 template:`
 <header><b>颐脉 / 前端联调</b><label>模拟身份 <select v-model="uid" @change="reset"><option value="">退出</option><option v-for="p in people" :value="p.userId" :disabled="p.disabled">{{p.displayName}} · {{roles[p.role]}}</option></select></label></header>
 <p>仅供开发测试。身份和业务数据均为虚构，刷新后重置。请勿输入真实个人信息。</p>
 <nav><a v-for="r in links" :href="'#'+r.path" :aria-current="page===r.path?'page':null">{{r.title}}</a></nav>
 <h1 v-if="page==='login'">请选择模拟身份</h1>
 <h1 v-else-if="page==='forbidden'">无权访问或页面不存在</h1>
 <template v-else>
 <h1>{{page==='home'&&doctor?'医生工作台':current.title}}</h1>
 <template v-if="page==='home'">
 <p v-if="elder">{{doctor?'负责老人':'当前老人'}} · {{elder.displayName}}　{{metrics[metric][0]}}概览</p>
 <p v-if="elder">{{summary}}　<a href="#records">录入测量</a>　<a href="#reports">建议报告</a></p>
 <p v-if="!elder">请通过菜单管理账号、人员关系和社区公告。</p>
 <section v-if="elder"><h2>三来源心率 · {{status}}</h2>
 <button @click="connect" :disabled="pending">连接后端样例</button> <button @click="offline" :disabled="pending">恢复离线样例</button>
 <p v-for="r in sample">{{r.measuredAt.slice(0,10)}}　{{sources[r.source]}}　{{r.heartRate}} 次/分</p></section>
 </template>
 <template v-else-if="elder && (['records','stats'].includes(page)||(page==='reports'&&doctor))">
 <label>{{elder.displayName}}　指标 <select v-model="metric" @change="value=notice=''"><option v-for="(m,k) in metrics" :value="k">{{m[0]}}</option></select></label>
 <p>{{summary}}</p>
 <form v-if="page==='records'" @submit.prevent="save">
 <label>测量时间（北京时间）<input type="datetime-local" required v-model="time"></label>
 <label>{{metrics[metric][1]}} <input type="number" required step="0.01" :min="metrics[metric][2]" :max="metrics[metric][3]" v-model.number="value"></label><button>模拟保存</button></form>
 <table v-if="rows.length"><thead><tr><th>北京时间</th><th>来源</th><th>数值</th><th>状态</th></tr></thead>
 <tbody><tr v-for="r in rows"><td>{{r.measuredAt.slice(0,16).replace('T',' ')}}</td><td>{{sources[r.source]}}</td><td>{{r.value}}</td><td>{{r.abnormal?'异常':(['HR','DIA_BP','WEIGHT'].includes(metric)||r.abnormal===null||user.elderId==='4'&&metric==='GLU'?'未设阈值':'范围内')}}</td></tr></tbody></table>
 <form v-if="page==='reports'" @submit.prevent="send"><label>建议 <textarea required v-model="advice"></textarea></label>
 <select aria-label="收件人" v-model="recipient" required><option value="">选择收件人</option><option v-for="p in recipients" :value="p.userId">{{p.displayName}}</option></select><button :disabled="!rows.length||!advice.trim()">模拟发送</button></form>
 </template>
 <template v-else-if="page==='reports'"><p v-if="!inbox.length">暂无本次演示报告</p><p v-for="r in inbox">{{r.text}}</p></template>
 <p v-else>{{current.id}} · 已配置菜单与路由，业务页待接入。</p>
 <p role="status">{{notice}}</p></template>`
}).mount('#app')
