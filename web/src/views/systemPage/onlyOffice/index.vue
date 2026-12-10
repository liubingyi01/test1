<template>
  <div class="page-preview">
    <div id="iframeEditor"></div>
  </div>
</template>

<script>
const { SG_sm2Decrypt } = require('@/assets/secret/SM.js')
import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  name: "Preview",
  data() {
    return {
      id: this.$route.query.id,
      updateEnable: this.$route.query.updateEnable,
      vali: this.$route.query.vali,
      dataGainEnable:this.$route.query.dataGainEnable,//复制 下载 打印
      prik: "12034B5B7D0E11015255ACDEBDCFEF558B4D0E096E07BB3C2A284357A8A16015"//私钥
    };
  },
  created() {
    this.getDocumentType();
  },
  computed: {
  },
  methods: {
    getDocumentType() {
      //在线编辑需要做权限控制
      if(this.updateEnable == "true")
      {
          const msg = SG_sm2Decrypt(this.vali,this.prik);
          if(msg != "1|"+this.id){
              this.$message.warning("非法操作!");
              return;
          }
      }
      if(this.dataGainEnable == "true")
      {
          const msg = SG_sm2Decrypt(this.vali,this.prik);
          if(msg != "2|"+this.id){
              this.$message.warning("非法操作!");
              return;
          }
      }
      if (this.id) {
        const model = {
          id: this.id,
          dataGainEnable: this.dataGainEnable == 'true' ? true : false,
          updateEnable: this.updateEnable == 'true' ? true : false,
          viewType:'onlyOffice'
        };
        this.$Post('/fileView/view', model).then((res) => {
          let result = res.data;
          this.initConnectEditor(
            result.title,
            result.fileType,
            result.key,
            result.documentType,
            result.viewUrl,
            result.updateSaveUrl
          );
        }).catch(() => {
        });
      } else {
        this.$message.warning("请选择一个要预览的文件");
      }
    },

    initConnectEditor(title, fileType, key, documentType,viewUrl,updateSaveUrl) {

      var bwUser = JSON.parse(localStorage.getItem('bwUser'));
      var config = {
        document: {
          fileType: fileType,
          key: key,
          title: title,
          url:viewUrl,
          permissions: {
            edit: false,
            download: false,
            copy: false,
            print:false,
            // 启用预览
            // review: true,
            // comment: true  //预览模式下无法开启，编辑模式下默认开启，可以关闭
            // modifyFilter:false,//工具类过滤相关的功能关闭 mode=edit=true情况下生效
            // modifyContentControl:false,//工具类内容控制相关的功能关闭 mode=edit=true情况下生效
            deleteCommentAuthorOnly:true,//仅能删除自己的评论 mode=edit=true 情况下生效
            editCommentAuthorOnly:true  ,//仅能编辑自己的评论 根据editorConfig.user.id进行判断，而非name判断用户 mode=edit=true情况下生效
            // commentGroups: {
            //     edit: ["Group2"],
            //     remove: ["Group2"],
            //     view :["Group2"]//不能限制新增其实意义不大了
            // }
          },
          // events: {
             //  onRequestSaveAs: onDocumentReady,
             //  onAppReady: onDocumentReady,
             //  onDocumentReady: onDocumentReady,
             //  onRequestClose: onDocumentReady,
             //  onRequestCreateNew: onDocumentReady,
             //  onRequestRestore: onDocumentReady,
             //  onRequestSendNotify: onDocumentReady,
             //  onWarning: onDocumentReady
          // }
        },
        documentType: documentType,
        editorConfig: {
          user: {
            id: bwUser.userId,
            name: bwUser.loginName,
          },
          lang: "zh-CN",
          customization:{
              forcesave:true,//开启手动保存
              atuosave:false, //开启自动保存
              chat: false, //关闭聊天
              hideRightMenu: true,
              // rightMenu:true,
              // leftMenu: false,
              // toolbar: false,
              // statusBar: false,
              // compactToolbar:false,
              // toolbarNoTabs: true,
              // toolbarHideFileName: true,
          }
        },
        height: "100%",
        width: "100%",
      };
      if(this.updateEnable == "true")
      {
          config.document.permissions.edit = true;
          config.document.permissions.comment = true;
          config.document.permissions.copy = true;
          config.document.permissions.print = true;
          config.document.permissions.download = true;
          config.editorConfig.mode = "edit";
          config.editorConfig.callbackUrl = updateSaveUrl;
      }
      if(this.dataGainEnable == "true")
      {
          config.document.permissions.copy = true;
          config.document.permissions.print = true;
          config.document.permissions.download = true;
      }
      var viewObj = new DocsAPI.DocEditor("iframeEditor", config);
    },
  },
};
</script>

<style scoped scoped>
.page-preview{
  width:100%;
  height:100vh;
}

</style>