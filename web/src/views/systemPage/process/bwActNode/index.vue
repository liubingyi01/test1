<template>
  <div class="part">
    <!-- 搜索栏 -->
    <bw-search :cols="searchList" :selectUpdate="selectUpdates" :model="model" @search="search">
      <template #btns>
        <el-button size="small" v-permission="'bwActNode_initNode'" @click="bwActNode_initNode" type="primary">初始化节点</el-button>
        <el-button size="small" v-permission="'bwActNode_delBatch'" @click="bwActNode_delBatch" type="primary">删除</el-button>
        <el-button type="primary" size="small" @click="$router.back()">返回</el-button>
      </template>
    </bw-search>
    <!-- 表格内容展示栏目 -->

    <bw-table :cols="tableList" ref="table" :pageSize="15" url="/sys/flowable/bwActNode/load.do" :where="where" :height="mainHeight - 110" @select="select">
      <template #btns="val">
        <el-button size="small" type="text" v-permission="'bwActNode_auth'" @click="auth(val)">授权</el-button>
        <el-button size="small" type="text" v-permission="'bwActNode_del'" @click="bwActNode_del(val)">删除</el-button>
      </template>
    </bw-table>

    <!-- 新增角色的弹窗 -->
    <bw-popup :show.sync="show" :title="nowTitle" :width="60" :model.sync="addModel" :showBtn="true" @confirm="save">
      <bw-form :cols="formlist" :model.sync="addModel" :selectUpdate="uploadSelect" ref="formlist"></bw-form>
    </bw-popup>

    <bw-popup :show.sync="admin" title="节点资源" :width="50" :model.sync="addModel" class="popup">
      <template #customize>
        <div class="line mb-12">
          <span>节点名称:</span>
          <el-tooltip class="item" effect="dark" :open-delay="500" :content="editName" placement="top-start">
            <div style="width:300px;overflow: hidden;text-overflow: ellipsis;white-space: nowrap;">{{editName}}</div>
          </el-tooltip>
          <div class="rightBtns">
            <el-button @click="nowSave" type="primary" size="mini">立即绑定</el-button>
            <el-button size="mini" @click="admin = false">取消</el-button>
          </div>
        </div>
        <div class="line active">
          <span style="width:70px;">资源列表</span>
          <div style="margin-left:10px;width:calc(100% - 70px);height: 400px;overflow: auto;">
            <el-tree ref="tree" :default-expand-all="true" :data="adminData" show-checkbox node-key="id" :default-checked-keys="active" :props="defaultProps"></el-tree>
          </div>
        </div>
      </template>
    </bw-popup>
  </div>
</template>
<script>
import { getParamsIds } from '@/utils/auth';
import { searchList, tableList, editList, addList,} from './custom';

export default  {
  data(){
    return{
      searchList : searchList,
      tableList : tableList,
      editList : editList,
      searchModel : {
        org: '',
        roleName: '',
      },
      fileShow : false,
      fileId : '', // 上传文件id
      nowTitle : '新增角色',
      admin : false, // 控制权限弹窗的显示和隐藏
      adminData : [], // 存放权限列表tree结构
      selectUpdates : {
        orgName: '',
      },
      defaultProps : {
        // 权限树的配置项
        children: 'nodes',
        label: 'name',
      },
      nameTitle : '', // 弹窗展示的身份名称
      active : [], // 存放当前用户所拥有的权限节点id
      dela : [], // 将树表扁平化为一维数组（排除父类目录）
      delaAll : [], // 树表的全部数据（一维数组）
      nowList : [], // 存放目录
      nowActiveId : '', // 当前授权的用户id
      finallyItem : [], // 最终筛选出来的数据
      selectData : [],
      nowData : {},
      uploadSelect : {
        // 需要异步更新的内容和字段
        status: '',
        org: '',
      },
      show : false,
      addModel : {},
      count : 0,
      model : {},
      selectIds:[],
      where:{},
      formlist : [],
    }
  },
  
  watch:{ // 弹窗关闭 清空所有依赖数据
    admin:{
      handler(n){
        if (!n) {
          this.active = [];
          this.dela = [];
          this.delaAll = [];
          this.nowList = [];
          this.nowActiveId = '';
          this.finallyItem = [];
        }
      }
    },
    show:{
      handler(n){
        if (!n) {
          this.addModel = {};
        }
      }
    }
  },

  methods:{
    search(val) {
      // 搜索事件
      this.searchModel.roleName = val.name;
      this.searchModel.org = val.orgName;
      this.where = val;
      this.where = { ...this.model, flowCode: this.$route.query.flowCode } 
      this.$refs.table.init();
    },
    select(val){
      this.selectIds = val;
    },
    save(val) {
      // 弹窗保存事件
      (this.$refs).formlist
        .verify()
        .then(() => {
          if (val.data.id) {
            // 编辑事件
            delete val.data.menuDes;
            this.$Post('/sys/flowable/bwActNode/update.do', val.data).then((res) => {
              this.$message.success(res.msg);
              this.$refs.table.init();
            });
          } else {
            // 新增事件
            this.$Post('/sys/flowable/bwActNode/save.do', val.data).then((res) => {
              this.$message.success(res.msg);
              this.$refs.table.init();
            });
          }
          this.show = false;
        })
        .catch(() => {
          console.log('未发送请求');
        });
    },

    delayering(data) {
      // 扁平化数据(排除所有的父级目录，因为不能默认全部选中)
      if (!Array.isArray(data)) {
        return;
      }
      data.forEach((v) => {
        if (v.nodes && v.nodes.length > 0) {
          this.delayering(v.nodes);
        } else {
          this.dela.push(v);
        }
      });
    },

    delayerAll(data) {
      // 拿到所有的目录，包括父级目录，因为要来做查询
      if (!Array.isArray(data)) {
        return;
      }
      data.forEach((v) => {
        this.delaAll.push(v);
        if (v.nodes && v.nodes.length > 0) {
          this.delayerAll(v.nodes);
        }
      });
    },

    filterAdmin() {
      // 筛选出当前用户拥有的权限节点
      this.dela.forEach((v) => {
        if (v.checked) {
          this.active.push(v.id);
        }
      });
    },

    filterBack(val) {
      // 筛选出符合后端的值
      val.forEach((v) => {
        const model = [];
        const active = this.delaAll.find((j) => j.id == v);
        if (active) {
          model.push(active);
          active && active.parentId && this.filterBack([active.parentId]);
        } else {
          v != '0' && model.push(v);
        }
        model.reverse();
        this.nowList.push(...model);
      });
    },

    cutting(val) {
      // 对数据进行去重切割（拿到最终数据）
      const object = {};
      const objres = val.reduce((item, next) => {
        object[next.id] ? '' : (object[next.id] = true && item.push(next));
        return item;
      }, []);
      this.finallyItem = getParamsIds(objres);
    },

    auth(val) {
      // 授权事件
      this.editName = val.data.nodeName.toString();
      this.nowActiveId = val.data.id;
      this.admin = true;

      this.$Post('/sys/flowable/bwActNode/menuBtn.do', { id: val.data.id }).then((res) => {
        if (res.code == '0') {
          this.nameTitle = res.data.flow.nodeName;
          this.adminData = res.data.resourceMenuTree;
          this.delayering(res.data.resourceMenuTree);
          this.delayerAll(res.data.resourceMenuTree);
          this.filterAdmin();
        }
      });
    },

    formatItem(val) {
      const c = [];
      val.forEach((v) => {
        const ac = v.split('|');
        c.push(ac.join(','));
      });
      return c;
    },

    nowSave() {
      // 立即绑定事件(提交)
      const selectNode = (this.$refs).tree.getCheckedKeys();
      // 格式化成为符合后端的参数
      this.nowList = [];
      this.filterBack(selectNode);
      this.cutting(this.nowList);

      this.$Post('/sys/flowable/bwActNode/bind.do', { id: this.nowActiveId, menuIds: this.formatItem(this.finallyItem) }).then((res) => {
        this.$message.success(res.msg);
        this.$refs.table.init(true);
        this.admin = false;
      });
    },

    bwActNode_add() {
      this.nowTitle = '新增角色';
      this.formlist = addList;
      // 新增事件
      this.show = true;
      this.addModel = { ...this.nowData };
      this.$nextTick(() => {
        // 因为在弹窗中嵌套了组件，需要获取下一次更新后的dom结构
        this.uploadSelect.status = this.selectData[0].values;
        this.uploadSelect.org = this.selectData[1].values;
      });
    },

    bwActNode_edit(val) {
      this.nowTitle = '节点信息编辑';
      this.formlist = editList;
      // 编辑事件
      this.show = true;
      this.$nextTick(() => {
        // 因为在弹窗中嵌套了组件，需要获取下一次更新后的dom结构
        this.uploadSelect.status = this.selectData[0].values;
        this.uploadSelect.org = this.selectData[1].values;
      });
      this.addModel = { ...val.data };
    },

    bwActNode_initNode(val) {
      this.$Post('/sys/flowable/bwActNode/initnode.do', { id: this.$route.query.id }).then((res) => {
        this.$message.success(res.msg);
        this.$refs.table.init();
      });
    },

    // 顶部批量删除事件
    bwActNode_delBatch() {
      if (this.selectIds.length == 0) { return this.$message.error('请先选择一条数据'); }
      this.$confirm('所选项目及相关信息将被删除，删除后无法恢复，是否继续？', '提示信息').then(() => {
        this.$Post('/sys/flowable/bwActNode/deleteBatch.do', { ids: this.selectIds }).then((res) => {
          if (res.code == '0') {
            this.$refs.table.init(true);
          }
        });
      });
    },

    // 表格内删除事件
    bwActNode_del(row) {
      this.$confirm('所选项目及相关信息将被删除，删除后无法恢复，是否继续？', '提示信息').then(() => {
        this.$Post('/sys/flowable/bwActNode/delete.do', { id: row.data.id }).then((res) => {
          if (res.code == '0') {
            this.$message.success(res.msg);
            this.$refs.table.init(true);
          }
        });
      });
    },
  },

  mounted(){
    this.where = { ...this.model, flowCode: this.$route.query.flowCode }
    this.$refs.table.init()
  }
}
</script>

<style lang="scss" scoped>
.active {
  width: 100%;
  height: 400px;
  overflow: auto;
}
.line {
  width: 100%;
  display: flex;
  align-items: center;
  .rightBtns {
    flex: 1;
    display: flex;
    align-items: center;
    justify-content: flex-end;
  }
}
.part {
  width: 100%;
  .title {
    width: 100%;
    display: flex;
    justify-content: space-between;
    align-items: center;
  }
}
</style>
