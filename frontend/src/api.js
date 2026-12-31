const id=x=>{
 if(typeof x!=='string'||!x.trim()||x==='.'||x==='..')throw Error('缺少有效编号')
 return encodeURIComponent(x)
}
const query=params=>'?'+new URLSearchParams(params)
export function client(expired=()=>{},send=fetch){
 let token='',until=0,generation=0
 let disconnect=()=>{}
 function listen(onEvent,onStatus){
   disconnect()
   const epoch=generation
   let socket,retry,deadline,stopped=false,delay=1000
   const current=()=>!stopped&&generation===epoch
   function connect(){
     if(!current())return
     if(!token||Date.now()>=until){clear();expired();return}
     const url=new URL('/ws/notifications',location.href)
     url.protocol=location.protocol==='https:'?'wss:':'ws:'
     const ws=socket=new WebSocket(url)
     deadline=setTimeout(()=>ws.close(),10000)
     ws.onopen=()=>{if(current())ws.send(token)}
     ws.onmessage=({data})=>{
       if(!current())return
       if(data==='READY'){clearTimeout(deadline);delay=1000;onStatus(true)}
       if(['READY','MESSAGE','REPORT','ALERT'].includes(data))onEvent(data)
     }
     ws.onclose=()=>{
       clearTimeout(deadline)
       if(!current())return
       onStatus(false)
       retry=setTimeout(connect,delay)
       delay=Math.min(30000,delay*2)
     }
   }
   disconnect=()=>{stopped=true;clearTimeout(deadline);clearTimeout(retry);socket?.close()}
   connect()
 }
 const sessionKey='elderpulse.session.v1'
 function clear(){
   disconnect();token='';until=0;generation++
   try{sessionStorage.removeItem(sessionKey)}catch{}
 }
 function restore(){
   try{
     const saved=JSON.parse(sessionStorage.getItem(sessionKey))
     if(!saved)return false
     if(typeof saved.token==='string'&&saved.token&&Number.isFinite(saved.until)&&saved.until>Date.now()){
       token=saved.token;until=saved.until
       return true
     }
   }catch{}
   clear()
   return false
 }
 async function request(path,method='GET',body,open=false){
   const epoch=generation,headers={Accept:'application/json'}
   if(!open){
     if(!token||Date.now()>=until){clear();expired();throw Error('请重新登录')}
     headers.Authorization='Bearer '+token
   }
   if(body && !(body instanceof FormData)){
     headers['Content-Type']='application/json'
     body=JSON.stringify(body)
   }
   const res=await send('/api'+path,{method,headers,body,redirect:'error',signal:AbortSignal.timeout(8000)})
   if(res.ok && path.startsWith('/attachments/') && method==='GET')return res.blob()
   const json=await res.json().catch(()=>null)
   if(epoch!==generation) throw Error('会话已变更')
   const code=res.ok?json?.code:res.status
   if(code===401&&!open){clear();expired()}
   if(code!==0)throw Object.assign(Error(({401:path==='/auth/login'?'账号或密码错误，或账号已停用':'登录已过期，请重新登录',403:'无访问权限',409:'记录冲突，请核对'})[code]||'接口不可用或响应格式错误'),{code})
   return json.data
 }
 const elder=x=>'/elders/'+id(x)
 return {
  clear,request,listen,restore,
  demo:()=>request('/demo/records','GET',undefined,true),
  async login(username,password){
    clear()
    const data=await request('/auth/login','POST',{username,password},true)
    if(!data?.accessToken||!(data.expiresIn>0))throw Error('登录响应不完整')
    token=data.accessToken;until=Date.now()+data.expiresIn*1000
    try{sessionStorage.setItem(sessionKey,JSON.stringify({token,until}))}catch{}
    return {userId:data.userId,role:data.role}
  },
  me:()=>request('/auth/me'),
  users:(role,page=1)=>request('/users'+query({role,page,size:20})),
  bind:(e,userId,type)=>request(elder(e)+'/relations','POST',{userId,type}),
  unbind:(e,r)=>request(elder(e)+'/relations/'+id(r),'DELETE'),
  notices:(page=1)=>request('/notices'+query({page,size:20})),
  archive:e=>request(elder(e)+'/archive'),
  record:(e,{metric,value,unit,measuredAt})=>request(elder(e)+'/records','POST',{metric,value,unit,measuredAt}),
  alerts:(e,page=1)=>request(elder(e)+'/alerts'+query({page,size:20})),
  stats:(e,metric,start,end)=>request(elder(e)+'/stats'+query({metric,start,end})),
  report:(e,{start,end,advice,recipientId})=>request(elder(e)+'/reports','POST',{start,end,advice,recipientId}),
  historyPath:(peer,e)=>'/conversations/'+id(peer)+'/messages?elderId='+id(e),
  attachment:(attachmentId,peer,e)=>request('/attachments/'+id(attachmentId)+'?conversationId='+id(peer)+'&elderId='+id(e)),
  upload:(conversationId,file,e)=>{
    id(e);id(conversationId)
    const body=new FormData()
    body.append('conversationId',conversationId);body.append('elderId',e);body.append('file',file)
    return request('/attachments','POST',body)
  },
  message:(c,type,payload,e)=>request('/conversations/'+id(c)+'/messages?elderId='+id(e),'POST',
    type==='TEXT'?{type,text:payload}:{type,attachmentId:payload})
 }
}
