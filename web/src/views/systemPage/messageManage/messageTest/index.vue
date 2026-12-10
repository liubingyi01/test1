<template>
  <div>
    <div class="d-flex ai-center jc-end">
        <el-button size="small" type="primary" v-permission="'msgTestChannel'" @click="testChannel">消息通道测试</el-button>
    </div>
    <!-- 表单新增和编辑 -->
    <bw-popup :show.sync="show" :title="title" :width="40" :model.sync="popModel" :showBtn="true" @confirm="save">
      <bw-form :cols="formList" :model.sync="popModel" :selectUpdate="selectUpdate" ref="formlist"></bw-form>
    </bw-popup>
    
  </div>
</template>

<script>
import { msgInfogetBusinessCode, msgInfogetCheckChannel } from '@/api/message';
import { formList, popModel,} from './custom';
import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  data() {
    return {
      // 表单配置项
      show: false,
      formList,
      title: '测试通道',
      popModel,
      selectUpdate: {},
      fileId: '',
      fileId2: '',
      files: [],
      files1: [],
    };
  },
  methods: {
    uploader(e) {
    // 导入事件
      this.fileId = e;
    },
    uploader2(e) {
    // 导入事件
      this.fileId2 = e;
    },

    // 消息测试通道事件
    testChannel() {
      this.show = true;
      this.$nextTick(() => {
        msgInfogetBusinessCode({}).then((res) => {
          if (res.code == '0' && res.data) {
            const arr = res.data.map((v) => ({
              label: v,
              value: v,
            }));
            this.$set(this.selectUpdate, 'businessCode', arr);
            this.$set(this.popModel, 'businessCode', arr[0].value);
          }
        });
      });
    },
    // 发送事件
    save() {
      msgInfogetCheckChannel(this.popModel).then((res) => {
        if (res.code == '0') {
          this.$message.success(res.msg);
        }
      });
    },
  },
};
</script>
