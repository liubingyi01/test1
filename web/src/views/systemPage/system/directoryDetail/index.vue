<template>
  <div>
    <!-- 顶部搜索栏 -->
    <div class="w-100 d-flex jc-end ai-center mb-2">
      <el-button size="small" v-permission="'dictCode_add'" @click="addCode" type="primary">新增</el-button>
      <el-button size="small" v-permission="'dictCode_back'" @click="back" type="primary">返回</el-button>
    </div>
  
    <!-- 表格展示数据 -->
    <bw-table :cols="tableList" ref="table" :pageSize="15" url="/sys/dictcode/load.do" :where="where" :height="mainHeight - 110">
      <template #btns="val">
        <el-button size="small" type="text" v-permission="'dictCode_edit'" @click="editCode(val)">编辑</el-button>
        <el-button size="small" type="text" v-permission="'dictCode_delete'" @click="deleteCode(val)">删除</el-button>
      </template>
    </bw-table>

    <bw-popup :show.sync="show" :title="title" :model.sync="popupForm" :showBtn="true" @confirm="save">
      <bw-form :cols="session" :model.sync="popupForm"  ref="formlist"></bw-form>
    </bw-popup>
  </div>
</template>

<script>
import { dictcodeSave, dictcodeDel, dictcodeUpdate,} from '@/api/systemAdmin';
import { session, tableList, } from "./custom"
import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  props:{
    id:{
      type: String
    }
  },
  data(){
    return {
      session, tableList,
      where:{
        dictId: this.id
      },
      popupForm : {
      priority: '',
      },
      show : false,
      title : '新建',
      model : {},
    }
  },
  methods:{
    addCode() {
    // 新增字典
    this.$set(this.session[0], 'disabled', false);
    this.$set(this.session[1], 'disabled', false);
    this.title = '新增';
    this.show = true;
    },

    back() {
      // 返回事件
      this.$router.back();
    },

    save() {
      // 保存事件和编辑保存事件
      (this.$refs).formlist.verify().then(() => {
        if (this.popupForm.id) { // 编辑事件
          dictcodeUpdate(this.popupForm).then((res) => {
            this.$message.success(res.msg);
            this.$refs.table.init(true)
            this.show = false;
          });
        } else {
          const model = { dictId: this.id };
          Object.assign(model, this.popupForm);
          dictcodeSave(model).then((res) => { // 保存事件
            this.$message.success(res.msg);
            this.$refs.table.init(true)
            this.show = false;
          }).catch(() => {});
        }
      }).catch(() => {});
    },

    deleteCode(val) {
      // 删除事件
      this.$confirm('是否确认删除当前项?', "提示信息").then(() => {
        dictcodeDel({ id: val.data.id }).then((res) => {
          this.$message.success(res.msg);
          this.$refs.table.init(true)
        }).catch(() => {});
      }).catch(() => {});
    },

    editCode(val) {
      // 编辑事件
      this.$set(this.session[0], 'disabled', true);
      this.$set(this.session[1], 'disabled', true);
      this.popupForm = { ...val.data };
      //  this.popupForm.priority = `${this.popupForm.priority}`;
      this.title = '编辑';
      this.show = true;
    },

    loadDict(val) {
      // 查看字典数据
      this.$router.push(`/security/dictManage/${val.data.id}`);
    },
  },
  
  mounted(){
    this.$refs.table.init()
  }
}
</script>
