<template>
  <!-- 显示登陆用户信息以及退出功能 -->
  <el-dropdown @command="handleCommand" @visible-change="handleVisibleChange">
    <span class="avatar-dropdown">
      <el-avatar class="user-avatar" :src="avatar" />
      <div class="user-name">
        <span class="hidden-xs-only">{{ username }}</span>
      </div>
    </span>
    <template #dropdown>
      <el-dropdown-menu>
        <el-dropdown-item command="logout">
          <i class="el-icon-circle-close"></i>退出登录
        </el-dropdown-item>
      </el-dropdown-menu>
    </template>
  </el-dropdown>
</template>

<script>
  import { mapActions } from 'vuex'
  import { getData } from '@/utils/storage'
  import { logOut } from "@/utils/auth"
  const avatar = require('@/assets/systemImg/avatar.gif')
  export default {
    name: 'bwAvatar',
    data() {
      return {
        active: false,
        avatar: avatar.default
      }
    },
    computed: {
      username() {
        return getData('bwUser') ? JSON.parse(getData('bwUser')).userName : '暂无角色';
      },
    },
    methods: {
      ...mapActions({
        _logout: 'user/logout',
      }),
      // 元素选择事件
      handleCommand(command) {
        switch (command) {
          case 'logout':
            this.logout()
            break
        }
      },
      handleVisibleChange(val) {
        this.active = val
      },
      // 系统退出登陆事件
      async logout() {
        this.$confirm('是否决定退出当前系统','提示信息').then(()=>{
          this.$Post('/logout.do', {}).then(()=>{
            logOut()
            this.$message.success('退出成功')
          })
        })
      },
    },
  }
</script>

<style lang="scss" scoped>
  .avatar-dropdown {
    display: flex;
    align-content: center;
    align-items: center;
    justify-content: center;
    justify-items: center;

    .user-avatar {
      width: 40px;
      height: 40px;
      margin-left: 15px;
      cursor: pointer;
      border-radius: 50%;
    }

    .user-name {
      position: relative;
      display: flex;
      align-content: center;
      align-items: center;
      height: 40px;
      margin-left: 6px;
      line-height: 40px;
      cursor: pointer;

      [class*='ri-'] {
        margin-left: 0 !important;
      }
    }
  }
</style>
