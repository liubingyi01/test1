<template>
  <div class="cards" v-if="roleList.length">
    <!-- 此页面为isc多角色用户下的页面选择 -->
    <div class="card red" v-for="item in roleList" :key="item.id" @click="selectRole(item)">
        <p class="tip">{{ item.code }}</p>
        <p class="second-text">{{ item.name }}</p>
    </div>
  </div>

  <el-empty v-else description="暂无角色用户"></el-empty>
</template>

<script>
import { getRoleUserInfo } from "@/api/login"
export default {
  props: {
    // 角色列表
    roleList: {
      type: Array,
      default: []
    }
  },
  data(){
    return {

    }
  },
  methods: {
    // 选择角色事件
    async selectRole(item){
      await getRoleUserInfo({ roleId: item.id })
      this.$message.success("登录成功")
      this.$emit('close', true)
    }
  }
}
</script>

<style lang="scss" scoped>
.cards {
  display: flex;
  flex-wrap: wrap;
  gap: 15px;
}

/* 设置第一个、第四个为红色 */
.cards .card:nth-child(4n+1) {
  background-color: #f43f5e;
}

/* 设置第二个、第五个为蓝色 */
.cards .card:nth-child(4n+2) {
  background-color: #8a3397;
}

/* 设置第3个、第五个为蓝色 */
.cards .card:nth-child(4n+3) {
  background-color: #3b82f6;
}

/* 设置第三个、第六个为绿色 */
.cards .card:nth-child(4n) {
  background-color: #2cb5a0;
}

.cards .card {
  display: flex;
  align-items: center;
  justify-content: center;
  flex-direction: column;
  text-align: center;
  height: 100px;
  width: 216px;
  border-radius: 10px;
  color: white;
  cursor: pointer;
  transition: 400ms;
}

.cards .card p.tip {
  font-size: 1em;
  font-weight: 700;
}

.cards .card p.second-text {
  font-size: .7em;
}

.cards .card:hover {
  transform: scale(1.1, 1.1);
}

.cards:hover > .card:not(:hover) {
  filter: blur(10px);
  transform: scale(0.9, 0.9);
}
</style>