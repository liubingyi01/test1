import Vue from 'vue'
import App from './App.vue'
import router from './router'
import store from './store'
import "./public-path";
import './utils/rem'

// 挂载element组件
import ElementUI from 'element-ui'
import 'element-ui/lib/theme-chalk/index.css'
Vue.use(ElementUI);

// 禁用控制台
import "@/utils/disableConsole.js"

// 加载虚拟表格样式
// import { UTable, UTableColumn } from "umy-ui";
// import 'umy-ui/lib/theme-chalk/index.css';
// Vue.component(UTable.name, UTable);
// Vue.component(UTableColumn.name, UTableColumn);

// 加载主题样式文件
const Themes = require.context('@/assets/themes', false, /\.scss$/);
Themes.keys().map(Themes);

// 加载插件
const Plugins = require.context('@/plugin', true, /\.js$/)
Plugins.keys().map(Plugins);

// 注册全局指令
import directive from '@/utils/directive';
Vue.use(directive);

// 注册全局组件
import booway from "@/components/system/index";
Vue.use(booway);

// 引入请求方式
import { HttpGetPost } from "@/utils/http";
Vue.use(HttpGetPost);

// 引入公共样式
import "@/assets/systemcss/public.scss";

Vue.config.productionTip = false

let instance = null;
function render(props = {}) {
  const { container } = props;
  // props 组件通信
  instance = new Vue({
    router,
    store,
    render: h => h(App)
  }).$mount(container ? container.querySelector('#app') : '#app'); // 这里是挂载到自己的HTML中，基座会拿到这个挂载后的HTML，将其插入进去
}
 
if (!window.__POWERED_BY_QIANKUN__) { // 如果是独立运行，则手动调用渲染
  render();
}
if(window.__POWERED_BY_QIANKUN__){ // 如果是qiankun使用到了，则会动态注入路径
  __webpack_public_path__ = window.__INJECTED_PUBLIC_PATH_BY_QIANKUN__;
}
 
// 根据 qiankun 的协议需要导出 bootstrap/mount/unmount
export async function bootstrap(props) {
 
};
export async function mount(props) {
  render(props);
};
export async function unmount(props) {
  instance.$destroy();
};
