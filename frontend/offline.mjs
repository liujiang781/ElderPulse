// Node 24 本机启动器。只向固定的本机 Spring Boot 服务转发同源请求。
import {createServer,request} from 'node:http'
import {readFile} from 'node:fs/promises'
const types={js:'text/javascript',html:'text/html',css:'text/css',ttf:'font/ttf',woff2:'font/woff2'}
export function server(target='http://127.0.0.1:8080'){
 const app=createServer(async(req,res)=>{
  res.setHeader('Cache-Control','no-store')
  const host=req.headers.host
  if(!/^(localhost|127\.0\.0\.1):\d+$/.test(host)||req.headers.origin&&req.headers.origin!=='http://'+host)
    return res.writeHead(403).end()
  if(req.url.startsWith('/api/')){
    const url=new URL(req.url,target)
    if(url.origin!==new URL(target).origin||!url.pathname.startsWith('/api/'))return res.writeHead(400).end()
    const headers={}
    for(const k of ['accept','content-type','content-length','authorization'])if(req.headers[k])headers[k]=req.headers[k]
    const fwd=request(url,{method:req.method,headers,timeout:10000},r=>{
      res.writeHead(r.statusCode,{'Content-Type':r.headers['content-type']||'application/octet-stream','X-Content-Type-Options':'nosniff'})
      r.pipe(res)
    })
    fwd.on('timeout',()=>fwd.destroy())
    fwd.on('error',()=>{if(!res.headersSent)res.writeHead(502);res.end()})
    return req.pipe(fwd)
  }
  if(req.method!=='GET')return res.writeHead(405).end()
  const path=req.url==='/'?'/index.html':req.url.startsWith('/fonts/')?'/public'+req.url:req.url
  if(!/^\/(index\.html|public\/fonts\/(?:HarmonyOS_Sans_SC\.ttf|Outfit\.ttf|afacad_flux\.woff2|AlimamaShuHeiTi-Bold\.woff2)|public\/vendor\/vue\.js|src\/[a-z]+\.(js|css))$/.test(path))return res.writeHead(404).end()
  try{
   let data=await readFile(new URL('.'+path,import.meta.url))
   if(path==='/index.html')data=data.toString().replace('<script type=', '<script src="/public/vendor/vue.js"></script><script type=')
   if(path==='/src/main.js')data=data.toString().replace("import {createApp} from 'vue'", "const {createApp}=globalThis.Vue")
   res.writeHead(200,{'Content-Type':types[path.split('.').pop()]}).end(data)
  }catch{res.writeHead(404).end()}
 })
 app.on('upgrade',(req,socket,head)=>{
   const h=req.headers
   if(!/^(localhost|127\.0\.0\.1):\d+$/.test(h.host)||h.origin!=='http://'+h.host||
      req.url!=='/ws/notifications'||req.method!=='GET'||h.upgrade?.toLowerCase()!=='websocket'||
      !h['sec-websocket-key']||h['sec-websocket-version']!=='13')return socket.destroy()
   const upstream=request(new URL('/ws/notifications',target),{headers:{
     Origin:h.origin,Connection:'Upgrade',Upgrade:'websocket',
     'Sec-WebSocket-Key':h['sec-websocket-key'],'Sec-WebSocket-Version':'13'
   }})
   socket.on('error',()=>socket.destroy())
   socket.on('close',()=>upstream.destroy())
   upstream.on('error',()=>socket.destroy())
   upstream.on('response',r=>{r.resume();socket.destroy()})
   upstream.setTimeout(8000,()=>upstream.destroy())
   upstream.on('upgrade',(res,remote,extra)=>{
     remote.setTimeout(0)
     if(socket.destroyed)return remote.destroy()
     remote.on('error',()=>remote.destroy())
     remote.on('close',()=>socket.destroy())
     socket.on('close',()=>remote.destroy())
     socket.write('HTTP/1.1 101 Switching Protocols\r\nConnection: Upgrade\r\nUpgrade: websocket\r\nSec-WebSocket-Accept: '+res.headers['sec-websocket-accept']+'\r\n\r\n')
     if(extra.length)socket.write(extra)
     if(head.length)remote.write(head)
     socket.pipe(remote).pipe(socket)
   })
   upstream.end()
 })
 return app
}
if(import.meta.main)server().listen(5173,'127.0.0.1',()=>console.log('http://127.0.0.1:5173'))
