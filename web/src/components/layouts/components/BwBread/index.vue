<template>
  <!-- 此为面包屑组件 -->
  <el-breadcrumb separator-class="el-icon-arrow-right" class="my-2" v-if="theme.bread">
    <el-breadcrumb-item v-for="(item,i) in breadList" :key="'bread'+i" @click.native.prevent="toPath(i)">{{item.name}}</el-breadcrumb-item>
  </el-breadcrumb>
</template>

<script>
import { findBreadList } from "@/utils/routes"
import { mapGetters } from 'vuex'
export default {
  data(){
    return{
      // 存储路由节点信息
      breadList: [],
    }
  },
  watch:{
    $route:{
      handler(n){
        this.getBreadcrumb(n)
      },
      deep: true,
      immediate: true
    }
  },
  computed: {
    ...mapGetters({
      oldList: 'user/oldList',
      theme: 'settings/theme',
    }),
  },
  methods:{
    // 由于路由已经被设计成了二维的，对于隐藏类型的多级路由是无法通过matched获取到的，所以只能通过返回的权限菜单中去递归获取层级关系
    getBreadcrumb(route){
      let target = this.oldList.find(v=> v.code == route.meta.code)
      this.breadList = target && findBreadList(target.id, this.oldList ) || [];
    },
    toPath(index){
      // if(index > 0){
      //   this.$router.go(index- this.breadList.length)
      // }
    }
  }
}
</script>

<style lang="scss" scoped>
.my-2 {
  margin-left: 20px !important;
}
</style>