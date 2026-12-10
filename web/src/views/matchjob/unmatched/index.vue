<template>
  <!-- 未匹配条目清单页（设计 03 §6.1 场景 2「详情页（独立页面，可筛选）」） -->
  <div class="matchjob-unmatched">
    <bw-search
      :cols="unmatchedSearchCols"
      :model="searchModel"
      :selectUpdate="selectUpdate"
      @search="doSearch"
    >
      <template #btns>
        <el-button size="small" @click="doReset">重置</el-button>
      </template>
    </bw-search>

    <bw-table
      ref="table"
      :cols="unmatchedTableCols"
      :data="viewList"
      :paging="false"
    >
      <!-- 缺失值统一显示「—」（设计 §6.2 备注） -->
      <template #sourceType="val">
        <span>{{ sourceTypeText(val.data.sourceType) }}</span>
      </template>
      <template #sourceCode="val">
        <span>{{ val.data.sourceCode || '—' }}</span>
      </template>
      <template #sourceName="val">
        <span>{{ val.data.sourceName || '—' }}</span>
      </template>
      <!-- 未匹配原因是需求文案，原样透出不做二次加工（设计 §5.2.4） -->
      <template #unmatchReason="val">
        <span>{{ val.data.unmatchReason || '—' }}</span>
      </template>
    </bw-table>
  </div>
</template>

<script>
import {
  unmatchedSearchCols,
  unmatchedTableCols,
  SOURCE_TYPE_TEXT
} from './custom';
import { initSwJobMatchIndex, loadUnmatched } from '@/api/matchjob';

export default {
  name: 'MatchJobUnmatched',
  data() {
    return {
      // 工程 ID：优先取路由 query（从结果页跳转带入），其次取本地存储
      projectId: '',
      unmatchedSearchCols,
      unmatchedTableCols,
      searchModel: {},
      selectUpdate: {},
      // 全量清单（服务端不分页，前端按筛选条件本地过滤后渲染）
      allList: [],
      // 当前展示列表
      viewList: [],
      sourceTypeTextMap: SOURCE_TYPE_TEXT
    };
  },
  mounted() {
    // 结果页通过 query 传 projectId；直接菜单进入时可能为空
    this.projectId = this.$route.query.projectId || '';
    this.initOptions();
    this.loadAll();
  },
  methods: {
    /**
     * 初始化页面下拉数据源（设计 §6.3 数据源绑定契约）。
     *
     * 四处一致性：dicItems[].name = 'sourceType' 必须等于字段 prop 与
     * selectUpdate['sourceType'] 的键。
     * @returns {Promise<void>}
     */
    async initOptions() {
      try {
        const res = await initSwJobMatchIndex({});
        const dicItems = (res && res.data && res.data.dicItems) || [];
        const update = {};
        dicItems.forEach((item) => {
          update[item.name] = item.values;
        });
        this.selectUpdate = update;
      } catch (e) {
        // 字典失效不阻断列表查询，仅下拉为空
      }
    },

    /**
     * 加载该工程的全部未匹配条目（设计 §5.2.4）。
     *
     * 后端接口不分页，返回完整清单；本页按搜索条件在前端过滤，
     * 因为未匹配清单的量级远小于全量匹配结果（只是其中的 UNMATCHED 行）。
     * @returns {Promise<void>}
     */
    async loadAll() {
      if (!this.projectId) {
        this.allList = [];
        this.viewList = [];
        return;
      }
      try {
        const res = await loadUnmatched({ projectId: this.projectId });
        this.allList = (res && res.data) || [];
        this.viewList = this.allList.slice();
      } catch (e) {
        this.allList = [];
        this.viewList = [];
        this.$message.error('未匹配清单加载失败');
      }
    },

    /**
     * 查询事件：按来源类型在本地过滤清单并刷新展示。
     * @param {Object} val 搜索表单值（含 sourceType）
     */
    doSearch(val) {
      const sourceType = (val && val.sourceType) || '';
      if (!sourceType) {
        this.viewList = this.allList.slice();
        return;
      }
      this.viewList = this.allList.filter((row) => row.sourceType === sourceType);
    },

    /**
     * 重置事件：清空筛选并重新加载全量清单（设计 §6.1 按钮 4「查询/重置」）。
     * @returns {Promise<void>}
     */
    async doReset() {
      this.searchModel = {};
      await this.loadAll();
    },

    /**
     * 来源类型编码转中文（字典 SW_MATCH_SOURCE）；未知编码原样返回。
     * @param {String} code 字典值
     * @returns {String}
     */
    sourceTypeText(code) {
      if (!code) {
        return '—';
      }
      return this.sourceTypeTextMap[code] || code;
    }
  }
};
</script>

<style scoped>
.matchjob-unmatched {
  padding: 12px;
}
</style>
