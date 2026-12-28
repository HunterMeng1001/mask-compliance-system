import Vue from 'vue'
import Router from 'vue-router'
import Layout from '@/layout/Layout'
import Dashboard from '@/views/Dashboard'
import Captures from '@/views/Captures'
import MaskAlerts from '@/views/MaskAlerts'
import PersonAlerts from '@/views/PersonAlerts'
import Outfit from '@/views/Outfit'
import Stats from '@/views/Stats'

Vue.use(Router)

export default new Router({
  routes: [
    { path: '/', redirect: '/dashboard' },
    {
      path: '/',
      component: Layout,
      children: [
        { path: 'dashboard', name: 'Dashboard', component: Dashboard, meta: { title: '数据看板' } },
        { path: 'captures', name: 'Captures', component: Captures, meta: { title: '抓拍记录' } },
        { path: 'mask-alerts', name: 'MaskAlerts', component: MaskAlerts, meta: { title: '口罩告警' } },
        { path: 'person-alerts', name: 'PersonAlerts', component: PersonAlerts, meta: { title: '人像告警' } },
        { path: 'outfit', name: 'Outfit', component: Outfit, meta: { title: '穿搭建议' } },
        { path: 'stats', name: 'Stats', component: Stats, meta: { title: '统计分析' } }
      ]
    }
  ]
})