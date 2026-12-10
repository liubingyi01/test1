import { filterNum } from './auth'
import store from '@/store';
import Vue from 'vue';

/**
 * 任意小数的自定义指令
 */
let timer;
const toFixedNum = {
  update(el, binding) {
    let ele = el.children[0];
    let val = ele.value;
    clearTimeout(timer);
    if( val != ''){
      let str = val.substr(val.length -1 , val.length);
      if(val.length > 1 && str == '.' && val.split('.').length < 3){
        timer = setTimeout(()=>{
          ele.value = filterNum(val, binding.arg ? Number(binding.arg) : 2);
          ele.dispatchEvent(new Event("input"));
        },1000)
      }else{
        ele.value = filterNum(val, binding.arg ? Number(binding.arg) : 2);
        ele.dispatchEvent(new Event("input"));
      }
    }
  },
  unbind(){
    clearTimeout(timer);
  }
}

/**
 * 点击其他地方区域的自定义指令
 */
// 点击当前区域外的事件
const clickOutSide = {
  bind(el, binding){
    function clickNode(e){
      if(el.contains(e.target)){
        return false
      }
      if(binding.value && el.clickNodeNum == 1){
        binding.value(binding)
      }
      if(!el.clickNodeNum){
        el.clickNodeNum = 1
      }
    }
    document.addEventListener('click', clickNode );
    (el)._vueClickOutSide_ = clickNode;
  },
  unbind(el){
    document.removeEventListener('click', el._vueClickOutSide_);
    delete el._vueClickOutSide_
  }
}

/**
 * 拖拽el-dialog的自定义指令
 */
let elementType = {};
const dragFunction = (element, key, targetNode, rect, e)=>{
  let domDrag = element.getElementsByClassName('el-dialog__header')[0] || targetNode;
  if(!domDrag){ return }
  domDrag.style.cursor = 'move'; // 改变光标形状
  const elDialog = element.getElementsByClassName('el-dialog')[0] || targetNode.parentElement;
  const initClientX = e.clientX;
  const initClientY = e.clientY;
  const initStyleLeft = elDialog.style.left ? elDialog.style.left.replace('px','') - 0 : 0;
  const initStyleTop = elDialog.style.top ? elDialog.style.top.replace('px','') - 0 : 0;

  document.onmousemove = function(e){
    if(elementType[key]){ return }
    let moveX = e.clientX - initClientX + initStyleLeft;
    let moveY = e.clientY - initClientY + initStyleTop;
    // 左边距
    if(moveX < -rect.x){ moveX = -rect.x }

    // 右边距
    if(moveX > rect.x){  moveX = rect.x }

    // 上边距
    if(moveY < -rect.y){ moveY = -rect.y }

    // 下边距
    let top = document.documentElement.clientHeight - elDialog.offsetHeight - rect.top
    if(moveY > top){  moveY = top }
    elDialog.style.left = moveX + "px";
    elDialog.style.top = moveY + "px";
  }

  document.onmouseup = function(){
    document.onmousemove = null;
    document.onmouseup = null;
    domDrag.style.cursor = ''
  };
  // 不加return false的话可能导致黏连，就是拖到一个地方时div粘在鼠标上不下来，相当于onmouseup失效
  return false;
}
const dragDialog = {
  bind(el, binding) {
    // 鼠标按下，开始拖拽
    if(binding.arg){ elementType[binding.arg] = false; }
    let targetNode = el.getElementsByClassName('el-dialog__header')[0];
    Vue.nextTick(()=> {
      // 记录原始位置
      let rect =  targetNode.getBoundingClientRect();
      targetNode && targetNode.addEventListener('mousedown', dragFunction.bind(this,el, binding.arg, targetNode, rect ) , false)
    })
    
    
  },
  update(el, binding) {
    if(!binding.value){
      if(binding.arg){ elementType[binding.arg] = false; }
      let domDrag = el.getElementsByClassName('el-dialog__header')[0];
      // 记录原始位置
      domDrag && Vue.nextTick(()=> {
        let rect =  domDrag.getBoundingClientRect();
        domDrag && domDrag.addEventListener('mousedown', dragFunction.bind(this,el, binding.arg, domDrag, rect) , false)
      })
      // 实现每次打开 Dialog 都复位到中央
      // Dialog 的关闭动画用时 300 毫秒，因此这里需要延迟执行，而且要多延迟一点点
      setTimeout(() => {
        const elDialogBody = document.querySelector(`[data-g-uid='${binding.arg}']`);
        let targetNode = el.getElementsByClassName('el-dialog')[0] || elDialogBody.firstChild
        if(!targetNode){ return }
        targetNode.style.top = '0px';
        targetNode.style.left = '0px';
      }, 333); 
    }else{
      const elDialogBody = document.querySelector(`[data-g-uid='${binding.arg}']`);
      let targetNode = el.getElementsByClassName('el-dialog')[0] || elDialogBody.firstChild
      if(binding.arg){ elementType[binding.arg] = true;}
      if(!targetNode){ return }
      targetNode.style.top = '0px';
      targetNode.style.left = '0px';
    }
  },
  unbind(){
    let typeArr = Object.keys(elementType);
    delete elementType[typeArr[typeArr.length - 1]];
  }
}

/**
 * 按钮权限的自定义指令
 */
const permission =  {
  inserted(el, binding) {
    let arr = store.getters['user/btnList'];
    let type = arr.find(v=> v.code == binding.value);
    if(!type){
      el.parentNode && el.parentNode.removeChild(el);
    }
  },
}

/**
 * 拖拽el-dialog的自定义指令
 */
let elementTypeNew = {};
const dragFunctionNew = (element, key, value , e)=>{
  if(!value){ return }
  let domDrag = element.getElementsByClassName('el-dialog__header')[0];
  domDrag.style.cursor = 'move' // 改变光标形状
  const elDialog = element.getElementsByClassName('el-dialog')[0];
  const initClientX = e.clientX;
  const initClientY = e.clientY;
  const initStyleLeft = elDialog.style.left ? elDialog.style.left.replace('px','') - 0 : 0;
  const initStyleTop = elDialog.style.top ? elDialog.style.top.replace('px','') - 0 : 0;

  document.onmousemove = function(e){
    if(elementTypeNew[key]){ return }
    const moveX = e.clientX - initClientX + initStyleLeft;
    const moveY = e.clientY - initClientY + initStyleTop;
    elDialog.style.left = moveX + "px";
    elDialog.style.top = moveY + "px";
  }

  document.onmouseup = function(){
    document.onmousemove = null;
    document.onmouseup = null;
    domDrag.style.cursor = ''
  };
  // 不加return false的话可能导致黏连，就是拖到一个地方时div粘在鼠标上不下来，相当于onmouseup失效
  return false;
}
export const dialogDrag = {
  bind(el, binding) {
    el.getElementsByClassName('el-dialog__header')[0].addEventListener('mousedown', dragFunctionNew.bind(this,el, binding.arg, binding.value) , false)
  },
  update(el, binding) {
    const targetNode = el.querySelector(".el-dialog")
    !binding.arg && targetNode && setTimeout(() => {
      targetNode.style.top = '0px';
      targetNode.style.left = '0px';
    }, 333); 
  },
  unbind(){
    let typeArr = Object.keys(elementTypeNew);
    delete elementTypeNew[typeArr[typeArr.length - 1]];
    document.onmousemove = null;
    document.onmouseup = null
  }
}


// 注册全局指令
export default {
  install(app){
    app.directive('dialogDrag', dialogDrag)
    app.directive('dragDialog', dragDialog)
    app.directive('toFixedNum', toFixedNum);
    app.directive('clickOutSide', clickOutSide);
    app.directive('permission', permission);
  }
}
