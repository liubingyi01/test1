import { Message } from "element-ui";
import { apis, pubk } from '@/config'
import request from "@/utils/request"
import router from "@/router";
const { SG_sm2Encrypt } = require('@/assets/secret/SM.js')

/**
 * onlyOffice加密方式
 * @param {*} id 
 * @param {*} type 
 * @returns 
 */
export const viewEncry = (id, type) =>{
  return SG_sm2Encrypt(type+"|"+id, pubk);
}

/**
 * 
 * @param {附件id} id 
 * @param {弹窗宽度} width 
 * @param {弹窗高度} height 
 */
export const pageOfficePreview = (id, width, height, url) => {
  try{
    if(!url){ url = '/fileView/pageOfficeView.do' }
    POBrowser.openWindowModeless(`${apis}${url}?id=${id}&viewType=pageOffice`);
  }catch(err){
    Message.error("请确保后端完成了pageOffice相关配置!");
  }
}

/**
 * kkFile文件预览
 * @param {附件id} id 
 */
export const kkFilePreview = (id) => {
  let data = { id, viewType: 'kkFile' }
  request({ url: '/fileView/view.do', method: 'post', data}).then((res)=>{
    if(res.code == '0'){
      window.open(res.data);
    }
  })
}

/**
 * dop文件预览
 * @param {附件id} id 
 */
export const dopPreview = (id) => {
  let data = { id, viewType: 'dop' }
  request({ url: '/fileView/view.do', method: 'post', data}).then((res)=>{
    if(res.code == '0'){
      window.open(res.data);
    }
  })
}

/**
 * onlyOffice文件预览
 * @param {附件id} id 
 * @param {编辑模式} previewEnauble 
 */
export const onlyOfficePreview = (id, previewEnauble) => {
  // 默认开启的是纯预览模式
  let query = { id }
  if(!previewEnauble){ previewEnauble = "" }
  switch(previewEnauble){
    // 第一种模式预览内容不可复制 下载 打印
    case '': query = { id }; break
    // 预览内容可复制 下载 打印
    case 'dataGainEnable': query = { id, dataGainEnable: true, vali: viewEncry(id,'2') }; break
    // 文件在线编辑(既然都可编辑了，当然可以复制 下载 打印了)
    case 'updateEnable':  query = { id, updateEnable: true, vali: viewEncry(id,'1') }; break
  }
  let routeUrl = router.resolve({
    path: '/onlyOfficePreview',
    query: {
      id: query.id,
      dataGainEnable: query.dataGainEnable,
      updateEnable:query.updateEnable,
      vali:query.vali,
    }
  });

  window.open(routeUrl.href,'_blank');
}