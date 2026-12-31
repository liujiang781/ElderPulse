import test from 'node:test'
import assert from 'node:assert/strict'
import {records,people,sample} from '../src/mock.js'
import {client} from '../src/api.js'
import {resolve} from '../src/routes.js'
const [doc,other,w,z,f,a,disabled]=people
test('四角色、未登录、停用及直接访问',()=>{
 for(const user of [doc,w,f])assert.equal(resolve(user,'users'),'forbidden')
 assert.equal(resolve(a,'users'),'users')
 assert.equal(resolve(a,'records'),'forbidden')
 assert.equal(resolve(f,'archive'),'forbidden')
 assert.equal(resolve(doc,'archive'),'archive')
 for(const u of [disabled,null])assert.equal(resolve(u,'home'),'login')
})
test('解除关系、改派、统计',()=>{
 for(const user of [other,z,a,disabled])assert.deepEqual(records(user,'3'),[])
 for(const user of [w,f,doc])assert.deepEqual(records(user,'4'),[])
 const r=records(f,'3').filter(x=>x.metric==='SYS_BP')
 assert.equal(r.length,6)
 assert.equal(r.filter(x=>x.abnormal).length,2)
 assert.equal((r.reduce((s,x)=>s+x.value,0)/r.length).toFixed(2),'126.83')
})
const reply=(data,code=0)=>Response.json({data,code},{status:code||200})
test('样例无需令牌，403 保留登录，401 清理，拒绝伪造来源',async()=>{
 let status=0,expired=0
 const api=client(()=>expired++,async(url,opt)=>{
  if(url==='/api/demo/records'){assert.equal(opt.headers.Authorization,undefined);return reply(sample)}
  if(url==='/api/auth/login')return reply({accessToken:'fake',expiresIn:60})
  assert.equal(opt.headers.Authorization,'Bearer fake')
  if(url.endsWith('/records'))assert.deepEqual(JSON.parse(opt.body),{metric:'HR',value:71})
  return reply({},status)
 })
 assert.deepEqual((await api.demo()).map(x=>x.heartRate),[72,81,75])
 await api.login('dev','mock')
 status=403;await assert.rejects(api.me(),{code:403});assert.equal(expired,0)
 status=0;await api.record('3',{metric:'HR',value:71,source:'DOCTOR'})
 status=401;await assert.rejects(api.me(),{code:401});assert.equal(expired,1)
 await assert.rejects(api.me(),/重新登录/)
})
test('退出后舍弃延迟响应',async()=>{
 const api=client(()=>{},async()=>reply({accessToken:'fake',expiresIn:60}))
 const p=api.login('abc','mock');api.clear();await assert.rejects(p,/会话已变更/)
})

test('会话历史、发信、上传及下载均指定当前老人',async()=>{
 const calls=[]
 const api=client(()=>{},async(url,opt)=>{
  calls.push([url,opt.body])
  return reply({accessToken:'fake',expiresIn:60})
 })
 await api.login('demo','test')
 assert.equal(api.historyPath('5','3'),'/conversations/5/messages?elderId=3')
 await api.message('5','TEXT','收到','3')
 await api.upload('5',new Blob(['test']),'3')
 await api.attachment('9','5','3')
 assert.equal(calls[1][0],'/api/conversations/5/messages?elderId=3')
 assert.equal(calls[2][1].get('elderId'),'3')
 assert.equal(calls[2][1].get('conversationId'),'5')
 assert.equal(calls[3][0],'/api/attachments/9?conversationId=5&elderId=3')
 assert.throws(()=>api.historyPath('5',''),/编号/)
})

test('实时通知使用首帧认证，退出后忽略旧连接',async t=>{
 const original=globalThis.WebSocket
 const sockets=[]
 globalThis.location=new URL('https://example.test/')
 globalThis.WebSocket=class{
   constructor(url){this.url=url.href;sockets.push(this)}
   send(value){this.sent=value}
   close(){this.closed=true;this.onclose()}
 }
 const api=client(undefined,async()=>Response.json({code:0,data:{accessToken:'test-token',expiresIn:600}}))
 t.after(()=>{api.clear();globalThis.WebSocket=original;delete globalThis.location})
 await api.login('demo','demo')
 const events=[],status=[]
 api.listen(x=>events.push(x),x=>status.push(x))
 const [ws]=sockets
 assert.equal(ws.url,'wss://example.test/ws/notifications')
 ws.onopen()
 assert.equal(ws.sent,'test-token')
 for(const data of ['READY','MESSAGE','ALERT','REPORT','other'])ws.onmessage({data})
 api.clear()
 ws.onmessage({data:'MESSAGE'})
 assert.equal(ws.closed,true)
 assert.deepEqual(events,['READY','MESSAGE','ALERT','REPORT'])
 assert.deepEqual(status,[true])
})
test('密码错误与已登录会话过期使用不同提示',async()=>{
 let expired=0
 const api=client(()=>expired++,async()=>Response.json({code:401},{status:401}))
 await assert.rejects(api.login('admin','wrong'),/账号或密码错误/)
 assert.equal(expired,0)
})
test('同一标签页刷新后恢复令牌，退出和过期后不恢复',async t=>{
 const saved=new Map()
 const storage={getItem:k=>saved.get(k),setItem:(k,v)=>saved.set(k,v),removeItem:k=>saved.delete(k)}
 Object.defineProperty(globalThis,'sessionStorage',{value:storage,configurable:true})
 t.after(()=>delete globalThis.sessionStorage)
 const send=async(path,opts)=>{
  if(path==='/api/auth/login')return Response.json({code:0,data:{accessToken:'demo-token',expiresIn:7200}})
  assert.equal(opts.headers.Authorization,'Bearer demo-token')
  return Response.json({code:0,data:{role:'ADMIN'}})
 }
 const first=client(undefined,send)
 await first.login('admin','test')
 const refreshed=client(undefined,send)
 assert.equal(refreshed.restore(),true)
 assert.equal((await refreshed.me()).role,'ADMIN')
 refreshed.clear()
 assert.equal(client().restore(),false)
 await first.login('admin','test')
 const [key]=saved.keys()
 saved.set(key,JSON.stringify({token:'stale',until:Date.now()-1}))
 assert.equal(client().restore(),false)
 assert.equal(saved.size,0)
})
