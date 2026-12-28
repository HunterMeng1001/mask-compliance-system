<template>
  <div>
    <el-card shadow="never">
      <div class="toolbar">
        <div class="toolbar-tip">
          规则说明：基于盒子人体抓拍可用的 <b>帽型（cap_style）</b> 与 <b>上装颜色（coat_color）</b> 生成穿搭建议
          （安全帽 / 未戴帽 / 棒球帽 / 渔夫帽·礼帽 × 中性色·彩色·未识别）。
        </div>
        <el-button
          type="primary"
          size="small"
          icon="el-icon-magic-stick"
          :loading="generating"
          @click="generateAll">一键生成建议</el-button>
      </div>
    </el-card>

    <el-card shadow="never" style="margin-top: 16px;">
      <el-table :data="records" v-loading="loading" size="small" border stripe>
        <el-table-column prop="adviceId" label="ID" width="60" align="center"/>
        <el-table-column prop="recordId" label="抓拍ID" width="76" align="center"/>
        <el-table-column prop="triggerTime" label="抓拍时间" width="150"/>
        <el-table-column label="帽型" width="92" align="center">
          <template slot-scope="scope">{{ capStyleText(scope.row.capStyle) }}</template>
        </el-table-column>
        <el-table-column label="上装颜色" width="92" align="center">
          <template slot-scope="scope">{{ colorText(scope.row.coatColor) }}</template>
        </el-table-column>
        <el-table-column label="协调度评分" width="110" align="center">
          <template slot-scope="scope">
            <el-tag size="mini" :type="scoreTag(scope.row.score)">{{ scope.row.score }} 分</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="adviceText" label="穿搭建议" min-width="320" show-overflow-tooltip/>
        <el-table-column label="规则编码" width="190" align="center">
          <template slot-scope="scope">
            <el-tag size="mini" type="info">{{ scope.row.ruleCode || '-' }}</el-tag>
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
import { getOutfitList, generateOutfit } from '@/api'
import { capStyleText } from '@/utils/dict'

export default {
  name: 'Outfit',
  data () {
    return {
      loading: false,
      generating: false,
      query: { pageNum: 1, pageSize: 10 },
      records: [],
      total: 0
    }
  },
  created () {
    this.load()
  },
  methods: {
    capStyleText,
    colorText (v) {
      const map = {
        black: '黑色', white: '白色', gray: '灰色', red: '红色', blue: '蓝色',
        green: '绿色', yellow: '黄色', purple: '紫色', orange: '橙色', pink: '粉色'
      }
      return v ? (map[v] || v) : '-'
    },
    scoreTag (s) {
      if (s >= 85) return 'success'
      if (s >= 70) return 'warning'
      return 'danger'
    },
    load () {
      this.loading = true
      getOutfitList({ pageNum: this.query.pageNum, pageSize: this.query.pageSize }).then(data => {
        this.records = (data && data.records) || []
        this.total = (data && data.total) || 0
        this.loading = false
      }).catch(() => { this.loading = false })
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
    generateAll () {
      this.generating = true
      generateOutfit().then(n => {
        this.$message.success('已为 ' + n + ' 条抓拍生成穿搭建议')
        this.generating = false
        this.query.pageNum = 1
        this.load()
      }).catch(() => { this.generating = false })
    }
  }
}
</script>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.toolbar-tip {
  font-size: 13px;
  color: #606266;
  line-height: 1.8;
  padding-right: 16px;
}
</style>