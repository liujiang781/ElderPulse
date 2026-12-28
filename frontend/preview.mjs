// 本地生成可双击查看的静态预览。构建时只使用固定的自有模块。
import {readFileSync,writeFileSync} from 'node:fs'
const read=name=>readFileSync(new URL(name,import.meta.url),'utf8')
const scripts=['api','mock','routes','main'].map(name=>read('src/'+name+'.js')
 .replace(/^import .+$/gm,'').replace(/^export /gm,'')).join('\n')
const html=read('index.html').replace('/src/base.css','src/base.css')
 .replace('<script type="module" src="/src/main.js"></script>',()=>'<script src="public/vendor/vue.js"></script><script type="module">const {createApp}=Vue;\n'+scripts.replace("'/api'+path","'http://127.0.0.1:8080/api'+path")+'</script>')
writeFileSync(new URL('本地预览.html',import.meta.url),html)
