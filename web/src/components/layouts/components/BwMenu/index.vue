<template>
  <component
    :is="menuComponent"
    :item-or-menu="item"
  >
    <template v-if="item.children && item.children.length">
      <el-scrollbar
        v-if="
          (layout === 'horizontal' && item.children.length > 18) ||
          (layout !== 'horizontal' && collapse && item.children.length > 18)
        "
        class="vab-menu-children-height"
      >
        <bw-menu
          v-for="(route, index) in item.children"
          :key="'route'+ index + route.url"
          :item="route"
        />
      </el-scrollbar>
      <template v-else>
        <bw-menu
          v-for="(route, i) in item.children"
          :key="'route'+ i + route.url"
          :item="route"
        />
      </template>
    </template>
  </component>
</template>

<script>
  import bwMenuItem from "./components/bwMenuItem.vue"
  import bwSubmenu from "./components/bwSubmenu.vue"
  import { mapGetters } from 'vuex'

  export default {
    name: 'bwMenu',
    components:{
      bwMenuItem,
      bwSubmenu
    },
    props: {
      item: {
        type: Object,
        required: true,
      },
      layout: {
        type: String,
        default: '',
      },
    },
    data() {
      return {
        menuComponent: 'bwMenuItem',
      }
    },
    computed: {
      ...mapGetters({
        collapse: 'settings/collapse',
      }),
    },
    created() {
      // console.log(this.item)
      if(this.item.children && this.item.children.length){
        this.menuComponent = 'bwSubmenu'
      }
      // if (this.item.children && this.item.children.some((route) => { return route.meta && route.meta.hidden !== true }) ){
      //   this.menuComponent = 'bwSubmenu'
      // } 
    },
  }
</script>

<style lang="scss" scoped>
  .vab-menu-children-height {
    height: 60vh !important;
  }
</style>
