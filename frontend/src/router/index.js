import { createRouter, createWebHistory } from 'vue-router'
import AudioSummary from './views/AudioSummary.vue'

const routes = [
  {
    path: '/',
    name: 'AudioSummary',
    component: AudioSummary
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

export default router
