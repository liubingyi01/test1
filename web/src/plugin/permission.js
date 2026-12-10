import Vue from 'vue';
import router from "@/router";
import store from '@/store';
import BwProgress from 'nprogress';
import 'nprogress/nprogress.css';
import { showProgressBar, whiteRoute } from "@/config";
import { Message } from "element-ui";
import { getData } from "@/utils/storage";

BwProgress.configure({
  easing: 'ease',
  speed: 500,
  trickleSpeed: 200,
  showSpinner: false,
})

router.beforeEach(async (to, from, next) => {
  if (showProgressBar) BwProgress.start();
  // 判断当前用户是否携带token，如果没有携带token就返回登录页面
  // 其次是防止当用户刷新页面时，vuex数据被清空，但token还是存在，所以重新生成权限路由
  let token = getData('bwToken');
  let menuList = store.getters['user/menuList'] || [];
  if (token) {
    if (to.path == "/") {
      next()
    } else {
      if (menuList.length === 0) {
        try {
          const storage = getData('bwMenuList');
          if (storage) {
            store.dispatch('user/setMenuList', JSON.parse(storage));
          } else {
            await store.dispatch('user/getUserInfo');
            // 无权限角色登录
            if (store.getters['user/menuList'].length == 0) { 
              store.dispatch('user/ResetAll');
              return;
            }
          }
          store.dispatch('bwPermission/GenerateRoutes', store.getters['user/oldList']);
          router.addRoutes(store.getters['bwPermission/dynamicRoutes']);
          (getData('bwUpdatePwd') === 'false' || !getData('bwUpdatePwd')) ? next('/updatePwd') : next({ ...to, replace: true });
        } catch (err) {
          console.log(err,"----")
          store.dispatch('user/ResetAll');
          Message.error('身份验证错误，请重新登录')
          next('/');
          BwProgress.done();
          if(from.path == '/'){
            Vue.prototype.$baseEventBus.$emit('loginError');
          }
        }
      } else {
        if (to.path == '/updatePwd') {
          next()
        } else {
          getData('bwUpdatePwd') === 'false' ? next('/updatePwd') : next()
        }
      }
    }
  } else {
    // 判断如果是初始化登录时，且当前页面不需要token验证
    if (whiteRoute.indexOf(to.path) !== -1) {
      next()
    } else {
      next('/')
    }
  }
})


router.afterEach((to) => {
  document.title = to.meta.title;
  if (BwProgress.status) BwProgress.done()
})
