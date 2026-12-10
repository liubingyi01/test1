/**
 * 将系统组件注册为全局组件
 */
 import bwForm from "@/components/system/BwForm/index.vue"
 import bwUpload from "@/components/system/BwUpload/index.vue"
 import bwPopup from "@/components/system/BwPopup/index.vue"
 import bwSearch from "@/components/system/BwSearch/index.vue"
 import bwVirtual from "@/components/system/BwVirtual/index.vue"
 import bwVirtualTable from "@/components/system/BwVirTable/index.vue"
 import bwTable from "@/components/system/BwTable/index.vue"
 import bwFilterSearch from "@/components/system/BwFilterSearch/index.vue"
 import bwBtn from "@/components/system/BwBtn/index.vue"

 const booWay = {
   install: (Vue) => {
    // 表单组件
    Vue.component('bw-form', bwForm);
    // 上传组件
    Vue.component('bw-upload', bwUpload);
    // 弹窗组件
    Vue.component('bw-popup', bwPopup);
    // 搜索组件
    Vue.component('bw-search', bwSearch);
    // 虚拟列表组件
    Vue.component('bw-virtual', bwVirtual);
    // 虚拟表格组件
    Vue.component('bw-virtual-table', bwVirtualTable);
    // 表格组件
    Vue.component('bw-table', bwTable);
    // 过滤查询组件
    Vue.component('bw-filter-search', bwFilterSearch)
    // 权限按钮组件
    Vue.component('bw-btn', bwBtn)
   }
 };
 
 export default booWay;