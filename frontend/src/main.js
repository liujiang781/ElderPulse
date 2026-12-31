import {installSurface} from './surface.js'
import {bitsLayer} from './bits.js'
import {createApp} from 'vue'
import {client} from './api.js'
import {people,records} from './mock.js'
import {menu,roles} from './routes.js'
import {paths,palettes,landscape} from './scene.js'
import {layout} from './view.js'

const api=client(()=>vm.exit(false))
const metrics={SYS_BP:['收缩压','mmHg',50,260],DIA_BP:['舒张压','mmHg',30,160],GLU:['空腹血糖','mmol/L',1,33],HR:['心率','次/分',30,220],WEIGHT:['体重','kg',20,250]}
const ids=()=>Date.now()+'-'+Math.random().toString(36).slice(2)
const day=(d=new Date(),n=0)=>new Date(+new Date(d)+28800000+n*86400000).toISOString().slice(0,10)
const now=()=>new Date(Date.now()+28800000).toISOString().slice(0,16)
const dateText=x=>String(x||'').replace('T',' ').slice(0,16)
const dataKey='ep-local-2',themeKey='ep-role-colors-6'
const defaults={ELDER:0,FAMILY:1,DOCTOR:2,ADMIN:3,LOGIN:2}
const workColors={
ADMIN:['脉冲','#1376ff','#65dcff','#050912','#438fff','#ecf4ff',56,4,34],
DOCTOR:['薄荷蔷薇','#60b9ab','#a8edea','#fed6e3','#186658','#203c35',41,5,46,true,'#c8b6ed'],
FAMILY:['柑橘','#fffdf7','#fff0bb','#764110','#f9d423','#382d1e',46,6,40,true,'#a1cedf','#f83600']}
function savedThemes(){
 const saved=cached(themeKey,()=>null)
 if(saved)return saved
 const last=cached('ep-role-colors-5',()=>null)
 if(last){
  for(const role of ['DOCTOR','FAMILY'])if(last[role])last[role][9]=true
  return last
 }
 const previous=cached('ep-role-colors-4',()=>({}))
 for(const role of ['DOCTOR','FAMILY']){
  const next=[...workColors[role]]
  if(previous[role])next.splice(6,3,...previous[role].slice(6,9))
  previous[role]=next
 }
 return previous
}
function themeFor(role){if(workColors[role])return [...workColors[role]];return [...palettes[defaults[role]],role==='ELDER'?50:46,18]}
function cached(k,f){try{return JSON.parse(localStorage.getItem(k))||f()}catch{return f()}}
function fresh(){
 const items=people.flatMap(p=>p.role==='ELDER'?records(p,p.userId):[])
 return {users:people.map((p,i)=>({...p,enabled:!p.disabled,username:['doc_zhang','doc_li','elder_wang','elder_zhao','family_chen','admin','disabled_demo'][i]})),
 items,profiles:{3:{heightCm:172,bloodType:'A',medicalHistory:'高血压史',allergyHistory:'未记录'},4:{heightCm:162,bloodType:'O',medicalHistory:'未记录',allergyHistory:'未记录'}},
 limits:{'3SYS_BP':[90,140],'3GLU':[3.9,7],'4SYS_BP':[95,145]},
 alerts:items.filter(x=>x.abnormal).map(x=>({...x,alertId:x.id,status:'PENDING',createdAt:x.measuredAt,metricValue:x.value})),
 reports:[{elderId:'3',author:'1',recipientId:'3',startDate:'2026-12-20',endDate:'2026-12-25',summary:'收缩压 · 6 次测量，平均 126.83 mmHg',advice:'请核对本周两次偏离设定范围的记录，复诊时带上测量记录。',sentAt:'2026-12-26T09:30'}],
 notes:[],msgs:[{senderId:'1',receiverId:'3',text:'王叔叔，本周的报告已经发给您了，有问题可以在这里留言。',type:'TEXT',createdAt:'2026-12-26T09:32'}],
 notices:[{noticeId:'1',title:'元旦社区健康服务时间调整',createdAt:'2026-12-28',content:'1 月 1 日上午 9:00 至 11:00，社区服务中心一楼开放自助测量区。'},{noticeId:'2',title:'家庭测量记录交流会',createdAt:'2026-12-25',content:'周五下午两点在社区活动室见。欢迎带上自己的测量记录，一起交流使用心得。'}]}
}
let seq=0,timer,rec,limitTimer,poll,revision=0,loading=0
const empty=()=>({items:[],users:[],profiles:{},alerts:[],reports:[],notices:[],msgs:[],notes:[],limits:{}})
const app=createApp({
 data:()=>({roles,metrics,paths,scene:landscape(),themes:{...Object.fromEntries(Object.keys(defaults).map(r=>[r,themeFor(r)])),ELDER:cached("ep-role-colors-3",()=>({})).ELDER||themeFor("ELDER"),...savedThemes(),LOGIN:themeFor("LOGIN")},page:'home',panel:'',live:false,busy:false,uid:location.protocol==='file:'?'5':'',account:null,db:location.protocol==='file:'?cached(dataKey,fresh):empty(),eid:'',directory:[],relations:[],book:[],bookStatus:'',metric:'SYS_BP',start:'',end:'',peer:'',draft:'',toast:'',error:'',search:'',roleFilter:'',form:{},auth:{},recording:false,online:false,showPassword:false,liveStats:null,files:{},source:{ELDER:'本人自测',FAMILY:'家属代录',DOCTOR:'医生补录',DEVICE:'设备导入'},hover:-1}),
 computed:{
 finish(){return ({ELDER:'classic',DOCTOR:'mint',ADMIN:'midnight',FAMILY:'butter'})[this.appearance]||'frost'},
 grit(){return this.theme[8]??(this.finish==='classic'?29:38)},
 appearance(){return this.user?.role||'LOGIN'},
 theme(){return this.themes[this.appearance]},
 user(){return this.live?this.account:this.db.users.find(p=>p.userId===this.uid&&p.enabled)},
 doctor(){return this.user?.role==='DOCTOR'},admin(){return this.user?.role==='ADMIN'},
 links(){return menu(this.user).map(r=>({...r,title:({home:this.doctor?'医生工作台':this.admin?'管理概览':'我的首页',alerts:'异常预警',records:'测量记录',chat:'医患沟通',notices:'社区资讯'})[r.path]||r.title}))},
 title(){return this.links.find(r=>r.path===this.page)?.title},
 elders(){return this.live?this.directory:this.db.users.filter(p=>p.enabled&&p.role==='ELDER'&&(this.admin||p.userId===this.user?.elderId)).map(p=>({...p,elderId:p.userId}))},
 elder(){return this.elders.find(e=>e.elderId===this.eid)},
 contacts(){if(this.live)return this.book;return this.db.users.filter(p=>p.enabled&&this.eid&&p.elderId===this.eid&&p.userId!==this.uid&&(this.doctor?['ELDER','FAMILY'].includes(p.role):p.role==='DOCTOR'))},
 contactStatus(){return this.bookStatus||(this.doctor?'暂无可联系的老人或家属':'暂未分配负责医生，请联系管理员')},
 list(){return !this.elder||this.admin?[]:this.db.items.filter(r=>r.elderId===this.eid).sort((a,b)=>b.measuredAt.localeCompare(a.measuredAt))},
 filtered(){return this.list.filter(r=>r.metric===this.metric&&(!this.start||r.measuredAt.slice(0,10)>=this.start)&&(!this.end||r.measuredAt.slice(0,10)<=this.end))},
 points(){return this.liveStats?.points||[...this.filtered].reverse()},
 avg(){return this.points.length?(this.points.reduce((s,r)=>s+Number(r.value),0)/this.points.length).toFixed(2):'—'},
 unassessed(){return this.points.filter(r=>r.abnormal==null).length},
 abnormal(){return this.points.filter(r=>r.abnormal).length},
 chart(){const p=this.points.map(x=>Number(x.value)),min=Math.min(...p),span=Math.max(...p)-min
 return this.points.map((r,i)=>({...r,x:p.length===1?330:34+i*592/(p.length-1),y:span?152-116*(p[i]-min)/span:92}))},
 line(){return this.chart.map(p=>p.x+','+p.y).join(' ')},
 alerts(){return this.db.alerts.filter(a=>a.elderId===this.eid)},
 drafts(){return (this.db.drafts||[]).filter(r=>this.doctor&&r.elderId===this.eid&&r.author===this.uid)},
 inbox(){return this.db.reports.filter(r=>r.elderId===this.eid&&(this.doctor?r.author===this.uid:r.recipientId===this.uid))},
 messages(){return this.db.msgs.filter(m=>!m.elderId||m.elderId===this.eid).filter(m=>m.senderId===this.uid&&m.receiverId===this.peer||m.receiverId===this.uid&&m.senderId===this.peer).sort((a,b)=>a.createdAt.localeCompare(b.createdAt)||String(a.messageId||'').localeCompare(String(b.messageId||''),'en',{numeric:true}))},
 notices(){return this.db.notes.filter(n=>n.to===this.uid)},
 profile(){return this.db.profiles[this.eid]||{}},
 activeUsers(){return this.db.users.filter(p=>(!this.roleFilter||p.role===this.roleFilter)&&(p.displayName+p.username).includes(this.search))},
 bindings(){return this.live?this.relations:this.db.users.filter(p=>p.elderId===this.eid&&['DOCTOR','FAMILY'].includes(p.role)&&this.eid).map(p=>({...p,type:p.role}))},
 css(){let [,sky,light,hill,accent,ink,glass,blur]=this.theme;const C=accent.match(/[0-9a-f]{2}/gi).map(x=>parseInt(x,16));return {'--third':this.theme[9]?this.theme[10]:(this.doctor?"transparent":accent),'--orange':this.theme[11]||accent,'--fg':C[0]*.299+C[1]*.587+C[2]*.114>152?'#17261e':'white','--sky':sky,'--light':light,'--hill':hill,'--accent':accent,'--ink':ink,'--glass':glass+'%','--blur':blur+'px'}},
 },
 mounted(){
 if(location.protocol!=='file:'&&api.restore())this.run(()=>this.enter(location.hash.slice(1)))
 if(location.protocol==='file:'){if(!this.user)this.uid='3';this.select()}document.addEventListener('pointermove',e=>{if(this.admin)return;const g=e.target.closest('.glass');if(!g)return;const r=g.getBoundingClientRect();g.style.setProperty('--mx',e.clientX-r.left+'px');g.style.setProperty('--my',e.clientY-r.top+'px')});window.onhashchange=()=>{let n=location.hash.slice(1)||'home';if(this.user&&n!==this.page)this.go(n)}},
 methods:{
 dateText,day,now,
 say(s){this.toast=s;clearTimeout(timer);timer=setTimeout(()=>this.toast='',3600)},
 name(id){if(id===this.uid)return this.user.displayName;return this.contacts.find(p=>p.userId===id)?.displayName||this.db.users.find(p=>p.userId===id)?.displayName||this.elders.find(p=>p.elderId===id)?.displayName||'联系人暂不可用'},
 notify(to,title){this.db.notes.unshift({to,title,createdAt:now()})},
 persist(){if(!this.live)try{localStorage.setItem(dataKey,JSON.stringify(this.db))}catch{this.say('本机空间不足，新增数据仅在本页有效')}},
 async run(fn){if(this.busy)return;this.busy=true;this.error=''
 try{await fn()}catch(e){this.error=e.message==='Failed to fetch'?'无法连接后端，请检查服务':e.message;this.say(this.error)}finally{this.busy=false}},
 close(){if(this.form.previewFile)URL.revokeObjectURL(this.form.src);this.panel='';this.form={};this.error=''},
 open(panel,form={}){this.form={...form};this.error='';this.panel=panel},
 stop(){if(rec?.state==='recording'){rec.onstop=null;rec.stop();rec.stream.getTracks().forEach(t=>t.stop())}clearTimeout(limitTimer);this.recording=false},
 clean(){seq++;this.book=[];this.bookStatus='';this.stop();this.close();this.roleFilter=this.draft=this.search=this.start=this.end='';this.metric='SYS_BP';this.hover=-1;this.liveStats=null;this.peer='';this.clearFiles()},
 exit(remote=true){clearInterval(poll);this.online=false;this.showPassword=false;this.toast='';if(remote&&this.live)api.request('/auth/logout','POST').catch(()=>{});api.clear();this.clean();this.account=null;this.uid='';this.eid='';this.db=empty();this.directory=[];this.relations=[];this.live=false;this.auth={}},
 demo(id){this.exit();this.db=cached(dataKey,fresh);this.uid=id;this.select()},
 select(){this.clean();this.eid=this.elders[0]?.elderId||'';this.go('home')},
 async login(){await this.run(async()=>{await api.login(this.auth.username,this.auth.password)
 await this.enter('home')})},
 async enter(page){
 const me=await api.me()
 const directory=await api.request('/elders')
 this.live=true;this.showPassword=false;this.account=me;this.uid=me.userId;this.db=empty();this.auth={}
 this.directory=directory;this.eid=this.elders[0]?.elderId||''
 this.go(page);this.listen()
 },
 listen(){
 clearInterval(poll)
 const fallback=()=>{if(this.live&&!this.online&&!document.hidden)this.refreshInbox('READY')}
 poll=setInterval(fallback,15000)
 if(typeof WebSocket!=='undefined')api.listen(event=>this.refreshInbox(event),ready=>{this.online=ready})
 },
 async refreshInbox(event){
 if(!this.live)return
 const epoch=seq,version=++revision,peer=this.peer,e=this.eid,p='/elders/'+e
 const valid=()=>this.live&&epoch===seq&&version===revision
 if(loading===epoch){setTimeout(()=>{if(valid())this.refreshInbox(event)},250);return}
 try{
 const updates={}
 const read=async(key,path,extra={})=>{
 const rows=await this.pages(path)
 updates[key]=rows.map(row=>({...row,...extra}))
 }
 const jobs=[read('notes','/notifications',{to:this.uid})]
 if(this.page==='chat'&&peer)jobs.push(read('msgs',api.historyPath(peer,e)))
 if(this.page==='reports'&&e)jobs.push(read('reports',p+'/reports',{elderId:e,author:this.uid}))
 if(this.doctor&&e&&['home','alerts'].includes(this.page))jobs.push(read('alerts',p+'/alerts',{elderId:e}))
 await Promise.all(jobs)
 if(!valid())return

 const log=this.$refs.log,follow=log&&log.scrollHeight-log.clientHeight-log.scrollTop<70
 const changed=updates.msgs&&updates.msgs.length!==this.db.msgs.length
 Object.assign(this.db,updates)
 if(changed&&follow)this.scroll()
 if(event!=='READY')this.say(({MESSAGE:'收到新消息',REPORT:'收到新的健康建议报告',ALERT:'有新的异常预警'})[event])
 }catch(err){
 if(!valid())return
 if(err.code===403&&this.page==='chat'){this.draft='';this.book=[];this.bookStatus='联系权限已变化，请刷新联系人';this.stop();this.clearFiles();this.db.msgs=[];this.peer=''}
 this.say(err.message)
 }
 },
 clearFiles(){if(this.panel==='picture')this.close();Object.values(this.files).forEach(u=>URL.revokeObjectURL(u));this.files={}},
 go(n){this.clean();this.page=this.links.some(r=>r.path===n)?n:'home'
 if(location.hash!=='#'+this.page)location.hash=this.page
 if(this.page==='chat'&&!this.live&&this.contacts.length===1)this.peer=this.contacts[0].userId
 this.range();this.load().then(()=>this.scroll());window.scrollTo(0,0)},
 range(){this.end=this.live?day():this.list[0]?.measuredAt.slice(0,10)||day();this.start=day(this.end,-29)},
 async pages(url){let out=[],page=1
 while(true){const a=await api.request(url+(url.includes('?')?'&':'?')+'page='+page+'&size=20');out.push(...a.items);if(!a.items.length||out.length>=a.total||a.items.length<20)return out;page++}},
 async load(){
 if(!this.live)return
 const epoch=++seq,e=this.eid,p='/elders/'+e,n=this.page
 loading=epoch;this.liveStats=null;this.db=empty();this.relations=[]
 try{
 const next=empty()
 const tasks=[]
 const read=(k,url,add={})=>tasks.push(this.pages(url).then(rows=>next[k]=rows.map(r=>({...r,...add}))))
 if(this.admin&&['home','users','relations'].includes(n))read('users','/users')
 if(this.admin&&e&&n==='relations')tasks.push(api.request(p+'/relations').then(r=>{if(epoch===seq)this.relations=r}))
 if(['home','notices'].includes(n))read('notices','/notices')
 read('notes','/notifications',{to:this.uid})
 if(e&&!this.admin){
 if(['home','records','stats','reports'].includes(n))read('items',p+'/records',{elderId:e})
 if(this.doctor&&['home','alerts'].includes(n))read('alerts',p+'/alerts',{elderId:e})
 if(n==='archive')tasks.push(api.archive(e).then(x=>next.profiles[e]=x||{}))
 if(n==='reports'&&this.doctor)read('drafts',p+'/reports/drafts',{elderId:e,author:this.uid})
 if(n==='reports')read('reports',p+'/reports',{elderId:e,author:this.uid})
 if(n==='chat'||(this.doctor&&['reports','stats','records'].includes(n))){
 this.bookStatus='正在加载联系人…'
 tasks.push((async()=>{
 let people
 try{people=await api.request(p+'/contacts')}
 catch{
 if(epoch===seq){
 this.book=[];this.bookStatus='联系人加载失败，请刷新重试。若仍失败，请更新并重启后端。'
 if(n==='chat'){this.peer='';this.draft='';this.clearFiles()}
 }
 return
 }
 if(epoch!==seq)return
 this.book=people
 this.bookStatus=''
 if(n==='chat'){
 if(!people.some(person=>person.userId===this.peer)){
 if(this.peer){this.stop();this.clearFiles();this.draft='';this.peer=''}
 else if(people.length===1)this.peer=people[0].userId
 }
 if(this.peer)next.msgs=await this.pages(api.historyPath(this.peer,e))
 }
 })())
 }
 }
 await Promise.all(tasks);if(epoch===seq){this.db=next;this.error='';if(n==='home'&&this.list.length){this.end=this.list[0].measuredAt.slice(0,10);this.start=day(this.end,-29)}}
 }catch(e){if(epoch===seq){this.error=e.message;if(n==='chat'&&[400,403,404].includes(e.code)){this.peer='';this.draft='';this.book=[];this.bookStatus='请刷新联系人';this.clearFiles()}}}finally{if(loading===epoch)loading=0}
 },
 voidMeasurement(){this.run(async()=>{
 const {recordId,reason}=this.form,epoch=seq
 if(!this.doctor||!this.live||!recordId||!reason?.trim())throw Error('请填写作废原因')
 await api.request('/elders/'+this.eid+'/records/'+recordId+'/void','PATCH',{reason:reason.trim()})
 if(epoch===seq)await this.completeAction('记录已作废，统计已更新，可重新录入正确数值')
 })},
 readNotes(rows){this.run(async()=>{
 const owner=this.uid
 if(this.live){
 const ids=rows.map(n=>n.notificationId)
 for(let i=0;i<ids.length;i+=500){
 if(owner!==this.uid)return
 await api.request('/notifications/read','PATCH',{ids:ids.slice(i,i+500)})
 }
 if(owner!==this.uid)return
 revision++
 const read=new Set(ids)
 this.db.notes=this.db.notes.filter(n=>!read.has(n.notificationId))
 }else{
 this.db.notes=this.db.notes.filter(n=>!rows.includes(n));this.persist()
 }
 })},
 add(){this.open('record',{metric:this.metric,time:now()})},
 async completeAction(s){this.close();this.persist();this.say(s);await this.load()},
 save(){this.run(async()=>{
 const {metric,time,value}=this.form,measuredAt=time+':00+08:00',unit=metric==='HR'?'bpm':metrics[metric][1]
 const payload={metric,unit,value,measuredAt},e=this.eid
 let alert=false
 if(this.live){
 const send=confirmDuplicate=>api.request('/elders/'+e+'/records','POST',{...payload,confirmDuplicate})
 let r
 try{r=await send(false)}catch(err){if(err.code!==409)throw err;if(!confirm('附近有重复或冲突记录，确认保留两次？'))return;r=await send(true)}
 alert=r.abnormal
 }else{
 if(this.list.some(x=>x.metric===metric&&Math.abs(Date.parse(x.measuredAt)-Date.parse(measuredAt))<=60000)&&!confirm('一分钟内已有记录，确认保留两次？'))return
 const b=this.db.limits[e+metric];alert=b&&(value<b[0]||value>b[1])
 const item={...payload,id:ids(),source:this.user.role,elderId:e,enteredBy:this.uid,abnormal:alert??null}
 this.db.items.push(item)
 if(alert){this.db.alerts.unshift({...item,metricValue:value,alertId:item.id,status:'PENDING',createdAt:now()});this.db.users.filter(u=>u.elderId===e&&u.role==='DOCTOR').forEach(u=>this.notify(u.userId,'新增异常测量 · '+metrics[metric][0]))}
 }
 this.metric=metric;this.end=time.slice(0,10);this.start=day(this.end,-29);this.liveStats=null
 await this.completeAction(alert==null?'已保存，尚无阈值，未评估':alert?'已保存，测量值超出设定范围':'测量已保存')
 })},
 editDraft(r){
 this.open('report',{reportId:r.reportId,start:r.start,last:day(r.end,-1),advice:r.advice})
 },
 async writeDraft(send){
 const f=this.form,e=this.eid,db=this.db,author=this.uid
 const start=f.start??this.start,last=f.last??this.end
 if(!start||!last||start>last)throw Error('请核对报告起止日期')
 const body={start,end:day(last,1),advice:f.advice||''}
 if(body.advice.length>2000)throw Error('建议最多 2000 字')
 const rows=this.list.filter(x=>x.measuredAt.slice(0,10)>=start&&x.measuredAt.slice(0,10)<=last)
 if(send){
 if(!rows.length)throw Error('这段时间内没有测量记录，请调整日期')
 if(!body.advice.trim()||!f.recipientId)throw Error('请填写建议并选择收件人')
 if(!confirm('确认将全部指标的报告发送给 '+this.name(f.recipientId)+'？'))return
 }
 if(this.live){
 const url='/elders/'+e+'/reports/drafts'
 const path=f.reportId?url+'/'+encodeURIComponent(f.reportId):url
 await api.request(path,f.reportId?'PUT':'POST',body)
 if(send){
 if(this.form!==f||this.eid!==e)return
 try{await api.request(path+'/send','POST',{recipientId:f.recipientId})}
 catch(err){throw Error('草稿已保存，发送未确认。'+(err.code===403?'请核对收件人和绑定关系':'请先查看已发送列表'))}
 }
 }else{
 db.drafts??=[]
 const reportId=f.reportId||String(Date.now())
 const draft={...body,reportId,author,elderId:e}
 db.drafts=db.drafts.filter(r=>r.reportId!==reportId)
 if(send){
 const summary=Object.entries(metrics).map(([key,[label]])=>{
 const group=rows.filter(x=>x.metric===key)
 return group.length?label+' · '+group.length+' 次，未评估 '+group.filter(x=>x.abnormal==null).length+' 次':''
 }).filter(Boolean).join('；')
 db.reports.unshift({...draft,summary,startDate:start,endDate:last,recipientId:f.recipientId,sentAt:now()})
 this.notify(f.recipientId,'收到新的健康建议报告')
 }else db.drafts.unshift(draft)
 }
 if(this.form===f)await this.completeAction(send?'报告已发送':'已保存到建议报告的草稿箱')
 },
 update(kind,obj={}){this.run(async()=>{
 const f=this.form,e=this.eid,p='/elders/'+e,db=this.db
 const act=async(url,method,body,local)=>{if(this.live)await api.request(url,method,body);else local()}
 if(kind==='archive')await act(p+'/archive','PUT',f,()=>db.profiles[e]={...f})
 if(kind==='limit'){
 if(f.lower>=f.upper)throw Error('上限需要高于下限')
 await act(p+'/thresholds/'+f.metric,'PUT',{lower:f.lower,upper:f.upper},()=>db.limits[e+f.metric]=[f.lower,f.upper])
 }
 if(kind==='handle')await act(p+'/alerts/'+obj.alertId+'/handle','PATCH',null,()=>obj.status='HANDLED')
 if(kind==='notice'){
 const x={title:f.title.trim(),content:f.content.trim()}
 if(!x.title||!x.content)throw Error('请填写标题和正文')
 await act('/notices'+(f.noticeId?'/'+f.noticeId:''),f.noticeId?'PUT':'POST',x,()=>{
 if(f.noticeId)Object.assign(db.notices.find(n=>n.noticeId===f.noticeId),x)
 else db.notices.unshift({...x,noticeId:ids(),createdAt:now()})})
 }
 if(kind==='remove'){if(!confirm('确认撤下这条公告？'))return;await act('/notices/'+obj.noticeId,'DELETE',null,()=>db.notices=db.notices.filter(x=>x!==obj))}
 if(kind==='user'){
 if(db.users.some(u=>u.username===f.username))throw Error('账号名已使用')
 await act('/users','POST',f,()=>{const id=String(Date.now());db.users.push({userId:id,displayName:f.displayName,username:f.username,enabled:true,role:f.role,elderId:f.role==='ELDER'?id:null})})
 }
 if(kind==='toggle'){if(!confirm('确认更改 '+obj.displayName+' 的账号状态？'))return
 await act('/users/'+obj.userId+'/status','PATCH',{enabled:!obj.enabled},()=>obj.enabled=!obj.enabled)}
 if(kind==='bind'){
 const u=db.users.find(x=>x.userId===f.userId)
 if(!u||!e)throw Error('请选择关联对象')
 const question=u.role==='FAMILY'
 ?'确认将 '+u.displayName+' 绑定为 '+this.elder.displayName+' 的家属？绑定后可查看健康数据并代录测量。'
 :'确认将 '+u.displayName+' 分配为 '+this.elder.displayName+' 的负责医生？改派后原医生将失去访问权限。'
 if(!confirm(question))return
 await act(p+'/relations','POST',{type:u.role,userId:u.userId},()=>{
 if(u.role==='DOCTOR')db.users.filter(x=>x.role==='DOCTOR'&&x.elderId===e).forEach(x=>x.elderId=null)
 u.elderId=e})
 }
 if(kind==='unbind'){if(!confirm('解除后该用户将失去关联数据访问权，继续吗？'))return
 await act(p+'/relations/'+obj.relationId,'DELETE',null,()=>db.users.find(x=>x.userId===obj.userId).elderId=null)}
 if(kind==='report'&&!this.contacts.some(c=>c.userId===f.recipientId))throw Error('请选择当前老人的收件人')
 if(kind==='draft'||(kind==='report'&&f.reportId))return this.writeDraft(kind==='report')
 if(kind==='report'){
 if(!this.points.length||!f.advice?.trim()||!f.recipientId)throw Error('请核对数据、建议和收件人')
 if(!confirm('确认发送给 '+this.name(f.recipientId)+'？'))return
 const body={start:this.start,end:day(this.end,1),metric:this.metric,advice:f.advice,recipientId:f.recipientId}
 await act(p+'/reports','POST',body,()=>{
 db.reports.unshift({...body,elderId:e,author:this.uid,startDate:this.start,endDate:this.end,sentAt:now(),summary:metrics[this.metric][0]+' · '+this.points.length+' 次测量，均值 '+this.avg+' '+metrics[this.metric][1]+'，异常 '+this.abnormal+' 次，未评估 '+this.unassessed+' 次'})
 this.notify(f.recipientId,'收到新的健康建议报告')})
 }
 await this.completeAction(kind==='report'?'报告已发送':'操作成功')
 })},
 query(){this.run(async()=>{
 if(!this.start||!this.end||this.start>this.end)throw Error('请检查日期范围')
 if(this.live){const n=seq,signature=[this.eid,this.metric,this.start,this.end].join(),a=await api.stats(this.eid,this.metric,this.start,day(this.end,1));if(seq===n&&signature===[this.eid,this.metric,this.start,this.end].join())this.liveStats=a}
 })},
 previewFile(file){
 if(!file)return
 if(!file.size||file.size>5242880||!['image/png','image/jpeg'].includes(file.type)){
 this.say('请选择 5 MB 以内的 PNG 或 JPEG 图片');return
 }
 this.open('picture',{previewFile:file,src:URL.createObjectURL(file)})
 },
 send(type='TEXT',file){this.run(async()=>{
 const peer=this.peer,body=this.draft.trim(),owner=this.uid
 if(!peer||!this.contacts.some(c=>c.userId===peer))throw Error('请先选择联系人')
 if(type==='TEXT'&&!body)return
 if(file&&(!file.size||!/^(image\/(png|jpeg)|audio\/(webm|ogg))/.test(file.type)||file.size>5242880))throw Error('仅支持 5 MB 以内的 PNG、JPEG、WebM 或 OGG')
 if(this.live){
 const e=this.eid,epoch=seq
 const payload=file?(await api.upload(peer,file,e)).attachmentId:body
 if(this.uid!==owner||this.eid!==e||this.peer!==peer||epoch!==seq)return
 await api.message(peer,type,payload,e)
 if(epoch!==seq||this.peer!==peer||this.uid!==owner)return
 }else{
 const url=file?await new Promise((ok,fail)=>{let r=new FileReader();r.onload=()=>ok(r.result);r.onerror=fail;r.readAsDataURL(file)}):''
 if(this.uid!==owner||this.peer!==peer)return
 this.db.msgs.push({id:String(Date.now()),elderId:this.eid,type,text:body,url,senderId:this.uid,receiverId:peer,createdAt:now()})
 this.notify(peer,'收到来自 '+this.user.displayName+' 的消息');this.persist()
 }
 if(type==='IMAGE'&&this.form.previewFile===file)this.close()
 if(type==='TEXT'&&this.draft.trim()===body)this.draft=''
 if(this.live){await this.refreshInbox('READY');this.scroll();return}
 await this.load();this.scroll()
 })},
 scroll(){this.$nextTick(()=>{let el=this.$refs.log;if(el)el.scrollTop=el.scrollHeight})},
 async voice(){if(this.recording){if(rec?.state==='recording')rec.stop();return}
 const epoch=seq,peer=this.peer
 try{
 let stream=await navigator.mediaDevices.getUserMedia({audio:true})
 if(seq!==epoch||this.peer!==peer){stream.getTracks().forEach(t=>t.stop());return}
 const parts=[]
 try{rec=new MediaRecorder(stream,{mimeType:'audio/webm'})}catch(e){stream.getTracks().forEach(t=>t.stop());throw e}
 rec.ondataavailable=e=>parts.push(e.data)
 rec.onstop=()=>{clearTimeout(limitTimer);stream.getTracks().forEach(t=>t.stop());this.recording=false;if(seq===epoch&&this.peer===peer&&this.page==='chat')this.send('VOICE',new File(parts,'voice.webm',{type:'audio/webm'}))}
 rec.start();this.recording=true;limitTimer=setTimeout(()=>{if(this.recording)rec.stop()},60000)
 }catch{this.say('无法录音，请检查浏览器和麦克风权限')}},
 attachment(m){this.run(async()=>{
 const n=seq,b=await api.attachment(m.attachmentId,this.peer,this.eid)
 if(n!==seq)return
 const src=URL.createObjectURL(b)
 this.files[m.attachmentId]=src
 if(m.type==='IMAGE')this.open('picture',{src})
 })},
 resetDemo(){if(this.live||!confirm('清除本机演示记录和聊天并恢复初始数据？'))return;this.db=fresh();this.persist();this.uid='3';this.select()},
 contact(id){
 if(!this.contacts.some(c=>c.userId===id)||this.peer===id)return
 this.peer=id;this.stop();this.clearFiles();this.draft='';this.db.msgs=this.live?[]:this.db.msgs;this.load().then(()=>this.scroll())},
 },
 template:layout
})
app.component('ico',{props:['n'],data:()=>({paths}),template:'<svg class="ico" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path :d="paths[n]"/></svg>'})
app.directive('bits',bitsLayer)
installSurface(app)
const vm=app.mount('#app')
