export const people = [
 ['1','张伟','DOCTOR','3'],['2','李娜','DOCTOR','4'],
 ['3','王建国','ELDER','3'],['4','赵秀兰','ELDER','4'],
 ['5','陈晓','FAMILY','3'],['6','管理员','ADMIN',null],
 ['7','停用账号','FAMILY',null]
].map(([userId,displayName,role,elderId])=>({userId,displayName,role,elderId,disabled:userId==='7'}))

// 来自 sql/seed.sql 的虚构记录，不包含登录凭据
const rows=[
  ["1","3","SYS_BP",128,"2026-12-20T08:00:00+08:00","ELDER","3",false],
  ["2","3","SYS_BP",135,"2026-12-21T08:00:00+08:00","FAMILY","5",false],
  ["3","3","SYS_BP",140,"2026-12-22T08:00:00+08:00","DOCTOR","1",false],
  ["4","3","SYS_BP",141,"2026-12-23T08:00:00+08:00","ELDER","3",true],
  ["5","3","SYS_BP",85,"2026-12-24T08:00:00+08:00","FAMILY","5",true],
  ["6","3","SYS_BP",132,"2026-12-25T08:00:00+08:00","DOCTOR","1",false],
  ["7","3","GLU",6.2,"2026-12-22T07:30:00+08:00","ELDER","3",false],
  ["8","3","GLU",7.6,"2026-12-23T07:30:00+08:00","FAMILY","5",true],
  ["9","3","DIA_BP",82,"2026-12-23T08:00:00+08:00","ELDER","3",false],
  ["10","3","HR",76,"2026-12-24T09:00:00+08:00","DEVICE","3",false],
  ["11","4","SYS_BP",138,"2026-12-22T08:30:00+08:00","ELDER","4",false],
  ["12","4","SYS_BP",150,"2026-12-23T08:30:00+08:00","DOCTOR","2",true],
  ["13","4","GLU",5.8,"2026-12-24T07:30:00+08:00","DOCTOR","2",false]
].map(([id,elderId,metric,value,measuredAt,source,enteredBy,abnormal])=>
 ({id,elderId,metric,value,measuredAt,source,enteredBy,abnormal}))

export function records(user,elderId){
 const current=people.find(p=>p.userId===user?.userId)
 if(!current || current.disabled || !elderId || current.elderId!==elderId) return []
 return rows.filter(r=>r.elderId===elderId)
}
export const sample=[{"source":"ELDER","measuredAt":"2026-01-01T08:00:00+08:00","heartRate":72},{"source":"FAMILY","measuredAt":"2026-01-02T08:00:00+08:00","heartRate":81},{"source":"DOCTOR","measuredAt":"2026-01-03T08:00:00+08:00","heartRate":75}]
