import {existsSync,readFileSync,writeFileSync} from 'node:fs'
const read=name=>readFileSync(new URL(name,import.meta.url),'utf8')
const scripts=['surface','bits','api','mock','routes','scene','view','main'].map(name=>read('src/'+name+'.js')
 .replace(/^import .+$/gm,'').replace(/^export /gm,'')).join('\n')
const html=read('index.html').replace('<link rel="stylesheet" href="/src/base.css">',()=>'<style>'+read('src/base.css').replaceAll('/fonts/','public/fonts/')+'</style>')
 .replace('<script type="module" src="/src/main.js"></script>',()=>'<script src="public/vendor/vue.js"></script><script type="module">const {createApp}=Vue;\n'+scripts.replace('async login(){',"async login(){if(location.protocol==='file:'){this.error='正式登录请用本地开发服务打开，双击版仅供离线演示';return}")+'</script>')

// 本机预览内嵌本地资源，不上传生成的 HTML。
const portable=html.replace(/public\/fonts\/[\w.-]+\.(ttf|woff2)/g,(file,type)=>!existsSync(new URL(file,import.meta.url))?file:'data:font/'+type+';base64,'+readFileSync(new URL(file,import.meta.url)).toString('base64'))
 .replace('<script src="public/vendor/vue.js"></script>',()=>'<script>'+read('public/vendor/vue.js').replace(/<\/script/gi,'<\\/script')+'</script>')
const licenses=['Outfit','afacad_flux','AlimamaShuHeiTi-Bold'].map(n=>'public/fonts/'+n+'-license.txt')
 .filter(f=>existsSync(new URL(f,import.meta.url))).map(read).join('\n')
writeFileSync(new URL('本地预览.html',import.meta.url),portable+'\n<!-- Font notices\n'+licenses+'\n-->')
