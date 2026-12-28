export const roles={ELDER:'老人',FAMILY:'家属',DOCTOR:'医生',ADMIN:'管理员'}
export const routes=[
 ['home','首页','全部'],['users','账号管理','ADMIN','F01'],['relations','关系管理','ADMIN','F02'],
 ['notices','社区公告','全部','F03'],['archive','健康档案','档案','F04'],
 ['records','测量记录','医疗','F05'],['alerts','预警设置','DOCTOR','F06'],
 ['stats','趋势分析','医疗','F07'],['reports','建议报告','医疗','F08'],
 ['chat','医患沟通','医疗','F09']
].map(([path,title,scope,id])=>({path,title,scope,id}))
export function menu(user){
 if(!user || user.disabled || !Object.hasOwn(roles,user.role))return []
 return routes.filter(r=>(r.scope==='档案'&&['ELDER','DOCTOR'].includes(user.role))||r.scope==='全部'||r.scope===user.role||
   (r.scope==='医疗'&&user.role!=='ADMIN'))
}
export function resolve(user,path){
 const allowed=menu(user)
 if(!allowed.length)return 'login'
 return allowed.some(r=>r.path===path)?path:'forbidden'
}
