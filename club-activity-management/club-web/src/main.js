import { createApp } from 'vue'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import './styles.css'
import App from './App.vue'
import router from './router'

// 应用入口：挂载路由与 Element Plus，具体权限校验由路由守卫和后端共同完成。
createApp(App)
  .use(router)
  .use(ElementPlus)
  .mount('#app')
