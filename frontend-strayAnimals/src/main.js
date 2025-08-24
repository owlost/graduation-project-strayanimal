import './assets/main.css'

import { createApp } from 'vue'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'

import App from './App.vue'
import router from './router'

import 'leaflet/dist/leaflet.css'
import 'leaflet.awesome-markers/dist/leaflet.awesome-markers.css'
import '@fortawesome/fontawesome-free/css/all.css'
import 'leaflet.awesome-markers/dist/leaflet.awesome-markers.js'

const app = createApp(App)

app.use(router)
app.use(ElementPlus)

app.mount('#app')
