<template>
  <div>
    <!-- 筛选条件 -->
    <el-card shadow="never" class="filter-card">
      <el-form :inline="true" size="small" @submit.native.prevent>
        <el-form-item label="口罩状态">
          <el-select v-model="query.maskLevel" placeholder="全部" clearable style="width: 120px;">
            <el-option label="规范佩戴" :value="0"/>
            <el-option label="露鼻" :value="1"/>
            <el-option label="未佩戴" :value="2"/>
          </el-select>
        </el-form-item>
        <el-form-item label="身份识别">
          <el-select v-model="query.identityType" placeholder="全部" clearable style="width: 130px;">
            <el-option label="陌生人" :value="0"/>
            <el-option label="白名单命中" :value="1"/>
            <el-option label="黑名单告警" :value="2"/>
          </el-select>
        </el-form-item>
        <el-form-item label="活体检测">
          <el-select v-model="query.aliveType" placeholder="全部" clearable style="width: 110px;">
            <el-option label="活体" :value="2"/>
            <el-option label="非活体" :value="1"/>
          </el-select>
        </el-form-item>
        <el-form-item label="人员姓名">
          <el-input v-model="query.personName" placeholder="如 hunter" clearable style="width: 130px;"/>
        </el-form-item>
        <el-form-item label="抓拍时间">
          <el-date-picker
            v-model="timeRange"
            type="datetimerange"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            value-format="yyyy-MM-dd HH:mm:ss"
            style="width: 340px;"/>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="el-icon-search" @click="search">查询</el-button>
          <el-button icon="el-icon-refresh-left" @click="reset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 表格 -->
    <el-card shadow="never" style="margin-top: 16px;">
      <el-table :data="records" v-loading="loading" size="small" border stripe style="width: 100%;">
        <el-table-column prop="triggerTime" label="抓拍时间" width="150"/>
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
        <el-table-column label="口罩状态" width="96" align="center">
          <template slot-scope="scope">
            <el-tag size="mini" :type="maskLevelTag(scope.row.maskLevel)">{{ maskLevelText(scope.row.maskLevel) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="身份识别" width="120" align="center">
          <template slot-scope="scope">
            <el-tag size="mini" :type="identityTag(scope.row.identityType)" v-if="scope.row.identityType !== null && scope.row.identityType !== undefined">{{ identityText(scope.row.identityType) }}</el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="personName" label="人员姓名" width="90" show-overflow-tooltip/>
        <el-table-column label="相似度/阈值" width="100" align="center">
          <template slot-scope="scope">
            <span v-if="scope.row.similarity !== null && scope.row.similarity !== undefined">{{ scope.row.similarity }} / {{ scope.row.threshold }}</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="活体" width="76" align="center">
          <template slot-scope="scope">
            <el-tag size="mini" :type="aliveTag(scope.row.aliveType)" v-if="scope.row.aliveType">{{ aliveText(scope.row.aliveType) }}</el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="性别" width="60" align="center">
          <template slot-scope="scope">{{ genderText(scope.row.genderCode) }}</template>
        </el-table-column>
        <el-table-column label="年龄组" width="70" align="center">
          <template slot-scope="scope">{{ ageText(scope.row.ageGroup) }}</template>
        </el-table-column>
        <el-table-column label="帽型" width="90" align="center">
          <template slot-scope="scope">{{ capStyleText(scope.row.capStyle) }}</template>
        </el-table-column>
        <el-table-column label="来源" width="86" align="center">
          <template slot-scope="scope">
            <el-tag size="mini" type="info">{{ sourceText(scope.row.source) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="70" align="center" fixed="right">
          <template slot-scope="scope">
            <el-button type="text" size="mini" @click="openDetail(scope.row)">详情</el-button>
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

    <!-- 抓拍详情 -->
    <el-dialog title="抓拍详情" :visible.sync="detailVisible" width="780px" top="6vh">
      <div class="detail-wrap">
        <div class="detail-img">
          <el-image :src="detailImg" :preview-src-list="[detailImg]" fit="contain" style="width: 240px; height: 240px;">
            <div slot="error" class="img-error big"><i class="el-icon-picture-outline"></i><div>图片加载失败</div></div>
          </el-image>
        </div>
        <el-descriptions :column="2" size="small" border class="detail-desc">
          <el-descriptions-item label="记录ID">{{ detail.recordId }}</el-descriptions-item>
          <el-descriptions-item label="抓拍ID">{{ detail.snapId }}</el-descriptions-item>
          <el-descriptions-item label="抓拍时间">{{ detail.triggerTime }}</el-descriptions-item>
          <el-descriptions-item label="通道">{{ detail.channel }}（{{ detail.cameraName }}）</el-descriptions-item>
          <el-descriptions-item label="口罩状态">
            <el-tag size="mini" :type="maskLevelTag(detail.maskLevel)">{{ maskLevelText(detail.maskLevel) }}</el-tag>
            <span style="margin-left: 6px; color: #909399;">{{ detail.suggestion }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="口罩原始枚举">{{ detail.respirator || '-' }}</el-descriptions-item>
          <el-descriptions-item label="身份识别">{{ identityText(detail.identityType) }}</el-descriptions-item>
          <el-descriptions-item label="人员姓名">{{ detail.personName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="相似度 / 阈值">{{ detail.similarity != null ? detail.similarity + ' / ' + detail.threshold : '-' }}</el-descriptions-item>
          <el-descriptions-item label="命中库">{{ detail.libName || '-' }}（{{ detail.libType === 1 ? '黑名单' : (detail.libType === 2 ? '白名单' : '-') }}）</el-descriptions-item>
          <el-descriptions-item label="活体">{{ aliveText(detail.aliveType) }}</el-descriptions-item>
          <el-descriptions-item label="告警类型">{{ alarmText(detail.alarmType) }}</el-descriptions-item>
          <el-descriptions-item label="性别 / 年龄组">{{ genderText(detail.genderCode) }} / {{ ageText(detail.ageGroup) }}</el-descriptions-item>
          <el-descriptions-item label="帽型">{{ capStyleText(detail.capStyle) }}</el-descriptions-item>
          <el-descriptions-item label="上装颜色">{{ detail.coatColor || '-' }}</el-descriptions-item>
          <el-descriptions-item label="数据来源">{{ sourceText(detail.source) }}</el-descriptions-item>
        </el-descriptions>
      </div>
      <div class="raw-title">原始报文 raw_json</div>
      <pre class="raw-json">{{ prettyRaw || '（无原始报文）' }}</pre>
    </el-dialog>
  </div>
</template>

<script>
import { getCaptures, getCaptureDetail } from '@/api'
import {
  maskLevelText, maskLevelTag, identityText, identityTag, aliveText, aliveTag,
  alarmText, capStyleText, genderText, ageText, sourceText
} from '@/utils/dict'

export default {
  name: 'Captures',
  data () {
    return {
      loading: false,
      query: {
        pageNum: 1,
        pageSize: 10,
        maskLevel: '',
        identityType: '',
        aliveType: '',
        personName: ''
      },
      timeRange: [],
      records: [],
      total: 0,
      detailVisible: false,
      detail: {},
      prettyRaw: ''
    }
  },
  created () {
    this.load()
  },
  computed: {
    // 详情大图：走后端图片接口（优先本地 uploads，本地没有才跳盒子）
    detailImg () {
      const d = this.detail || {}
      return d.recordId ? ('/api/captures/' + d.recordId + '/image') : (d.snapUrl || '')
    }
  },
  methods: {
    imgUrl (row) {
      if (row && row.recordId) return '/api/captures/' + row.recordId + '/image'
      return (row && row.snapUrl) || ''
    },
    maskLevelText, maskLevelTag, identityText, identityTag, aliveText, aliveTag,
    alarmText, capStyleText, genderText, ageText, sourceText,
    load () {
      const p = {
        pageNum: this.query.pageNum,
        pageSize: this.query.pageSize
      }
      if (this.query.maskLevel !== '' && this.query.maskLevel !== null && this.query.maskLevel !== undefined) p.maskLevel = this.query.maskLevel
      if (this.query.identityType !== '' && this.query.identityType !== null && this.query.identityType !== undefined) p.identityType = this.query.identityType
      if (this.query.aliveType !== '' && this.query.aliveType !== null && this.query.aliveType !== undefined) p.aliveType = this.query.aliveType
      if (this.query.personName) p.personName = this.query.personName
      if (this.timeRange && this.timeRange.length === 2) {
        p.startTime = this.timeRange[0]
        p.endTime = this.timeRange[1]
      }
      this.loading = true
      getCaptures(p).then(data => {
        this.records = (data && data.records) || []
        this.total = (data && data.total) || 0
        this.loading = false
      }).catch(() => {
        this.loading = false
      })
    },
    search () {
      this.query.pageNum = 1
      this.load()
    },
    reset () {
      this.query = { pageNum: 1, pageSize: 10, maskLevel: '', identityType: '', aliveType: '', personName: '' }
      this.timeRange = []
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
    openDetail (row) {
      getCaptureDetail(row.recordId).then(d => {
        this.detail = Object.assign({}, row, d || {})
        let raw = (d && d.rawJson) || ''
        try {
          this.prettyRaw = raw ? JSON.stringify(JSON.parse(raw), null, 2) : ''
        } catch (e) {
          this.prettyRaw = raw
        }
        this.detailVisible = true
      }).catch(() => {})
    }
  }
}
</script>

<style scoped>
.filter-card >>> .el-card__body {
  padding-bottom: 2px;
}
.img-error {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
  color: #c0c4cc;
  font-size: 18px;
}
.img-error.big {
  font-size: 30px;
}
.img-error.big div {
  margin-top: 8px;
  font-size: 12px;
}
.detail-wrap {
  display: flex;
}
.detail-img {
  margin-right: 16px;
  flex-shrink: 0;
}
.detail-desc {
  flex: 1;
}
.raw-title {
  margin: 14px 0 6px;
  font-size: 13px;
  font-weight: 600;
  color: #606266;
}
.raw-json {
  margin: 0;
  padding: 10px 12px;
  background: #1e1e1e;
  color: #d4d4d4;
  border-radius: 4px;
  max-height: 260px;
  overflow: auto;
  font-size: 12px;
  line-height: 1.5;
  white-space: pre-wrap;
  word-break: break-all;
}
</style>