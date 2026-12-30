const graph=`
<div class="between"><h2>{{metrics[metric][0]}}趋势</h2><small>{{start}}　至　{{end}}</small></div>
<div class="heroNum" v-if="points.length"><strong>{{points.at(-1).value}}</strong> {{metrics[metric][1]}}　<span class="muted">最近一次 · {{dateText(points.at(-1).measuredAt)}}</span></div>
<svg v-if="chart.length" class="plot" viewBox="0 0 660 201">
<defs><linearGradient id="area" x2="0" y2="1"><stop stop-color="var(--accent)" stop-opacity=".3"/><stop offset="1" stop-color="var(--accent)" stop-opacity=".01"/></linearGradient></defs>
<path v-for="y in [38,84,130,174]" :d="'M14 '+y+'H646'" stroke="currentColor" stroke-opacity=".16" stroke-dasharray="3 5"/>
<polygon :points="chart[0].x+',174 '+line+' '+chart.at(-1).x+',174'" fill="url(#area)"/>
<polyline :points="line" fill="none" stroke="var(--accent)" stroke-width="3.3" stroke-linejoin="round"/>
<g v-for="(p,i) in chart" :transform="'translate('+p.x+' 0)'" @mouseenter="hover=i" @mouseleave="hover=-1">
<circle :cy="p.y" :r="hover===i?8:5" fill="var(--accent)" stroke="white" stroke-width="2"><title>{{dateText(p.measuredAt)}} · {{p.value}}</title></circle>
<g v-if="points.length<=9||hover===i||i%Math.ceil(points.length/7)===0" text-anchor="middle" fill="currentColor"><text :y="p.y-13" font-size="14" font-weight="680">{{p.value}}{{p.abnormal==null?' *':p.abnormal?' !':''}}</text><text y="195" font-size="13">{{p.measuredAt.slice(5,10).replace('-','/')}}</text></g>
</g></svg><p v-else class="blank">这段时间还没有测量记录</p>
<div class="summary"><span>共 <b>{{points.length}}</b> 次</span><span>平均 <b>{{avg}}</b></span><span>超出范围 <b>{{abnormal}}</b> 次</span><span v-if="unassessed">* 未评估 <b>{{unassessed}}</b> 次</span></div>`
const filters=`<div class="row controls"><label>指标<select v-model="metric" @change="liveStats=null"><option v-for="(m,k) in metrics" :value="k">{{m[0]}}</option></select></label><label>开始日期<date-field v-model="start" @change="liveStats=null"/></label><label>结束日期<date-field v-model="end" @change="liveStats=null"/></label><button @click="query">查询</button></div>`
const news=`<button class="entry" v-for="n in db.notices.slice(0,page==='home'?3:db.notices.length)" @click="open('article',n)"><span>{{n.title}}</span><small>{{dateText(n.createdAt).slice(0,10)}}　↗</small></button><p v-if="!db.notices.length">暂时没有公告</p>`
export const layout=`
<div class="shell" :data-finish="finish" :data-role="appearance" :class="{compact:appearance!=='ELDER'}" :style="css" @keydown.esc="close">
<svg width="0" height="0" aria-hidden="true" style="position:absolute;pointer-events:none">
<defs><filter id="frostOptics" x="0%" y="0%" width="100%" height="100%" color-interpolation-filters="sRGB">
<feTurbulence type="fractalNoise" baseFrequency=".25" numOctaves="2" seed="31" result="scatter"/>
<feDisplacementMap in="SourceGraphic" in2="scatter" :scale="grit*0.85" xChannelSelector="R" yChannelSelector="G"/>
</filter></defs></svg>
<template v-if="finish==='classic'"><div class="scene" v-html="scene"></div></template>
<div v-else-if="admin||doctor||finish==='butter'" :key="appearance" class="bits" v-bits="[appearance,theme[1],theme[2],theme[finish==='butter'?4:3],theme[11],theme[9]?theme[10]:''].join('|')" aria-hidden="true"><canvas></canvas></div>
<div v-else-if="user&&finish==='frost'" class="refraction" aria-hidden="true"><i></i><i></i><i></i></div>
<header><div class="brand"><ico n="logo"/>颐脉 <b>ElderPulse</b></div>
<div class="row">

<button class="tool" @click="panel=panel==='theme'?'':'theme'"><ico n="color"/> 调色</button>
<template v-if="user">
<button class="tool" @click="open('notes')" aria-label="站内通知"><ico n="bell"/>{{notices.length||''}}</button>
<button class="identity" @click="open('switch')"><i>{{user.displayName[0]}}</i>{{user.displayName}}{{user.displayName===roles[user.role]?'':' · '+roles[user.role]}} ⌄</button>
</template></div></header>
<div class="welcome" v-if="!user">
<svg viewBox="0 0 1440 540" preserveAspectRatio="none" class="pulseArt" aria-hidden="true">
<defs><linearGradient id="pulseLight"><stop stop-color="var(--hill)"/><stop offset=".38" stop-color="var(--accent)"/><stop offset=".74" stop-color="var(--sky)"/><stop offset="1" stop-color="white"/></linearGradient></defs>
<g fill="none" stroke="url(#pulseLight)">
<g class="pulseSwell">
<g class="pulseFlow" stroke="color-mix(in srgb,var(--accent) 70%,var(--hill))">
<path v-for="i in 36" :key="i" :opacity=".085+i*.005" :d="'M'+(-960+i*2)+' 288 '+('c160 '+(100-i*5.6)+' 320 '+(100-i*5.6)+' 480 0 s320 '+(i*5.6-100)+' 480 0 ').repeat(3)"/>
</g>
</g>
<path d="M0 304 C120 316 146 272 250 272 H310 Q330 272 342 250 T376 272 H401 L424 319 461 134 501 373 532 257 546 272 H570 C620 272 613 211 670 238 S770 292 850 255 S1180 190 1440 312" stroke-width="3" stroke-linejoin="round"/>
</g></svg>
<div class="welcomeTitle"><h1>颐脉</h1><p>社区智慧养老健康监测平台</p></div>
<section class="login glass">
<h2>账号登录</h2>
<form @submit.prevent="login"><label>账号<input v-model.trim="auth.username" autocomplete="username" placeholder="请输入账号" required></label>
<label>密码<span class="passField"><input :type="showPassword?'text':'password'" v-model="auth.password" autocomplete="current-password" placeholder="请输入密码" required><button type="button" :aria-pressed="showPassword" @click="showPassword=!showPassword">{{showPassword?'隐藏':'显示'}}</button></span></label>
<button class="primary" :disabled="busy">{{busy?'登录中…':'登录'}}</button><p v-if="error" role="alert" class="warn">{{error}}</p></form>
<button class="tryDemo" :disabled="busy" @click="demo('3')">使用虚构数据体验 →</button></section></div>
<main v-else>
<aside class="glass">
<div class="navTitle">{{live?'已连接后端':'本地演示'}}　·　{{roles[user.role]}}</div>
<nav><button v-for="r in links" :class="{on:r.path===page}" @click="go(r.path)"><ico :n="r.path"/>{{r.title}}</button></nav>
<div class="tail"><button @click="exit()"><ico n="exit"/>退出登录</button></div>
</aside>
<article :key="page+uid+eid">
<div class="intro between"><div v-if="admin" class="adminMark" aria-hidden="true">EP / ADMIN</div>
<div><div class="date">{{new Date().toLocaleDateString('zh-CN',{year:'numeric',month:'long',day:'numeric',weekday:'long'})}}</div>
<h1>{{page==='home'&&!admin&&!doctor?(user.role==='FAMILY'? (elder?.displayName||'家人')+'的健康近况':'你好，'+user.displayName):title}}</h1></div>
<div class="row">
<select v-if="(elders.length>1||doctor||admin)&&user.role!=='ELDER'&&(!admin||page==='relations')" v-model="eid" @change="go(page)" aria-label="选择老人"><option v-for="e in elders" :value="e.elderId">{{e.displayName}} · 老人</option></select>
<button v-if="live&&page!=='chat'" @click="load">刷新</button>
<button class="primary" v-if="elder&&!admin&&['home','records','stats'].includes(page)" @click="add"><ico n="plus"/>记录测量</button>
<button class="primary" v-if="admin&&page==='notices'" @click="open('notice')">发布公告</button>
</div></div>
<p v-if="error&&!panel" class="glass warn">{{error}}</p>
<section class="glass pad" v-if="!elder&&!admin&&page!=='notices'">暂无可访问的老人，请联系管理员检查绑定或分配。</section>
<template v-else-if="page==='home'">
<div v-if="!admin" class="dashboard">
<div class="glass pad chart">${graph}</div>
<div class="glass pad metricList"><div class="between"><h2>测量概览</h2><button class="link" @click="go('records')">全部 ↗</button></div>
<button v-for="(m,k) in metrics" class="entry" :class="{selected:metric===k}" @click="metric=k;liveStats=null">
<span>{{m[0]}}</span><span><b>{{list.find(r=>r.metric===k)?.value??'—'}}</b> <small>{{m[1]}}</small></span></button>
</div></div>
<section v-else class="glass pad memberPanel"><div class="between"><h2>在用账号</h2><button class="link" @click="go('users')">管理账号 ↗</button></div><div class="summary"><button v-for="(r,k) in roles" @click="go('users');roleFilter=k"><span><ico :n="({ADMIN:'relations',DOCTOR:'archive',ELDER:'users',FAMILY:'home'})[k]"/> {{r}}</span><b>{{db.users.filter(x=>x.role===k&&x.enabled).length}}</b></button></div></section>
<div class="dashboard low"><section class="glass pad" v-if="doctor"><div class="between"><h2>待处理预警</h2><button class="link" @click="go('alerts')">全部预警 ↗</button></div><button class="entry" v-for="a in alerts.filter(a=>a.status!=='HANDLED').slice(0,3)" @click="go('alerts')"><span>{{elder.displayName}}　{{metrics[a.metric][0]}}</span><b class="warn">{{a.metricValue}} {{metrics[a.metric][1]}}</b><small>{{dateText(a.createdAt)}}</small></button><p v-if="!alerts.some(a=>a.status!=='HANDLED')">暂无待处理预警</p></section><section v-else class="glass pad"><div class="between"><h2>社区资讯</h2><button @click="go('notices')" class="link">更多 ↗</button></div>${news}</section>
<section class="glass pad"><h2>{{admin?'社区管理':doctor?'诊疗工具':'健康服务'}}</h2>
<button v-for="n in admin?['users','relations']:doctor?['archive','reports','chat']:['reports','chat']" class="entry" @click="go(n)">{{links.find(r=>r.path===n)?.title}} {{n==='alerts'?alerts.filter(a=>a.status!=='HANDLED').length+' 条待处理':''}}<ico n="arrow"/></button>
</section></div></template>
<section class="glass pad" v-else-if="page==='records'||page==='stats'">
${filters}<template v-if="page==='stats'">${graph}</template>
<h2>测量明细 · {{elder.displayName}}</h2>
<table><thead><tr><th>测量时间</th><th>指标</th><th>数值</th><th>数据来源</th><th>预警</th></tr></thead>
<tbody><tr v-for="r in filtered"><td>{{dateText(r.measuredAt)}}</td><td>{{metrics[r.metric][0]}}</td><td>{{r.value}} {{metrics[r.metric][1]}}</td><td>{{source[r.source]}}</td><td :class="{warn:r.abnormal}">{{r.abnormal==null?'未评估':r.abnormal?'超出范围':'正常'}}</td></tr></tbody></table>
<p v-if="!filtered.length">暂无匹配记录，请调整指标或日期</p>
<button v-if="doctor" @click="open('report')" :disabled="!points.length">撰写报告</button></section>
<section class="glass pad" v-else-if="page==='archive'"><div class="between"><h2>{{elder.displayName}}的档案</h2><button v-if="doctor" @click="open('profile',profile)">编辑档案</button></div>
<div class="entry" v-for="(v,k) in {heightCm:'身高 (cm)',bloodType:'血型',medicalHistory:'既往病史',allergyHistory:'过敏史'}">{{v}}<b>{{profile[k]||'未登记'}}</b></div></section>
<section class="glass pad" v-else-if="page==='alerts'">
<div class="between"><h2>预警记录 · {{elder.displayName}}</h2><button @click="open('limit',{metric})">设置阈值</button></div>
<div class="entry" v-for="a in alerts"><span>{{dateText(a.createdAt)}}　{{metrics[a.metric][0]}}　<b>{{a.metricValue}} {{metrics[a.metric][1]}}</b></span><button v-if="a.status!=='HANDLED'" @click="update('handle',a)">标为已处理</button><small v-else>已处理</small></div><p v-if="!alerts.length">暂无异常预警</p></section>
<section class="glass pad" v-else-if="page==='reports'">
<template v-if="doctor">${filters}<div class="between"><h2>{{elder.displayName}} · {{metrics[metric][0]}} · {{points.length}} 次</h2>
<button class="primary" :disabled="!points.length" @click="open('report')">撰写建议报告</button></div>
<h2>草稿箱 · {{drafts.length}}</h2>
<button class="entry" v-for="r in drafts" :key="r.reportId" @click="editDraft(r)"><span>{{r.start}} 起　{{r.advice?.slice(0,32)||'未填写建议'}}</span><b>继续编辑 →</b></button>
<small v-if="!drafts.length">撰写时可先保存草稿，发送前仅自己可见。</small></template>
<h2>{{doctor?'已发送':'收到的报告'}}</h2>
<details v-for="r in inbox" :key="r.reportId||r.sentAt"><summary>{{dateText(r.sentAt)}}　{{r.summary}}　{{doctor?'→ '+name(r.recipientId):''}}</summary><p>统计期间　{{r.startDate}} 至 {{r.endDate}}</p><h3>医生建议</h3><p>{{r.advice}}</p></details>
<p v-if="!inbox.length">暂无报告</p></section>
<section class="glass pad" v-else-if="page==='notices'">${news}</section>
<section class="glass pad" v-else-if="page==='users'">
<div class="between"><select v-model="roleFilter" aria-label="筛选身份"><option value="">全部身份</option><option v-for="(r,k) in roles" :value="k">{{r}}</option></select><input placeholder="搜索账号或姓名" v-model.trim="search"><button @click="open('user',{role:'ELDER'})">新建账号</button></div>
<table><thead><tr><th>姓名</th><th>账号</th><th>身份</th><th>状态</th><th>操作</th></tr></thead><tbody><tr v-for="u in activeUsers" :key="u.userId"><td>{{u.displayName}}</td><td>{{u.username}}</td><td>{{roles[u.role]}}</td><td>{{u.enabled?'已启用':'已停用'}}</td><td><button :disabled="u.userId===uid" @click="update('toggle',u)">{{u.enabled?'停用':'启用'}}</button></td></tr></tbody></table></section>
<section class="glass pad" v-else-if="page==='relations'">
<div class="between"><h2>{{elder?.displayName}} · 人员关系</h2><button :disabled="!elder" @click="open('bind')">绑定家属 / 分配医生</button></div><div class="entry" v-for="b in bindings">{{roles[b.type]}}　{{name(b.userId)}}<button @click="update('unbind',b)">解除关系</button></div><p v-if="!bindings.length">暂无关联</p></section>
<section class="glass pad" v-else-if="page==='chat'">
<div class="row"><h2>私信</h2>
<form v-if="live" class="row" @submit.prevent="if(peer!==form.peer){peer=form.peer;contact()}else refreshInbox('READY')"><input required pattern="[0-9]+" v-model="form.peer" placeholder="对方账号 ID"><button>打开对话</button></form>
<select v-else v-model="peer" @change="contact"><option v-for="p in contacts" :value="p.userId">{{p.displayName}} · {{roles[p.role]}}</option></select>
<button v-if="live&&peer" @click="refreshInbox('READY')">刷新对话</button><small v-if="live">{{online?'实时接收中':'连接中 · 每 15 秒刷新'}}　{{peer?'当前对话 · '+name(peer):''}}</small></div>
<div ref="log" class="log"><p v-if="!peer">请选择有联系权限的对象</p><p v-else-if="!messages.length">暂无消息</p>
<div v-for="m in messages" :key="m.messageId||m.id" :class="{mine:m.senderId===uid}"><small>{{name(m.senderId)}}　{{dateText(m.createdAt)}}</small>
<p v-if="m.type==='TEXT'">{{m.text}}</p><small v-else-if="!m.url&&!m.attachmentId">{{m.type==='VOICE'?'语音':'图片'}}附件不可用</small><button v-else-if="!m.url&&!files[m.attachmentId]" @click="attachment(m)">加载{{m.type==='VOICE'?'语音':'图片'}}</button>
<img v-else-if="m.type==='IMAGE'" :src="m.url||files[m.attachmentId]" alt="聊天图片"><audio v-else controls :src="m.url||files[m.attachmentId]"></audio></div></div>
<form class="row" v-if="peer" @submit.prevent="send()"><input v-model="draft" maxlength="1000" placeholder="输入消息" style="flex:1"><input hidden type="file" ref="image" accept="image/png,image/jpeg" @change="if($event.target.files.length)send('IMAGE',$event.target.files[0]);$event.target.value=''"><button type="button" :disabled="busy||recording" @click="$refs.image.click()">图片</button>
<button type="button" :disabled="busy" @click="voice">{{recording?'停止并发送':'录制语音'}}</button><button v-if="recording" type="button" @click="stop">取消录音</button><button class="primary" :disabled="!draft.trim()||busy||recording">发送</button></form>
</section>
</article></main>
<div v-if="panel" :class="panel==='theme'?'floating':'shade'" @click.self="close">
<div class="glass modal" role="dialog" aria-modal="true">
<div class="between"><h2>{{({theme:'调色台',notes:'站内通知',switch:'当前账号',record:'新增测量',profile:'编辑档案',limit:'预警阈值',report:'健康建议报告',notice:'社区资讯',article:'资讯详情',user:'新建账号',bind:'建立关系'})[panel]}}</h2><button aria-label="关闭" @click="close"><ico n="close"/></button></div>
<template v-if="panel==='theme'"><p>{{roles[appearance]||"登录页"}}配色 · 仅对当前身份生效</p><div class="paletteModes" v-if="doctor||appearance==='FAMILY'">
<button type="button" v-for="mode in [false,true]" :aria-pressed="!!theme[9]===mode" @click="theme[9]=mode">
<i :style="{background:'linear-gradient(115deg,'+(doctor?theme[2]:theme[4])+', '+(doctor?theme[3]:theme[11])+(mode?', '+theme[10]:'')+')'}"></i>
{{mode?(doctor?'加浅紫':'加雾蓝'):'双色'}}</button></div>
<div class="row swatches" v-if="appearance!=='FAMILY'"><button v-for="(p,i) in palettes" @click="pick(i)"><i :style="{background:'linear-gradient('+p[1]+','+p[2]+' 55%,'+p[3]+')'}"></i>{{p[0]}}</button></div>
<label class="entry" v-for="(l,i) in labels">{{themeLabels[i]}} <span>{{theme[i+1]}}　<input type="color" v-model="theme[i+1]"></span></label>
<label class="entry" v-if="appearance==='FAMILY'">点缀橘红<span>{{theme[11]}}　<input type="color" v-model="theme[11]"></span></label>
<label class="entry" v-if="theme[9]">第三色<span>{{theme[10]}}　<input type="color" v-model="theme[10]"></span></label>
<template v-if="theme"><label>{{admin?'底板浓度':'玻璃白度'}} · {{theme[6]}}%<input type="range" min="12" max="96" v-model="theme[6]"></label>
<label>模糊程度 · {{theme[7]}} px<input type="range" min="0" max="48" v-model="theme[7]"></label>
<label>折射强度 · {{grit}}%<input type="range" min="0" max="85" :value="grit" @input="theme[8]=+$event.target.value"></label></template><button @click="pick()">恢复此身份默认</button> <small>本机自动保存</small></template>
<template v-if="panel==='switch'"><p>{{user.displayName}} · {{roles[user.role]}}</p>
<template v-if="!live"><small>切换演示身份 · 仅使用虚构数据</small><button class="entry" v-for="p in db.users.filter(x=>x.enabled)" @click="demo(p.userId)">{{p.displayName}}<small>{{roles[p.role]}}</small></button></template>
<button v-if="!live" @click="resetDemo">重置演示数据</button> <button @click="exit()">{{live?'退出':'进入正式登录'}}</button></template>
<template v-if="panel==='notes'"><small v-if="live">{{online?'实时接收中':'正在重连 · 每 15 秒刷新'}}</small><p v-if="!notices.length">暂无站内通知</p><p v-for="n in notices">{{n.title}}　{{dateText(n.createdAt)}}</p></template>
<template v-if="panel==='article'"><h2>{{form.title}}</h2><small>{{dateText(form.createdAt)}}</small><p>{{form.content}}</p><div class="row" v-if="admin"><button @click="panel='notice'">编辑</button><button @click="update('remove',db.notices.find(n=>n.noticeId===form.noticeId))">撤下</button></div></template>
<form class="stack" v-if="['record','profile','limit','report','user','bind','notice'].includes(panel)" @submit.prevent="panel==='record'?save():update(({profile:'archive',limit:'limit',report:'report',user:'user',bind:'bind',notice:'notice'})[panel])">
<template v-if="panel==='record'||panel==='limit'">
<b>{{elder.displayName}} · {{roles[user.role]}}</b>
<label>测量指标<select v-model="form.metric" @change="form.value=form.lower=form.upper=null"><option v-for="(m,k) in metrics" :value="k">{{m[0]}} · {{m[1]}}</option></select></label>
<template v-if="panel==='record'"><label>测量时间（北京时间）<date-field v-model="form.time" :time="true" required/></label>
<label>数值 · {{metrics[form.metric][1]}}<input v-model.number="form.value" type="number" step="0.01" required :min="metrics[form.metric][2]" :max="metrics[form.metric][3]" :placeholder="metrics[form.metric].slice(2).join(' – ')"></label></template>
<template v-else><small v-if="!live">当前范围　{{db.limits[eid+form.metric]?.join(' — ')||'未设置'}}</small><label>下限<input v-model.number="form.lower" type="number" required step=".01"></label><label>上限<input v-model.number="form.upper" type="number" required step=".01"></label></template></template>
<template v-if="panel==='profile'"><label>身高 cm<input v-model.number="form.heightCm" type="number" min="1" max="260" step=".1" required></label><label>血型<input v-model="form.bloodType"></label><label>病史<textarea v-model="form.medicalHistory"></textarea></label><label>过敏史<textarea v-model="form.allergyHistory"></textarea></label></template>
<template v-if="panel==='report'">
<template v-if="form.reportId"><b>{{elder.displayName}} · 草稿 · 全部指标</b>
<div class="row"><label>开始日期<date-field v-model="form.start" required/></label><label>结束日期<date-field v-model="form.last" required/></label></div></template>
<template v-else><b>{{elder.displayName}} · {{metrics[metric][0]}}</b><small>{{start}} 至 {{end}}</small><div>{{points.length}} 次记录　均值 {{avg}} {{metrics[metric][1]}}　异常 {{abnormal}} 次　未评估 {{unassessed}} 次</div>
<small>直接发送仅统计当前指标。保存为草稿后，将汇总该时段全部指标。</small></template>
<label>医生建议<textarea v-model="form.advice" maxlength="2000" required></textarea></label>
<label>收件人<select v-if="!live" v-model="form.recipientId" required><option v-for="r in recipients" :value="r.userId">{{r.displayName}}</option></select>
<input v-else required pattern="[0-9]+" v-model="form.recipientId" :placeholder="'老人 ID '+eid+' 或已绑定家属 ID'"></label>
<button type="button" :disabled="busy" @click="update('draft')">保存草稿（无需收件人）</button></template>
<template v-if="panel==='notice'"><label>标题<input required v-model="form.title"></label><label>正文<textarea required v-model="form.content"></textarea></label></template>
<template v-if="panel==='user'"><label>姓名<input v-model.trim="form.displayName" required></label><label>账号<input v-model.trim="form.username" required></label><label v-if="live">初始密码<input type="password" autocomplete="new-password" required v-model="form.password"></label>
<label>身份<select v-model="form.role"><option v-for="k in ['ELDER','FAMILY','DOCTOR']" :value="k">{{roles[k]}}</option></select></label></template>
<template v-if="panel==='bind'"><p>关联老人 · {{elder.displayName}}</p><select v-model="form.userId" required><option v-for="u in db.users.filter(x=>x.enabled&&['DOCTOR','FAMILY'].includes(x.role))" :value="u.userId">{{u.displayName}} · {{roles[u.role]}}</option></select><small v-if="!live">演示账号只保留一位关联老人，重新分配将替换旧关系。</small></template>
<button class="primary" :disabled="busy">{{panel==='report'?'确认发送':panel==='notice'?'保存并发布':'确认保存'}}</button></form>
<p class="warn" v-if="error">{{error}}</p></div></div>
<div role="status" v-if="toast" class="toast">{{toast}}</div></div>`
