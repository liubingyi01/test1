<script>
/**
 * 手动将mixin混入的方式修改成单页面继承的方式
 */
import { bwPermission } from '@/utils/auth';
import store from '@/store';
import { resetMessage, guid } from '@/utils/auth';
export default {
  data() {
    return {
      navHeight: 60,
      //浏览器高度和宽度
      winWidth: window.innerWidth || document.documentElement.clientWidth || document.body.clientWidth,
      winHeight: window.innerHeight || document.documentElement.clientHeight || document.body.clientHeight,
      //内容区域高度
      mainHeight: 600 || (window.innerHeight || document.documentElement.clientHeight || document.body.clientHeight) - this.navHeight,
    }
  },
  computed:{
    themeSlice(){
      return store.getters['settings/theme']
    },
  },
  watch:{
    themeSlice:{
      handler(){
        this.initHeightMain()
      },
      deep: true
    }
  },
  methods: {
    resetMessage, guid,
    // 校验权限的公共方法
    bwPermission,
    // 添加事件兼容方法
    addEvent: function(element, type, handler) {
      if (element.addEventListener) {
        element.addEventListener(type, handler, false)
      } else if (element.attachEvent) {
        element.attachEvent('on' + type, function() {
          handler.call(element)
        })
      } else {
        element['on' + type] = handler
      }
    },
    // 移除事件兼容方法
    removeEvent: function(element, type, handler) {
      if (element.removeEventListener) {
        element.removeEventListener(type, handler, false)
      } else if (element.datachEvent) {
        element.detachEvent('on' + type, handler)
      } else {
        element['on' + type] = null
      }
    },
    initHeightMain(){
      this.computedHeight();
      var h = window.innerHeight || document.documentElement.clientHeight || document.body.clientHeight;
      var w = window.innerWidth || document.documentElement.clientWidth || document.body.clientWidth;
      this.winHeight = h;
      this.winWidth = w;
      this.mainHeight = (window.innerHeight || document.documentElement.clientHeight || document.body.clientHeight) - this.navHeight;
    },
    computedHeight(){
      let model = {
        Top: {
          all: 160,
          showTabs: 135,
          bread: 110,
          notAll: 85
        },
        Column: {
          all: 160,
          showTabs: 125,
          bread: 115,
          notAll: 80
        },
        Left: {
          all: 160,
          showTabs: 127,
          bread: 110,
          notAll: 77
        }
      }
      let layout = this.themeSlice.layout
      if(this.themeSlice.showTabs && this.themeSlice.bread){ this.navHeight = model[layout].all; return };
      if(this.themeSlice.showTabs){ this.navHeight = model[layout].showTabs; return };
      if(this.themeSlice.bread){ this.navHeight = model[layout].bread; return };
      this.navHeight = model[layout].notAll;
      return 
    }
  },
  created(){
    this.computedHeight();
    this.initHeightMain();
  },
  mounted: function() {
    // 监听浏览器resize  页面高度响应
    this.addEvent(window, 'resize', this.initHeightMain)
  },
  beforeDestroy(){
    this.removeEvent(window, 'resize', this.initHeightMain);
  }
}
</script>