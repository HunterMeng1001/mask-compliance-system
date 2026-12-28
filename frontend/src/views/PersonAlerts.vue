<template>
  <div>
    <!-- 汇总卡片 -->
    <el-row :gutter="16">
      <el-col :span="6">
        <div class="stat-card" style="border-left-color: #F56C6C;">
          <div class="stat-label">未处理人像告警</div>
          <div class="stat-value" style="color: #F56C6C;">{{ summary.unhandled }}<span class="stat-unit">条</span></div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card" style="border-left-color: #F56C6C;">
          <div class="stat-label">未处理 · 黑名单</div>
          <div class="stat-value" style="color: #F56C6C;">{{ summary.blacklist }}<span class="stat-unit">条</span></div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card" style="border-left-color: #E6A23C;">
          <div class="stat-label">未处理 · 陌生人库</div>
          <div class="stat-value" style="color: #E6A23C;">{{ summary.stranger }}<span class="stat-unit">条</span></div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card" style="border-left-color: #E6A23C;">
          <div class="stat-label">未处理 · 非活体</div>
          <div class="stat-value" style="color: #E6A23C;">{{ summary.nonLive }}<span class="stat-unit">条</span></div>
        </div>
      </el-col>
    </el-row>

    <!-- 筛选 + 表格 -->
    <el-card shadow="never" style="margin-top: 16px;">
      <el-form :inline="true" size="small" style="margin-bottom: 6px;">
        <el-form-item label="处理状态">
          <el-select v-model="query.handled" placeholder="全部" clearable style="width: 120px;">
            <el-option label="未处理" :value="0"/>
            <el-option label="已处理" :value="1"/>
          </el-select>
        </el-form-item>
        <el-form-item label="告警类型">
          <el-select v-model="query.alertType" placeholder="全部" clearable style="width: 140px;">
            <el-option label="黑名单告警" :value="1"/>
            <el-option label="陌生人库告警" :value="2"/>
            <el-option label="非活体告警" :value="3"/>
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="el-icon-search" @click="search">查询</el-button>
          <el-button icon="el-icon-refresh-left" @click="reset">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="records" v-loading="loading" size="small" border stripe>
        <el-table-column prop="alertTime" label="告警时间" width="150"/>
        <el-table-column label="告警类型" width="120" align="center">
          <template slot-scope="scope">
            <el-tag size="mini" :type="personAlertTypeTag(scope.row.alertType)">{{ personAlertTypeText(scope.row.alertType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="抓拍图" width="74" align="center">
          <template slot-scope="scope">
            <el-image
              style="width: 50px; height: 50px; border-radius: 4px;"
              :src="imgUrl(scope.row)"
              :preview-src-list="[imgUrl(scope.row)]"
              fit="cover">
              <div slot="error" class="img-error"><i class="el-icon-picture-outline"></i></div>
            </el-image>
          </template>
        </el-table-column>
        <el-table-column prop="triggerTime" label="抓拍时间" width="150"/>
        <el-table-column prop="personName" label="人员姓名" width="90">
          <template slot-scope="scope">{{ scope.row.personName || '-' }}</template>
        </el-table-column>
        <el-table-column label="相似度/阈值" width="100" align="center">
          <template slot-scope="scope">
            <span v-if="scope.row.similarity !== null && scope.row.similarity !== undefined">{{ scope.row.similarity }} / {{ scope.row.threshold }}</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="活体" width="76" align="center">
          <template slot-scope="scope">
            <el-tag size="mini" :type="aliveTag(scope.row.aliveType)">{{ aliveText(scope.row.aliveType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="命中库" width="130" align="center">
          <template slot-scope="scope">
            <span v-if="scope.row.libName">{{ scope.row.libName }}（{{ scope.row.libType === 1 ? '黑名单' : (scope.row.libType === 2 ? '白名单' : '-') }}）</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="80" align="center">
          <template slot-scope="scope">
            <el-tag size="mini" :type="scope.row.handled === 1 ? 'success' : 'danger'">{{ scope.row.handled === 1 ? '已处理' : '未处理' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="处理备注" min-width="110" show-overflow-tooltip>
          <template slot-scope="scope">{{ scope.row.handleNote || '-' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="90" align="center" fixed="right">
          <template slot-scope="scope">
            <el-button
              type="text"
              size="mini"
              :disabled="scope.row.handled === 1"
              @click="handle(scope.row)">标记已处理</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        style="margin-top: 14px; text-align: right;"
        background
        layout="total, sizes, prev, pager, next, jumper"
        :total="total"
        :current-page="query.pageNum"
        :page-size="query.pageSize"
        :page-sizes="[10, 20, 50]"
        @current-change="onPageChange"
        @size-change="onSizeChange"/>
    </el-card>
  </div>
</template>

<script>
import { getPersonAlerts, getPersonAlertSummary, handlePersonAlert } from '@/api'
import { aliveText, aliveTag, personAlertTypeText, personAlertTypeTag } from '@/utils/dict'

export default {
  name: 'PersonAlerts',
  data () {
    return {
      loading: false,
      summary: { unhandled: 0, blacklist: 0, stranger: 0, nonLive: 0 },
      query: { pageNum: 1, pageSize: 10, handled: '', alertType: '' },
      records: [],
      total: 0
    }
  },
  created () {
    this.loadSummary()
    this.load()
  },
  methods: {
    imgUrl (row) {
      if (row && row.recordId) return '/api/captures/' + row.recordId + '/image'
      return (row && row.snapUrl) || ''
    },
    aliveText, aliveTag, personAlertTypeText, personAlertTypeTag,
    loadSummary () {
      getPersonAlertSummary().then(d => {
        if (d) this.summary = Object.assign({}, this.summary, d)
      }).catch(() => {})
    },
    load () {
      const p = { pageNum: this.query.pageNum, pageSize: this.query.pageSize }
      if (this.query.handled !== '' && this.query.handled !== null && this.query.handled !== undefined) p.handled = this.query.handled
      if (this.query.alertType !== '' && this.query.alertType !== null && this.query.alertType !== undefined) p.alertType = this.query.alertType
      this.loading = true
      getPersonAlerts(p).then(data => {
        this.records = (data && data.records) || []
        this.total = (data && data.total) || 0
        this.loading = false
      }).catch(() => { this.loading = false })
    },
    search () {
      this.query.pageNum = 1
      this.load()
    },
    reset () {
      this.query = { pageNum: 1, pageSize: 10, handled: '', alertType: '' }
      this.load()
    },
    onPageChange (p) {
      this.query.pageNum = p
      this.load()
    },
    onSizeChange (s) {
      this.query.pageSize = s
      this.query.pageNum = 1
      this.load()
    },
    handle (row) {
      this.$prompt('可填写处理备注（选填）', '标记告警已处理', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        inputPlaceholder: '例如：已核实为员工，非黑名单人员'
      }).then(({ value }) => {
        return handlePersonAlert(row.alertId, value || '')
      }).then(() => {
        this.$message.success('已标记为已处理')
        this.loadSummary()
        this.load()
      }).catch(() => {})
    }
  }
}
</script>

<style scoped>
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
  font-size: 28px;
  font-weight: 700;
  line-height: 1.1;
}
.stat-unit {
  font-size: 13px;
  font-weight: 400;
  margin-left: 4px;
  color: #909399;
}
.img-error {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
  color: #c0c4cc;
  font-size: 18px;
}
</style>