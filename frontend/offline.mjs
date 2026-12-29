// Node 24 本机启动器。只向固定的本机 Spring Boot 服务转发同源请求。
import {createServer,request} from 'node:http'
import {readFile} from 'node:fs/promises'
const types={js:'text/javascript',html:'text/html',css:'text/css',ttf:'font/ttf',woff2:'font/woff2'}
export function server(target='http://127.0.0.1:8080'){
 return createServer(async(req,res)=>{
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
}
if(import.meta.main)server().listen(5173,'127.0.0.1',()=>console.log('http://127.0.0.1:5173'))
