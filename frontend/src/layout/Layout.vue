<template>
  <el-container class="layout">
    <el-aside width="220px" class="aside">
      <div class="logo">
        <div class="logo-title">边缘智能分析平台</div>
        <div class="logo-sub">SenseNebula-AIE · 口罩合规 / 人像识别</div>
      </div>
      <el-menu
        :default-active="$route.path"
        router
        background-color="#1f2d3d"
        text-color="#bfcbd9"
        active-text-color="#409EFF"
        class="menu">
        <el-menu-item index="/dashboard"><i class="el-icon-s-home"></i><span>数据看板</span></el-menu-item>
        <el-menu-item index="/captures"><i class="el-icon-camera"></i><span>抓拍记录</span></el-menu-item>
        <el-menu-item index="/mask-alerts"><i class="el-icon-warning-outline"></i><span>口罩告警</span></el-menu-item>
        <el-menu-item index="/person-alerts"><i class="el-icon-user"></i><span>人像告警</span></el-menu-item>
        <el-menu-item index="/outfit"><i class="el-icon-magic-stick"></i><span>穿搭建议</span></el-menu-item>
        <el-menu-item index="/stats"><i class="el-icon-data-analysis"></i><span>统计分析</span></el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="header">
        <div class="header-title">{{ $route.meta.title }}</div>
        <div class="header-right">
          <i class="el-icon-time"></i> {{ now }}
        </div>
      </el-header>
      <el-main class="main">
        <router-view/>
      </el-main>
    </el-container>
  </el-container>
</template>

<script>
export default {
  name: 'Layout',
  data () {
    return {
      now: '',
      timer: null
    }
  },
  created () {
    this.tick()
    this.timer = setInterval(this.tick, 1000)
  },
  beforeDestroy () {
    clearInterval(this.timer)
  },
  methods: {
    tick () {
      const d = new Date()
      const p = n => (n < 10 ? '0' + n : '' + n)
      this.now = d.getFullYear() + '-' + p(d.getMonth() + 1) + '-' + p(d.getDate()) +
        ' ' + p(d.getHours()) + ':' + p(d.getMinutes()) + ':' + p(d.getSeconds())
    }
  }
}
</script>

<style scoped>
.layout {
  height: 100vh;
}
.aside {
  background: #1f2d3d;
  overflow: hidden;
}
.logo {
  height: 86px;
  padding: 16px 14px 0;
  color: #fff;
  border-bottom: 1px solid #2f4055;
}
.logo-title {
  font-size: 18px;
  font-weight: 600;
  letter-spacing: 1px;
}
.logo-sub {
  margin-top: 6px;
  font-size: 11px;
  color: #8a9bb0;
}
.menu {
  border-right: none;
}
.header {
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-shadow: 0 1px 4px rgba(0, 21, 41, 0.08);
}
.header-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}
.header-right {
  font-size: 13px;
  color: #909399;
}
.main {
  background: #f0f2f5;
  padding: 16px;
  overflow-y: auto;
}
</style>