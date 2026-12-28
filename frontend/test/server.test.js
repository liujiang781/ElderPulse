import test from 'node:test'
import assert from 'node:assert/strict'
import {createServer} from 'node:http'
import {server} from '../offline.mjs'
const start=svc=>new Promise(ok=>svc.listen(0,'127.0.0.1',()=>ok('http://127.0.0.1:'+svc.address().port)))
test('本地转发登录、静态模块、跨源拦截',async t=>{
 const mock=createServer((req,res)=>{res.setHeader('Content-Type','application/json');res.end(JSON.stringify([req.url,req.method,req.headers.authorization]))})
 const proxy=server(await start(mock)),url=await start(proxy)
 t.after(()=>{mock.close();proxy.close()})
 assert.equal((await fetch(url+'/src/view.js')).status,200)
 const r=await fetch(url+'/api/auth/login',{method:'POST',headers:{authorization:'Bearer fake'},body:'{}'})
 assert.deepEqual(await r.json(),['/api/auth/login','POST','Bearer fake'])
 assert.equal((await fetch(url+'/api/auth/me',{headers:{origin:'https://example.org'}})).status,403)
})
