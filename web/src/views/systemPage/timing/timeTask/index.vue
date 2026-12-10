<template>
  <!-- 定时任务 -->
  <div class="scrollResponseContent">
    <!-- 搜索栏 -->
    <bw-search :cols="searchList" :model="model" @search="search">
      <template #btns>
        <el-button size="small" v-permission="'quartz_reinit'" @click="initData" type="primary">初始化</el-button>
        <el-button size="small" v-permission="'quartz_add'" @click="taskAdd" type="primary">新建</el-button>
      </template>
    </bw-search>
    <!-- 表格数据 -->

    <div class="content">
      <bw-table :cols="tableList" ref="table" :pageSize="15" url="/sys/quartzJob/load.do" :where="where" height="100%">
        <template #btns="val">
          <el-button size="small" type="text" v-permission="'quartz_resume'" @click="taskResume(val)">恢复</el-button>
          <el-button size="small" type="text" v-permission="'quartz_run'" @click="taskExecuteone(val)">执行</el-button>
          <el-button size="small" type="text" v-permission="'quartz_pause'" @click="taskPause(val)">暂停</el-button>
          <el-button size="small" type="text" v-permission="'quartz_edit'" @click="taskEdit(val)">编辑</el-button>
          <el-button size="small" type="text" v-permission="'quartz_del'" @click="taskDelete(val)">删除</el-button>
          <el-button size="small" type="text" v-permission="'quartz_log'" @click="taskLog(val)">日志</el-button>
        </template>
      </bw-table>
    </div>

    <bw-popup :show.sync="show" :title="popTitle" :width="60" :model.sync="popModel" :showBtn="true" @confirm="save">
      <bw-form :cols="formlist" :model.sync="popModel" :selectUpdate="selectUpdate" ref="formlist"></bw-form>
    </bw-popup>
  </div>
</template>

<script>
import { quartzJobreInit, quartzJobAdd, quartzJobSave, quartzJobEdit, quartzJobUpdate, resume, run, pause, deleteLog,} from '@/api/timing';
import { searchList, tableList} from "./custom"
import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  data(){
    return{
      searchList, tableList,
      model : {}, // 存放搜索字段
      where:{},
      fdName : '',
      count : 0,
      popTitle:'创建任务',
      selectUpdate : {},
      show : false,
      popModel : {},
      formlist : [],
      tableData : [],
    }
  },
  methods:{
    search(val) { // 搜索事件
      this.fdName = val.name;
      this.where = val;
      this.$refs.table.init()
    },

    initData() { // 初始化事件
      this.$confirm('是否要初始化？', "提示信息").then(() => {
        quartzJobreInit({}).then((res) => {
          this.$message.success(res.msg);
          this.$refs.table.init()
        });
      }).catch(() => {});
    },

    taskAdd() {
      // 新建事件
      this.formlist = [
        {
          label: '任务名称', prop: 'fdName', type: 'text', width: 45, required: true,
        },
        {
          label: '分类', prop: 'fdGroup', type: 'select', width: 45,
        },
        {
          label: '计划执行错误策略', prop: 'fdMisfirePolicy', type: 'select', width: 45, required: true,
        },
        {
          label: '是否并发执行', prop: 'fdConcurrent', type: 'select', width: 45, required: true,
        },
        {
          label: '状态', prop: 'fdState', type: 'select', width: 45, required: true,
        },
        {
          label: '任务模型', prop: 'fdPattern', type: 'select', width: 45, required: true,
        },
        {
          label: 'BEAN名称', prop: 'fdBean', type: 'text', width: 45, required: true,
        },
        {
          label: 'CRON表达式', prop: 'fdCron', type: 'text', width: 45, required: true,
        },
        {
          label: '请求url', prop: 'fdUrl', type: 'text', width: 45, required: true,
        },
        {
          label: 'Url参数', prop: 'fdUrlParam', type: 'text', width: 45, required: true,
        },
      ];
      this.popTitle = '创建任务';
      this.show = true;
      // 获取下拉勾选的默认参数和选项
      quartzJobAdd({}).then((res) => {
        if (res.data) {
          res.data.dicItems.forEach((v) => {
            this.$set(this.selectUpdate, v.name, v.values);
          });
        }
      });
    },

    save() { // 保存事件
      (this.$refs).formlist.verify().then(() => {
        if (this.popModel.id) { // 编辑事件
          quartzJobUpdate({
            fdConcurrent: this.popModel.fdConcurrent,
            fdCron: this.popModel.fdCron,
            fdGroup: this.popModel.fdGroup,
            fdMethod: this.popModel.fdMethod,
            fdMisfirePolicy: this.popModel.fdMisfirePolicy,
            fdName: this.popModel.fdName,
            fdPattern: this.popModel.fdPattern,
            fdRefBean: this.popModel.fdRefBean,
            fdState: this.popModel.fdState,
            fdUrl: this.popModel.fdUrl,
            fdUrlParam: this.popModel.fdUrlParam,
            id: this.popModel.id,
          }).then((res) => {
            this.$message.success(res.msg);
            this.show = false;
            this.$refs.table.init()
          });
        } else { // 新增事件
          quartzJobSave(this.popModel).then((res) => {
            this.$message.success(res.msg);
            this.show = false;
            this.$refs.table.init()
          });
        }
      });
    },

    taskResume(val) {
      // 恢复事件
      this.$confirm('您确定要恢复吗？', "提示信息").then(() => {
        resume({ id: val.data.id }).then((res) => {
          this.$message.success(res.msg);
          this.$refs.table.init(true)
        });
      }).catch(() => {});
    },

    taskExecuteone(val) {
      // 执行事件
      this.$confirm('您确定要执行吗？', "提示信息").then(() => {
        run({ id: val.data.id }).then((res) => { this.$message.success(res.msg); this.$refs.table.init(true); });
      }).catch(() => {});
    },

    taskPause(val) {
      // 暂停事件
      this.$confirm('您确定要暂停吗？', "提示信息").then(() => {
        pause({ id: val.data.id }).then((res) => { this.$message.success(res.msg); this.$refs.table.init(true); });
      }).catch(() => {});
    },

    taskDelete(val) {
      // 删除事件
      this.$confirm('您确定要删除吗（手动配置任务删除后不可恢复）', "提示信息").then(() => {
        deleteLog({ id: val.data.id }).then((res) => { this.$message.success(res.msg); this.$refs.table.init(true); });
      }).catch(() => {});
    },

    taskEdit(val) {
      // 编辑事件
      this.selectUpdate = {};
      this.formlist = [
        {
          label: '任务名称', prop: 'fdName', type: 'text', width: 45, required: true,
        },
        {
          label: '分类', prop: 'fdGroup', type: 'select', width: 45,
        },
        {
          label: '计划执行错误策略', prop: 'fdMisfirePolicy', type: 'select', width: 45, required: true,
        },
        {
          label: '是否并发执行', prop: 'fdConcurrent', type: 'select', width: 45, required: true,
        },
        {
          label: '状态', prop: 'fdState', type: 'select', width: 45, required: true,
        },
        {
          label: 'CRON表达式', prop: 'fdCron', type: 'text', width: 45, required: true,
        },
      ];
      this.popTitle = '编辑任务';
      this.show = true;
      quartzJobEdit({ id: val.data.id }).then((res) => {
        if (res.data) {
          this.$nextTick(() => {
            res.data.dicItems.forEach((v) => {
              this.$set(this.selectUpdate, v.name, v.values);
            });
            this.popModel = { ...res.data.item, ...val.data };
          });
        } else { this.selectUpdate = {}; this.popModel = {}; }
      });
    },

    taskLog(val) {
      // 日志事件
      this.$router.push(`/security/taskLog/${val.data.id}`);
    },
    
  },
  mounted(){
    this.$refs.table.init()
  }
}
</script>

<style lang="scss" scoped>
.content {
  width: 100%;
  height: calc(100% - 50px);
}
</style>