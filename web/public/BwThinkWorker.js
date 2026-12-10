/**
 * 打字机webWorker解决定时器的问题
 */

// 存储当前信息数据
const resultList = []

// 是否停止输出
const stopStatus = false

// 延迟函数
const sleep = async () => {
  return new Promise((resolve)=> {
    setTimeout(()=> {
      resolve()
    }, 20)
  })
}

/**
 * 接收信息
 * e 形参中会携带信息类型用于做对应操作
 */
self.addEventListener("message", async (e)=> {
  if(!e.data){ return }
  switch (e.data.type) {
    // 输入思维链
    case 'think': insertData(e.data); break;
    // 输入md正文
    case 'md': insertData(e.data); break;
  }
  console.log(e.data)
})

/**
 * 插入数据
 */
const insertData = (data) => {
  resultList.push(data)
}

/**
 * 停止
 */
const stop = (data) => {
  stopStatus = true
}

/**
 * 输出数据
 */
const output = () => {

}