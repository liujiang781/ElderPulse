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
