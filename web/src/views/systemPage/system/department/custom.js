export const searchList = [
  { label: "名称", prop: "fdName", type: "search" },
  { label: "编码", prop: "fdCode", type: "search" },
];

export const tableList = [
  { label: "操作", prop: "btns", type: "custom", fixed: "left", width: 150 },
  { label: "名称", prop: "fdName", type: "text" },
  { label: "编码", prop: "fdCode", type: "text" },
  { label: "状态", prop: "statusName", type: "text" },
  { label: "排序号", prop: "fdOrder", type: "text" },
  { label: "上级部门", prop: "parentName", type: "text" },
  {
    label: "层级路径",
    prop: "fdHierPath",
    type: "text",
    width: 300,
  },
];
export const form = [
  {
    label: "名称",
    prop: "fdName",
    type: "text",
    width: 45,
    required: true,
  },
  {
    label: "编码",
    prop: "fdCode",
    type: "text",
    width: 45,
    required: true,
  },
  {
    label: "上级部门",
    prop: "parentName",
    type: "text",
    width: 45,
    disabled: true,
  },
  {
    label: "状态",
    prop: "fdStatus",
    type: "radio",
    width: 45,
    required: true,
    radio: [
      { label: "正常", value: "1" },
      { label: "无效", value: "0" },
    ],
  },
  {
    label: "排序号",
    prop: "fdOrder",
    type: "number",
    width: 45,
    required: true,
  },
  {
    label: "预留字段1",
    prop: "fdOne",
    type: "text",
    width: 45,
  },
  {
    label: "预留字段2",
    prop: "fdTwo",
    type: "text",
    width: 45,
  },
  {
    label: "预留字段3",
    prop: "fdThree",
    type: "text",
    width: 45,
  },
];

export const formList = [
  {
    label: "名称122",
    prop: "name",
    type: "text",
    width: 30,
  },
  {
    label: "名称",
    prop: "name",
    type: "text",
    width: 30,
  },
  {
    label: "名称",
    prop: "name",
    type: "text",
    width: 30,
  },
  {
    label: "名称",
    prop: "name",
    type: "timeList",
    width: 40,
  },
];
