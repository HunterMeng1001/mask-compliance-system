<template>
  <div>
    <!-- 汇总卡片 -->
    <el-row :gutter="16">
      <el-col :span="8">
        <div class="stat-card" style="border-left-color: #F56C6C;">
          <div class="stat-label">未处理口罩告警</div>
          <div class="stat-value" style="color: #F56C6C;">{{ summary.unhandled }}<span class="stat-unit">条</span></div>
        </div>
      </el-col>
      <el-col :span="8">
        <div class="stat-card" style="border-left-color: #E6A23C;">
          <div class="stat-label">未处理 · 露鼻</div>
          <div class="stat-value" style="color: #E6A23C;">{{ summary.nose }}<span class="stat-unit">条</span></div>
        </div>
      </el-col>
      <el-col :span="8">
        <div class="stat-card" style="border-left-color: #F56C6C;">
          <div class="stat-label">未处理 · 未佩戴</div>
          <div class="stat-value" style="color: #F56C6C;">{{ summary.none }}<span class="stat-unit">条</span></div>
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
        <el-form-item label="告警等级">
          <el-select v-model="query.maskLevel" placeholder="全部" clearable style="width: 120px;">
            <el-option label="露鼻" :value="1"/>
            <el-option label="未佩戴" :value="2"/>
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="el-icon-search" @click="search">查询</el-button>
          <el-button icon="el-icon-refresh-left" @click="reset">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="records" v-loading="loading" size="small" border stripe>
        <el-table-column prop="alertTime" label="告警时间" width="150"/>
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
        <el-table-column label="口罩等级" width="96" align="center">
          <template slot-scope="scope">
            <el-tag size="mini" :type="maskLevelTag(scope.row.maskLevel)">{{ maskLevelText(scope.row.maskLevel) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="suggestion" label="提示文案" min-width="200" show-overflow-tooltip/>
        <el-table-column label="状态" width="80" align="center">
          <template slot-scope="scope">
            <el-tag size="mini" :type="scope.row.handled === 1 ? 'success' : 'danger'">{{ scope.row.handled === 1 ? '已处理' : '未处理' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="handleTime" label="处理时间" width="150">
          <template slot-scope="scope">{{ scope.row.handleTime || '-' }}</template>
        </el-table-column>
        <el-table-column prop="handleNote" label="处理备注" min-width="120" show-overflow-tooltip>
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
import { getMaskAlerts, getMaskAlertSummary, handleMaskAlert } from '@/api'
import { maskLevelText, maskLevelTag } from '@/utils/dict'

export default {
  name: 'MaskAlerts',
  data () {
    return {
      loading: false,
      summary: { unhandled: 0, nose: 0, none: 0 },
      query: { pageNum: 1, pageSize: 10, handled: '', maskLevel: '' },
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
    maskLevelText, maskLevelTag,
    loadSummary () {
      getMaskAlertSummary().then(d => {
        if (d) this.summary = Object.assign({}, this.summary, d)
      }).catch(() => {})
    },
    load () {
      const p = { pageNum: this.query.pageNum, pageSize: this.query.pageSize }
      if (this.query.handled !== '' && this.query.handled !== null && this.query.handled !== undefined) p.handled = this.query.handled
      if (this.query.maskLevel !== '' && this.query.maskLevel !== null && this.query.maskLevel !== undefined) p.maskLevel = this.query.maskLevel
      this.loading = true
      getMaskAlerts(p).then(data => {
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
      this.query = { pageNum: 1, pageSize: 10, handled: '', maskLevel: '' }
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
        inputPlaceholder: '例如：已现场提醒当事人'
      }).then(({ value }) => {
        return handleMaskAlert(row.alertId, value || '')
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