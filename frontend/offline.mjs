import {createServer} from 'node:http'
import {readFile} from 'node:fs/promises'
const types={js:'text/javascript',html:'text/html',css:'text/css'}
export function server(target='http://127.0.0.1:8080'){
 return createServer(async(req,res)=>{
  res.setHeader('Cache-Control','no-store')
  if(req.method!=='GET')return res.writeHead(405).end()
  if(req.url==='/api/demo/records'){
    try{
      const r=await fetch(target+req.url,{redirect:'error',signal:AbortSignal.timeout(5000)})
      const body=await r.json()
      return res.writeHead(r.status,{'Content-Type':'application/json'}).end(JSON.stringify(body))
    }catch{return res.writeHead(502).end()}
  }
  const path=req.url==='/'?'/index.html':req.url
  if(!/^\/(index\.html|public\/vendor\/vue\.js|src\/[a-z]+\.(js|css))$/.test(path))return res.writeHead(404).end()
  try{
   let data=await readFile(new URL('.'+path,import.meta.url))
   if(path==='/index.html')data=data.toString().replace('<script type=', '<script src="/public/vendor/vue.js"></script><script type=')
   if(path==='/src/main.js')data=data.toString().replace("import {createApp} from 'vue'", "const {createApp}=globalThis.Vue")
   res.writeHead(200,{'Content-Type':types[path.split('.').pop()]+'; charset=utf-8'}).end(data)
  }catch{res.writeHead(404).end()}
 })
}
if(import.meta.main)server().listen(5173,'127.0.0.1',()=>console.log('http://127.0.0.1:5173'))
