export default {
  publicDir:"public",
  resolve:{ alias: {vue:'vue/dist/vue.esm-bundler.js'} },
  define:{__VUE_OPTIONS_API__:true,__VUE_PROD_DEVTOOLS__:false,__VUE_PROD_HYDRATION_MISMATCH_DETAILS__:false},
  server:{host:'127.0.0.1',port:5173,strictPort:true,proxy:{'/ws/notifications':{target:'ws://127.0.0.1:8080',ws:true},'/api':'http://127.0.0.1:8080'}}
}
