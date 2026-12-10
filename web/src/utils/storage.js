import { storage } from '@/config';
import cookie from 'js-cookie'

// 获取本地存储值
export const getData = (name) =>{
  if (storage) {
    if ('localStorage' === storage) {
      return localStorage.getItem(name)
    } else if ('sessionStorage' === storage) {
      return sessionStorage.getItem(name)
    } else if ('cookie' === storage) {
      return cookie.get(name)
    } else {
      return localStorage.getItem(name)
    }
  } else {
    return localStorage.getItem(name)
  }
}

// 设置本地获取值
export const setData = (name,data) =>{
  if (storage) {
    if ('localStorage' === storage) {
      return localStorage.setItem(name, data || '')
    } else if ('sessionStorage' === storage) {
      return sessionStorage.setItem(name, data || '')
    } else if ('cookie' === storage) {
      return cookie.set(name, data || '')
    } else {
      return localStorage.setItem(name, data || '')
    }
  } else {
    return localStorage.setItem(name, data || '')
  }
}

// 清空本地值
export const removeData = (name) =>{
  if (storage) {
    if ('localStorage' === storage) {
      return localStorage.removeItem(name)
    } else if ('sessionStorage' === storage) {
      return sessionStorage.removeItem(name)
    } else if ('cookie' === storage) {
      return cookie.remove(name)
    } else {
      return localStorage.removeItem(name)
    }
  } else {
    return localStorage.removeItem(name)
  }
}