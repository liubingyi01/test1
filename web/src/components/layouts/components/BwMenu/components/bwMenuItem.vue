<template>
  <el-menu-item :index="itemOrMenu.url" @click="handleLink">
    <i :class="itemOrMenu.icon" v-if="itemOrMenu.icon"></i>
    <template v-if="theme.layout == 'Column'">
      <i :class="iconRoute(itemOrMenu.code)"></i>
    </template>
    <span :title="itemOrMenu.name">
      {{ itemOrMenu.name }}
    </span>
  </el-menu-item>
</template>

<script>
  import { mapGetters } from 'vuex'
  export default {
    name: 'VabMenuItem',
    computed: {
      ...mapGetters({
        theme: 'settings/theme',
        menuIcon: 'user/menuIcon'
      }),
    },
    props: {
      itemOrMenu: {
        type: Object,
        default() {
          return null
        },
      },
    },
    methods: {
      // 点击菜单栏节点的回调事件
      handleLink() {
        this.$router.push(this.itemOrMenu.path)
      },
      iconRoute(code){
        return this.menuIcon && this.menuIcon[code]
      }
    },
  }
</script>

<style lang="scss" scoped>
</style>
