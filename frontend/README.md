# 颐脉 · 桌面端
Vue 3 + Vite。Node 24 下 npm install 后 npm run dev，打开 http://127.0.0.1:5173 。npm run build 构建。通过 npm test 检查角色及接口逻辑。
- 服务地址默认进入登录页，可选虚构数据体验。双击预览默认展示家属陈晓。点击右上姓名切换演示身份，退出进入真实登录。演示数据保存在本机 localStorage，只用虚构数据，账号菜单可重置。演示每个家属或医生只绑定一位老人。图片和语音占本地存储空间，刷新前留意存储失败提示。
- 优先加载 HarmonyOS Sans SC。本机可将获授权字体放入 public/fonts/HarmonyOS_Sans_SC.ttf。字体与离线 Vue 完整版 public/vendor/vue.js 不提交。
- 本机备用启动 node offline.mjs，仅代理本机 8080。运行 node preview.mjs 生成静态演示，需要上述本地 Vue 文件。双击 HTML 不支持正式登录。
- 连接后端需启用 mysql 业务服务。聊天与附件请求已按主分支 88ab954 的接口约定加入 elderId。请同时更新并重启后端，确保包含 ContactController。GET /api/elders/{elder}/contacts 提供当前老人的有效联系人。医生在私信或报告里按姓名、角色点选本人或绑定家属。老人和家属自动进入唯一负责医生的会话。未分配医生时联系管理员。选择器适配自 Vue Bits Animated List，许可见 src/surface.js。登录后通过同源 /ws/notifications 接收刷新提示，首帧认证。断开时自动重连，前台每 15 秒补查。附件由当前账号授权读取。启动器更新后需重启 Node 服务。报告可直接按单项指标发送，也可先保存草稿，草稿发送时汇总期间全部指标。
- 收缩压、舒张压分开记录，单位按接口字典。日期界面包含结束日，请求统计和报告时换算为次日零点。历史未触发预警不代表已配置阈值。
- 桌面端使用原生 SVG 绘图和 CSS 动效。图表和控件暂未采用需求文档中的 ECharts 与 Element Plus。

### 桌面预览字体

本机 public/fonts/ 使用原文件 AlimamaShuHeiTi-Bold.woff2、Outfit.ttf、afacad_flux.woff2 和 HarmonyOS_Sans_SC.ttf。前三者对应的声明文件分别为 AlimamaShuHeiTi-Bold-license.txt、Outfit-license.txt、afacad_flux-license.txt。字体文件和生成的本地预览不随 Git 提交，缺失时浏览器使用后备字体。
