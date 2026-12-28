<template>
  <div v-loading="loading">
    <!-- 筛选 -->
    <el-card shadow="never">
      <el-form :inline="true" size="small" style="margin-bottom: 0;" @submit.native.prevent>
        <el-form-item label="统计日期">
          <el-date-picker v-model="date" type="date" value-format="yyyy-MM-dd" :clearable="false" style="width: 150px;"/>
        </el-form-item>
        <el-form-item label="趋势天数">
          <el-select v-model="days" style="width: 110px;">
            <el-option :value="7" label="近 7 天"/>
            <el-option :value="14" label="近 14 天"/>
            <el-option :value="30" label="近 30 天"/>
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="el-icon-search" @click="load">查询</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 统计分析结论 -->
    <el-card shadow="never" style="margin-top: 16px;">
      <div slot="header" class="card-header">智能统计分析</div>
      <el-alert v-if="analysisLines.length === 0" type="info" :closable="false" title="暂无数据，请确认后端与抓拍数据"/>
      <div v-else class="analysis">
        <p v-for="(line, i) in analysisLines" :key="i">
          <i class="el-icon-data-line" style="color: #409EFF; margin-right: 6px;"></i>{{ line }}
        </p>
      </div>
    </el-card>

    <!-- 图表第一行 -->
    <el-row :gutter="16" style="margin-top: 16px;">
      <el-col :span="16">
        <el-card shadow="never">
          <div slot="header" class="card-header">近 {{ days }} 天口罩合规趋势</div>
          <chart-panel :option="trendOption" height="300px"/>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="never">
          <div slot="header" class="card-header">当日口罩状态占比</div>
          <chart-panel :option="maskPieOption" height="300px"/>
        </el-card>
      </el-col>
    </el-row>

    <!-- 图表第二行 -->
    <el-row :gutter="16" style="margin-top: 16px;">
      <el-col :span="12">
        <el-card shadow="never">
          <div slot="header" class="card-header">当日分时抓拍分布</div>
          <chart-panel :option="hourlyOption" height="280px"/>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="never">
          <div slot="header" class="card-header">帽型分布</div>
          <chart-panel :option="capOption" height="280px"/>
        </el-card>
      </el-col>
    </el-row>

    <!-- 图表第三行：人群画像 -->
    <el-row :gutter="16" style="margin-top: 16px;">
      <el-col :span="8">
        <el-card shadow="never">
          <div slot="header" class="card-header">性别分布</div>
          <chart-panel :option="genderOption" height="240px"/>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="never">
          <div slot="header" class="card-header">年龄分布</div>
          <chart-panel :option="ageOption" height="240px"/>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="never">
          <div slot="header" class="card-header">表情分布</div>
          <chart-panel :option="exprOption" height="240px"/>
        </el-card>
      </el-col>
    </el-row>

    <!-- 按日统计表 -->
    <el-card shadow="never" style="margin-top: 16px;">
      <div slot="header" class="card-header">按日统计明细</div>
      <el-table :data="daily" size="small" border stripe>
        <el-table-column prop="stat_date" label="统计日期" width="130"/>
        <el-table-column prop="total" label="抓拍总数"/>
        <el-table-column prop="mask_ok" label="规范佩戴"/>
        <el-table-column prop="mask_bad" label="露鼻"/>
        <el-table-column prop="mask_none" label="未佩戴"/>
        <el-table-column label="合规率">
          <template slot-scope="scope">{{ scope.row.compliance_rate != null ? scope.row.compliance_rate + '%' : '-' }}</template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script>
import ChartPanel from '@/components/ChartPanel'
import {
  getSummary, getTrend, getHourly, getProfile,
  getCapDistribution, getPersonSummary, getDaily
} from '@/api'
import { todayStr, capStyleText, genderText, ageText, exprText } from '@/utils/dict'

export default {
  name: 'Stats',
  components: { ChartPanel },
  data () {
    return {
      loading: false,
      date: todayStr(),
      days: 7,
      summary: { total: 0, mask_ok: 0, mask_bad: 0, mask_none: 0, compliance_rate: 0 },
      overview: { total_face: 0, whitelist_hit: 0, blacklist_hit: 0, stranger_cnt: 0, non_live_cnt: 0 },
      persons: [],
      trend: [],
      hourly: [],
      profile: { gender: [], age: [], expression: [] },
      caps: [],
      daily: []
    }
  },
  computed: {
    analysisLines () {
      const lines = []
      const s = this.summary || {}
      if (s.total) {
        lines.push('【口罩合规】' + this.date + ' 共抓拍 ' + s.total + ' 条，其中规范佩戴 ' + (s.mask_ok || 0) +
          ' 条、露鼻 ' + (s.mask_bad || 0) + ' 条、未佩戴 ' + (s.mask_none || 0) + ' 条；整体合规率 ' +
          (Number(s.compliance_rate) || 0) + '%。')
      } else {
        lines.push('【口罩合规】' + this.date + ' 暂无抓拍数据。')
      }

      // 高峰时段
      if (this.hourly && this.hourly.length) {
        let peak = this.hourly[0]
        this.hourly.forEach(h => { if ((h.total || 0) > (peak.total || 0)) peak = h })
        if (peak && peak.total) {
          lines.push('【时段分析】抓拍高峰出现在 ' + peak.hour + ' 时（' + peak.total + ' 条），该时段未佩戴 ' +
            (peak.mask_none || 0) + ' 条、露鼻 ' + (peak.mask_bad || 0) + ' 条，建议在该时段加强口罩佩戴提醒。')
        }
      }

      // 人群与身份
      const ov = this.overview || {}
      if (ov.total_face) {
        const g = (this.profile.gender || []).map(i => genderText(i.label) + ' ' + i.cnt + ' 条').join('、')
        lines.push('【人群与身份】当日人脸抓拍 ' + ov.total_face + ' 条' + (g ? '（' + g + '）' : '') +
          '；白名单命中 ' + (ov.whitelist_hit || 0) + ' 次、陌生人 ' + (ov.stranger_cnt || 0) + ' 次、黑名单告警 ' +
          (ov.blacklist_hit || 0) + ' 次、非活体 ' + (ov.non_live_cnt || 0) + ' 次。')
        if (this.persons && this.persons.length) {
          lines.push('【白名单命中排行】' + this.persons.slice(0, 3).map(p => p.person_name + '（' + p.hit_cnt + ' 次）').join('、') + '。')
        }
      }

      // 趋势
      if (this.trend && this.trend.length) {
        let sumTotal = 0
        let sumOk = 0
        let best = this.trend[0]
        this.trend.forEach(t => {
          sumTotal += (t.total || 0)
          sumOk += (t.mask_ok || 0)
          if ((Number(t.compliance_rate) || 0) > (Number(best.compliance_rate) || 0)) best = t
        })
        lines.push('【趋势分析】近 ' + this.days + ' 天累计抓拍 ' + sumTotal + ' 条，平均合规率 ' +
          (sumTotal ? (100 * sumOk / sumTotal).toFixed(2) : 0) + '%，合规率最高的一天为 ' +
          best.stat_date + '（' + (Number(best.compliance_rate) || 0) + '%）。')
      }

      // 帽饰
      if (this.caps && this.caps.length) {
        let total = 0
        this.caps.forEach(c => { total += (c.cnt || 0) })
        const top = this.caps[0]
        lines.push('【帽饰分析】共识别帽型 ' + total + ' 次，其中「' + capStyleText(top.capStyle) + '」最多（' +
          top.cnt + ' 次，占 ' + (total ? (100 * top.cnt / total).toFixed(1) : 0) + '%）。')
      }
      return lines
    },
    trendOption () {
      const trend = this.trend || []
      return {
        tooltip: { trigger: 'axis' },
        legend: { data: ['抓拍总数', '规范佩戴', '未佩戴', '合规率'], top: 0 },
        grid: { left: 44, right: 48, top: 36, bottom: 26 },
        xAxis: { type: 'category', data: trend.map(i => String(i.stat_date || '').slice(5)) },
        yAxis: [
          { type: 'value', name: '条' },
          { type: 'value', name: '%', max: 100 }
        ],
        series: [
          { name: '抓拍总数', type: 'bar', barWidth: 14, data: trend.map(i => i.total || 0), itemStyle: { color: '#409EFF' } },
          { name: '规范佩戴', type: 'bar', barWidth: 14, data: trend.map(i => i.mask_ok || 0), itemStyle: { color: '#67C23A' } },
          { name: '未佩戴', type: 'bar', barWidth: 14, data: trend.map(i => i.mask_none || 0), itemStyle: { color: '#F56C6C' } },
          { name: '合规率', type: 'line', yAxisIndex: 1, smooth: true, data: trend.map(i => Number(i.compliance_rate) || 0), itemStyle: { color: '#E6A23C' } }
        ]
      }
    },
    maskPieOption () {
      return {
        tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
        legend: { bottom: 0 },
        series: [{
          type: 'pie',
          radius: ['42%', '68%'],
          center: ['50%', '45%'],
          label: { formatter: '{b}\n{c}' },
          data: [
            { value: this.summary.mask_ok || 0, name: '规范佩戴', itemStyle: { color: '#67C23A' } },
            { value: this.summary.mask_bad || 0, name: '露鼻', itemStyle: { color: '#E6A23C' } },
            { value: this.summary.mask_none || 0, name: '未佩戴', itemStyle: { color: '#F56C6C' } }
          ]
        }]
      }
    },
    hourlyOption () {
      const hours = []
      const ok = []
      const bad = []
      const none = []
      const map = {}
      ;(this.hourly || []).forEach(i => { map[i.hour] = i })
      for (let h = 0; h < 24; h++) {
        hours.push(h + '时')
        const it = map[h] || {}
        ok.push(it.mask_ok || 0)
        bad.push(it.mask_bad || 0)
        none.push(it.mask_none || 0)
      }
      return {
        tooltip: { trigger: 'axis' },
        legend: { data: ['规范佩戴', '露鼻', '未佩戴'], top: 0 },
        grid: { left: 44, right: 16, top: 34, bottom: 26 },
        xAxis: { type: 'category', data: hours, axisLabel: { interval: 2 } },
        yAxis: { type: 'value' },
        series: [
          { name: '规范佩戴', type: 'bar', stack: 'mask', barWidth: 12, data: ok, itemStyle: { color: '#67C23A' } },
          { name: '露鼻', type: 'bar', stack: 'mask', data: bad, itemStyle: { color: '#E6A23C' } },
          { name: '未佩戴', type: 'bar', stack: 'mask', data: none, itemStyle: { color: '#F56C6C' } }
        ]
      }
    },
    capOption () {
      const data = (this.caps || []).map(c => ({ name: capStyleText(c.capStyle), value: c.cnt || 0 }))
      return {
        tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
        legend: { bottom: 0, type: 'scroll', fontSize: 11 },
        series: [{
          type: 'pie',
          radius: ['40%', '66%'],
          center: ['50%', '45%'],
          label: { formatter: '{b}\n{c}' },
          data: data
        }]
      }
    },
    genderOption () {
      const data = (this.profile.gender || []).map(i => ({ name: genderText(i.label), value: i.cnt || 0 }))
      return {
        tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
        legend: { bottom: 0 },
        color: ['#409EFF', '#F56C6C', '#909399'],
        series: [{
          type: 'pie',
          radius: ['40%', '66%'],
          center: ['50%', '45%'],
          label: { formatter: '{b} {c}' },
          data: data
        }]
      }
    },
    ageOption () {
      const list = this.profile.age || []
      return {
        tooltip: { trigger: 'axis' },
        grid: { left: 44, right: 16, top: 20, bottom: 26 },
        xAxis: { type: 'category', data: list.map(i => ageText(i.label)) },
        yAxis: { type: 'value' },
        series: [{ type: 'bar', barWidth: 26, data: list.map(i => i.cnt || 0), itemStyle: { color: '#409EFF' }, label: { show: true, position: 'top' } }]
      }
    },
    exprOption () {
      const list = this.profile.expression || []
      return {
        tooltip: { trigger: 'axis' },
        grid: { left: 44, right: 16, top: 20, bottom: 26 },
        xAxis: { type: 'category', data: list.map(i => exprText(i.label)) },
        yAxis: { type: 'value' },
        series: [{ type: 'bar', barWidth: 26, data: list.map(i => i.cnt || 0), itemStyle: { color: '#E6A23C' }, label: { show: true, position: 'top' } }]
      }
    }
  },
  created () {
    // 今日无数据时默认显示最近有数据的日期
    getDaily({}).then(list => {
      const today = todayStr()
      if (list && list.length && !list.some(i => i.stat_date === today)) {
        this.date = list[0].stat_date
      }
    }).catch(() => {}).then(() => {
      this.load()
    })
  },
  methods: {
    load () {
      this.loading = true
      const d = this.date
      Promise.all([
        getSummary(d).catch(() => null),
        getTrend(this.days).catch(() => []),
        getHourly(d).catch(() => []),
        getProfile(d).catch(() => null),
        getCapDistribution().catch(() => []),
        getPersonSummary(d).catch(() => null),
        getDaily({}).catch(() => [])
      ]).then(res => {
        if (res[0]) this.summary = Object.assign({}, this.summary, res[0])
        this.trend = res[1] || []
        this.hourly = res[2] || []
        if (res[3]) this.profile = Object.assign({}, this.profile, res[3])
        this.caps = res[4] || []
        if (res[5]) {
          if (res[5].overview) this.overview = Object.assign({}, this.overview, res[5].overview)
          this.persons = res[5].persons || []
        }
        this.daily = res[6] || []
        this.loading = false
      })
    }
  }
}
</script>

<style scoped>
.card-header {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}
.analysis p {
  margin: 8px 0;
  font-size: 14px;
  color: #303133;
  line-height: 1.8;
}
</style>