/**
 * 阻止默认事件
 */
const dragDefault = (e) => {
  e.preventDefault();
}

// 获取文件夹实例的后续操作
const targetDragUploader = async (e, that) => {
  e.preventDefault();
  // 防止先渲染后禁用的情况出现
  if(that.disabled){ return }
  // 文件列表
  let files = [];
  // 格式化后的目录列表
  let folders = []
  const items = e.dataTransfer.items;

  // 提取所有 FileSystemEntry 对象
  const entries = [];
  for (let i = 0; i < items.length; i++) {
    const entry = items[i].webkitGetAsEntry();
    if (entry) {
      entries.push(entry);
    }
  }
  // 如果不在上一步就提取FileSystemEntry对象的话，由于dataTransfer的数据特性，修改同步时，会立马被数据回收，导致除当前第一个以外的数据都被丢失掉
  for (let i = 0; i < entries.length; i++) {
    let res = await traverseFileTree(entries[i]);
    files.push(...res.files)
    folders.push(...res.folders)
  }

  // 触发外部的生成树结构层级目录的函数
  that.buildEnhancedTreeFn && that.buildEnhancedTree(folders);
  // 触发上传逻辑
  that.publicUploadFile(files)
}

// 递归遍历文件夹
const traverseFileTree = async (target) => {
  let files = [];
  let folders = []

  const fn = async (item, path="") => {
    if (item.isFile) {
      let file = await new Promise((resolve, reject) => {
        item.file(resolve, reject);
      });
      folders.push({ webkitRelativePath: path + file.name, name: file.name })
      files.push(file);
    }
    if (item.isDirectory) {
      let entries = await new Promise((resolve, reject) => {
        let directoryReader = item.createReader();
        directoryReader.readEntries(resolve, reject);
      });
      for (let i = 0; i < entries.length; i++) {
        await fn(entries[i], path + item.name + "/");
      }
    }
  };

  await fn(target);

  return {
    files,
    folders
  };
};

/**
 * 生成拖拽上传文件夹实例的方法
 */
export const initDragUploadFolder = (that) => {
  // 如果当前未开启拖拽模式则不生成实例化方法
  if(!that.drag) { return }
  if(that.disabled){ return }
  uploaderFolderAddEventListener(that)
}

/**
 * 添加监听事件
 */
export const uploaderFolderAddEventListener = (that) => {
  let dropzone = that.$refs.uploadFolderRef;
  ['dragover', 'dragleave'].forEach(v => {
    dropzone.addEventListener(v, dragDefault, false)
  })

  dropzone.addEventListener('drop', (e) => targetDragUploader(e, that), false)
}

/**
 * 移除监听事件
 * that为当前vue文件实例
 */
export const uploaderFolderRemoveEventListener = (that) => {
  let dropzone = that.$refs.uploadFolderRef;
  ['dragover', 'dragleave'].forEach(v => {
    dropzone.removeEventListener(v, dragDefault, false)
  })

  dropzone.removeEventListener('drop', (e) => targetDragUploader(e, that), false)
}