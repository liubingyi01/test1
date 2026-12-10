<template>
  <!-- 递归组件多级表头 -->
  <el-table-column
    v-if="item.type == 'text'" show-overflow-tooltip :prop="item.prop" :label="item.label" :fixed="item.fixed"
    :align="item.align || 'center'" :min-width="item.width" :sortable="item.sortable" 
  >
    <template v-if="item.headerSlot" v-slot:header="scope">
      <td-content :item="item" :data="scope.row" slotName="headerSlot"></td-content>
    </template>
  </el-table-column>

  <el-table-column
    v-else :resizable="true" show-overflow-tooltip :prop="item.prop" :label="item.label" :fixed="item.fixed"
    :min-width="item.width" :align="item.align || 'center'" header-align="center" :sortable="item.sortable" 
  >
    <template v-if="item.merge && item.merge.length">
      <mini-column v-for="(itemChild ,i) in item.merge" :item="itemChild" :key="'itemChild' + i"></mini-column>
    </template>
    
    <template v-if="item.type == 'custom'" v-slot:default="scope">
      <td-content :item="item" :data="scope.row" slotName="prop"></td-content>
    </template>

    <template v-if="item.headerSlot" v-slot:header="scope">
      <td-content :item="item" :data="scope.row" slotName="headerSlot"></td-content>
    </template>
  </el-table-column>
</template>

<script>
export default {
  name: "miniColumn",
  props: {
    item: {
      type: Object,
      default: () => {}
    }
  },
  components: {
    TdContent: {
      props: {
        data: {
          required: true
        },
        item:{
          required: true
        },
        slotName: {
          type: String,
          required: true,
          default: 'prop'
        }
      },
      render() {
        var $table = this.getTable(this);
        var node = this.data;
        var popName = this.item[this.slotName];
        return $table.$scopedSlots[popName]
          ? $table.$scopedSlots[popName]({ data: node, item: this.item, column: this.item, row: node })
          : '<span class="tdText">{ node[popName] }</span>';
      },
      methods: {
        getTable(e) {
          if (e.$parent && e.$parent.cols) {
            return e.$parent;
          }
          return this.getTable(e.$parent);
        }
      }
    }
  }
};
</script>