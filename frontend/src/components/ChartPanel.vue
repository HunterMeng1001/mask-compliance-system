<template>
  <div ref="chart" :style="{ height: height, width: '100%' }"></div>
</template>

<script>
import echarts from 'echarts'

// echarts 封装：option 变化自动重绘，窗口缩放自适应
export default {
  name: 'ChartPanel',
  props: {
    option: { type: Object, required: true },
    height: { type: String, default: '300px' }
  },
  watch: {
    option: {
      deep: true,
      handler () {
        this.render()
      }
    }
  },
  mounted () {
    this.chart = echarts.init(this.$refs.chart)
    this.render()
    window.addEventListener('resize', this.onResize)
  },
  beforeDestroy () {
    window.removeEventListener('resize', this.onResize)
    if (this.chart) {
      this.chart.dispose()
      this.chart = null
    }
  },
  methods: {
    render () {
      if (this.chart) {
        this.chart.setOption(this.option || {}, true)
      }
    },
    onResize () {
      if (this.chart) {
        this.chart.resize()
      }
    }
  }
}
</script>