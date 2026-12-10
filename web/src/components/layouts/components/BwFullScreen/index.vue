<template>
  <!-- 全屏按钮功能 -->
  <i 
    title="全屏功能" 
    v-if="theme.showFullScreen" 
    :class="[ !isFullscreen ? 'el-icon-full-screen' : 'el-icon-crop', 'cursor']" 
    @click="Screenclick">
  </i>
</template>

<script>
  import { mapGetters } from 'vuex'
  import screenfull from 'screenfull'

  export default {
    name: 'BwFullScreen',
    data() {
      return {
        isFullscreen: false,
      }
    },
    computed: {
      ...mapGetters({
        theme: 'settings/theme',
      }),
    },
    mounted() {
      this.init()
    },
    beforeDestroy() {
      this.destroy()
    },
    methods: {
      Screenclick() {
        if (!screenfull.isEnabled) {
          this.$message.error('开启全屏失败')
        }
        screenfull.toggle()
        this.$emit('refresh')
      },
      change() {
        this.isFullscreen = screenfull.isFullscreen
      },
      init() {
        if (screenfull.isEnabled) screenfull.on('change', this.change)
      },
      destroy() {
        if (screenfull.isEnabled) screenfull.off('change', this.change)
      },
    },
  }
</script>

<style scoped>
.cursor{ 
  cursor: pointer;
  color: gray;
}
</style>
