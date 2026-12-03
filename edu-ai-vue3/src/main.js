import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import { installLocale } from './locales'
import './styles/tokens.css'
import './styles/app.css'
import './styles/auth.css'

const app = createApp(App)
installLocale(app)
app.use(router)

router.isReady().then(() => {
  app.mount('#app')
})
