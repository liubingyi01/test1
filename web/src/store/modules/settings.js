import {
  themeName,
  layout,
  showThemeSetting,
  showFullScreen,
  showTabs,
  showTabsIcon,
  tabsBarStyle,
  columnStyle,
  showRefresh,
  bread
} from "@/config"

import { isJson } from "@/utils/auth"
import { getData, removeData, setData } from "@/utils/storage"

const defalutLayout = {
  themeName,
  layout,
  showThemeSetting,
  showFullScreen,
  showTabs,
  showTabsIcon,
  tabsBarStyle,
  columnStyle,
  showRefresh,
  bread,
}

const getLocalStorage = (key) => {
  const value = getData(key)
  if (isJson(value)) {
    return JSON.parse(value)
  } else {
    return false
  }
}

// 定义setting仓库数据
const state = () => ({
  theme: getLocalStorage('bwTheme') || {...defalutLayout },
  collapse: false,
  extra: { activeName: '' },
})

// 定义计算属性
const getters = {
  theme: (state) => state.theme,
  collapse: (state) => state.collapse,
  extra: (state) => state.extra,
}

// 定义修改方法
const mutations = {
  openSideBar(state) {
    state.collapse = false
  },
  foldSideBar(state) {
    state.collapse = true
  },
  // 保存主题方法
  saveTheme(state) {
    setData('bwTheme', JSON.stringify(state.theme))
  },
  // 重置主题方法
  resetTheme(state) {
    state.theme = { ...defalutLayout }
    removeData('bwTheme')
  },
  // 更新主题方法
  updateTheme(state) {
    // document.getElementById('app').className = `vab-theme-${state.theme.themeName}`;
    // if (state.theme.background == 'none') {
    //   document.getElementById('app').classList.add(state.theme.background)
    // }
    document.getElementsByTagName('body')[0].className = `vab-theme-${state.theme.themeName}`;
    if (state.theme.background == 'none') {
      document
        .getElementsByTagName('body')[0]
        .classList.add(state.theme.background)
    }
  },
}

// 触发修改的方法
const actions = {
  // 菜单栏横向展开方式
  openSideBar({ commit }) {
    commit('openSideBar')
  },
  // 菜单栏关闭展开方式
  foldSideBar({ commit }) {
    commit('foldSideBar')
  },
  saveTheme({ commit }) {
    commit('saveTheme')
  },
  resetTheme({ commit }) {
    commit('resetTheme')
    commit('updateTheme')
  },
  updateTheme({ commit }) {
    commit('updateTheme')
  },
}

export default {
  state,
  getters,
  mutations,
  actions
}