<template>
  <div>
    <bw-filter-search :cols="cols" @select="select" :toLoad="true"></bw-filter-search>
  </div>
</template>

<script>
import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
  data(){
    return {
      cols: [
        { label: '测试地址',prop: 'first', values: [ { value: '第一个', key: '123' },{ value: '第二个', key: '1234' } ], multiple: true  },
        { label: '测试地址1',prop: 'first1', values: [ { value: '第一个', key: '123' },{ value: '第二个', key: '1234' } ]  },
        { label: '测试地址1',prop: 'first2', values: [ { value: '第一个', key: '123' },{ value: '第二个', key: '1234' } ]  },
        { label: '测试地址1',prop: 'first3', values: [ { value: '第一个', key: '123' },{ value: '第二个', key: '1234' } ]  }
      ]
    }
  },
  methods:{
    select(val){
      console.log(val)
    }
  }
}
</script>