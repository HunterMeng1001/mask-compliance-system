<template>
  <div v-loading="loading">
    <div class="date-tip">
      <i class="el-icon-date"></i> 统计日期：<b>{{ activeDate }}</b>
      <span v-if="activeDate !== today" class="date-tip-note">（今日暂无抓拍数据，已自动展示最近有数据的日期）</span>
    </div>
    <!-- 顶部：口罩合规指标 -->
    <el-row :gutter="16">
      <el-col :span="6" v-for="card in statCards" :key="card.label">
        <div class="stat-card" :style="{ borderLeftColor: card.color }">
          <div class="stat-label">{{ card.label }}</div>
          <div class="stat-value" :style="{ color: card.color }">
            {{ card.value }}<span class="stat-unit">{{ card.unit }}</span>
          </div>
          <div class="stat-tip">{{ card.tip }}</div>
        </div>
      </el-col>
    </el-row>

    <!-- 第二行：人像识别指标 -->
    <el-row :gutter="16" style="margin-top: 16px;">
      <el-col :span="6" v-for="m in miniCards" :key="m.label">
        <div class="mini-card">
          <span class="mini-label">{{ m.label }}</span>
          <span class="mini-value" :style="{ color: m.color }">{{ m.value }}</span>
        </div>
      </el-col>
    </el-row>

    <!-- 图表第一行 -->
    <el-row :gutter="16" style="margin-top: 16px;">
      <el-col :span="16">
        <el-card shadow="never">
          <div slot="header" class="card-header">近 7 天口罩合规趋势</div>
          <chart-panel :option="trendOption" height="310px"/>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="never">
          <div slot="header" class="card-header">口罩状态占比（{{ activeDate }}）</div>
          <chart-panel :option="maskPieOption" height="310px"/>
        </el-card>
      </el-col>
    </el-row>

    <!-- 图表第二行 -->
    <el-row :gutter="16" style="margin-top: 16px;">
      <el-col :span="12">
        <el-card shadow="never">
          <div slot="header" class="card-header">分时抓拍分布（{{ activeDate }}）</div>
          <chart-panel :option="hourlyOption" height="280px"/>
        </el-card>
      </el-col>
      <el-col :span="7">
        <el-card shadow="never">
          <div slot="header" class="card-header">人员身份占比（{{ activeDate }}）</div>
          <chart-panel :option="identityPieOption" height="280px"/>
        </el-card>
      </el-col>
      <el-col :span="5">
        <el-card shadow="never">
          <div slot="header" class="card-header">白名单命中 TOP</div>
          <div v-if="persons.length === 0" class="empty-tip">暂无命中记录</div>
          <div v-for="(p, i) in persons.slice(0, 8)" :key="p.person_name" class="rank-item">
            <span class="rank-no" :class="'top' + (i + 1)">{{ i + 1 }}</span>
            <span class="rank-name">{{ p.person_name }}</span>
            <span class="rank-cnt">{{ p.hit_cnt }} 次</span>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script>
import ChartPanel from '@/components/ChartPanel'
import {
  getSummary, getMaskAlertSummary, getPersonAlertSummary,
  getPersonSummary, getTrend, getHourly, getDaily
} from '@/api'
import { todayStr } from '@/utils/dict'

export default {
  name: 'Dashboard',
  components: { ChartPanel },
  data () {
    return {
      loading: false,
      today: todayStr(),
      activeDate: todayStr(),
      summary: { total: 0, mask_ok: 0, mask_bad: 0, mask_none: 0, compliance_rate: 0 },
      maskAlert: { unhandled: 0, nose: 0, none: 0 },
      personAlert: { unhandled: 0, blacklist: 0, stranger: 0, nonLive: 0 },
      overview: {
        total_face: 0, whitelist_hit: 0, blacklist_hit: 0,
        stranger_cnt: 0, live_cnt: 0, non_live_cnt: 0, stranger_alarm: 0
      },
      persons: [],
      trend: [],
      hourly: []
    }
  },
  computed: {
    statCards () {
      return [
        {
          label: '抓拍总数',
          value: this.summary.total || 0,
          unit: '条',
          color: '#409EFF',
          tip: '统计日期 ' + this.activeDate + '，含人脸与人体'
        },
        {
          label: '口罩合规率',
          value: Number(this.summary.compliance_rate) || 0,
          unit: '%',
          color: '#67C23A',
          tip: '规范 ' + (this.summary.mask_ok || 0) + ' 条 / 共 ' + (this.summary.total || 0) + ' 条'
        },
        {
          label: '未佩戴口罩',
          value: this.summary.mask_none || 0,
          unit: '条',
          color: '#F56C6C',
          tip: '其中露鼻 ' + (this.summary.mask_bad || 0) + ' 条'
        },
        {
          label: '未处理告警',
          value: (this.maskAlert.unhandled || 0) + (this.personAlert.unhandled || 0),
          unit: '条',
          color: '#E6A23C',
          tip: '口罩 ' + (this.maskAlert.unhandled || 0) + ' / 人像 ' + (this.personAlert.unhandled || 0)
        }
      ]
    },
    miniCards () {
      return [
        { label: '人脸抓拍', value: this.overview.total_face || 0, color: '#409EFF' },
        { label: '白名单命中', value: this.overview.whitelist_hit || 0, color: '#67C23A' },
        { label: '陌生人（未命中）', value: this.overview.stranger_cnt || 0, color: '#909399' },
        { label: '非活体检测', value: this.overview.non_live_cnt || 0, color: '#F56C6C' }
      ]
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
    identityPieOption () {
      return {
        tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
        legend: { bottom: 0, fontSize: 11 },
        series: [{
          type: 'pie',
          radius: ['42%', '68%'],
          center: ['50%', '45%'],
          label: { formatter: '{c}' },
          data: [
            { value: this.overview.whitelist_hit || 0, name: '白名单命中', itemStyle: { color: '#67C23A' } },
            { value: this.overview.stranger_cnt || 0, name: '陌生人', itemStyle: { color: '#909399' } },
            { value: this.overview.blacklist_hit || 0, name: '黑名单', itemStyle: { color: '#F56C6C' } }
          ]
        }]
      }
    }
  },
  created () {
    this.load()
  },
  methods: {
    load () {
      this.loading = true
      const today = todayStr()
      // 今日无数据时自动回退到最近有数据的日期
      getDaily({}).then(list => {
        let date = today
        if (list && list.length) {
          const hasToday = list.some(i => i.stat_date === today)
          if (!hasToday) date = list[0].stat_date
        }
        this.activeDate = date
        return Promise.all([
          getSummary(date).catch(() => null),
          getMaskAlertSummary().catch(() => null),
          getPersonAlertSummary().catch(() => null),
          getPersonSummary(date).catch(() => null),
          getTrend(7).catch(() => []),
          getHourly(date).catch(() => [])
        ])
      }).then(res => {
        if (res[0]) this.summary = Object.assign({}, this.summary, res[0])
        if (res[1]) this.maskAlert = Object.assign({}, this.maskAlert, res[1])
        if (res[2]) this.personAlert = Object.assign({}, this.personAlert, res[2])
        if (res[3]) {
          if (res[3].overview) this.overview = Object.assign({}, this.overview, res[3].overview)
          this.persons = res[3].persons || []
        }
        this.trend = res[4] || []
        this.hourly = res[5] || []
        this.loading = false
      }).catch(() => { this.loading = false })
    }
  }
}
</script>

<style scoped>
.date-tip {
  margin-bottom: 12px;
  font-size: 13px;
  color: #606266;
}
.date-tip-note {
  color: #E6A23C;
  margin-left: 6px;
}
.stat-card {
  background: #fff;
  border-radius: 4px;
  border-left: 4px solid #409EFF;
  padding: 16px 18px;
  box-shadow: 0 1px 4px rgba(0, 21, 41, 0.06);
}
.stat-label {
  font-size: 13px;
  color: #909399;
}
.stat-value {
  margin-top: 8px;
  font-size: 30px;
  font-weight: 700;
  line-height: 1.1;
}
.stat-unit {
  font-size: 13px;
  font-weight: 400;
  margin-left: 4px;
  color: #909399;
}
.stat-tip {
  margin-top: 8px;
  font-size: 12px;
  color: #909399;
}
.mini-card {
  background: #fff;
  border-radius: 4px;
  padding: 12px 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-shadow: 0 1px 4px rgba(0, 21, 41, 0.06);
}
.mini-label {
  font-size: 13px;
  color: #606266;
}
.mini-value {
  font-size: 22px;
  font-weight: 700;
}
.card-header {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}
.empty-tip {
  color: #909399;
  font-size: 13px;
  text-align: center;
  padding-top: 60px;
}
.rank-item {
  display: flex;
  align-items: center;
  padding: 8px 0;
  border-bottom: 1px dashed #ebeef5;
  font-size: 13px;
}
.rank-no {
  width: 20px;
  height: 20px;
  line-height: 20px;
  text-align: center;
  border-radius: 50%;
  background: #f0f2f5;
  color: #909399;
  font-size: 12px;
  margin-right: 8px;
}
.rank-no.top1 { background: #f56c6c; color: #fff; }
.rank-no.top2 { background: #e6a23c; color: #fff; }
.rank-no.top3 { background: #409eff; color: #fff; }
.rank-name {
  flex: 1;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}
.rank-cnt {
  color: #409EFF;
  font-weight: 600;
}
</style>