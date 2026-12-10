<template>
  <!-- 当前组件为刷新组件 -->
  <i class="el-icon-refresh-right cursor" v-if="theme.showRefresh" @click="refresh"></i>
</template>

<script>
import { mapGetters } from 'vuex'
export default {
  data(){
    return {

    }
  },
  computed: {
    ...mapGetters({
      theme: 'settings/theme',
    }),
  },
  methods:{
    // 点击刷新事件
    refresh(){
      this.$baseEventBus.$emit('refresh')
    }
  }
}
</script>

<style scoped>
.cursor{ 
  cursor: pointer;
  font-size: 18px;
  margin: 0px 8px;
  color: gray;
}
</style>