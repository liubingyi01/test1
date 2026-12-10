<template>
  <u-table-column
    v-if="item.merge && item.merge.length > 0"
    :resizable="true"
    show-overflow-tooltip
    :prop="item.prop"
    :label="item.label"
    :fixed="item.fixed"
    :width="item.width"
    :align="item.align || 'center'"
    header-align="center"
  >
    <mini-column v-for="(itemChild ,i) in item.merge" :item="itemChild" :key="'itemChild' + i"></mini-column>
  </u-table-column>

  <u-table-column
    v-else-if="item.type === 'custom'"
    show-overflow-tooltip
    :prop="item.prop"
    :label="item.label"
    :fixed="item.fixed"
    :align="item.align || 'center'"
    :min-width="item.width"
  >
    <template v-slot="scope">
      <td-content :item="item" :data="scope.row"></td-content>
    </template>
  </u-table-column>

  <u-table-column
    v-else
    show-overflow-tooltip
    :prop="item.prop"
    :label="item.label"
    :fixed="item.fixed"
    :align="item.align || 'center'"
    :min-width="item.width"
  ></u-table-column>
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
        }
      },
      render() {
        var $table = this.getTable(this);
        var node = this.data;
        var popName = this.item.prop;
        return $table.$scopedSlots[popName]
          ? $table.$scopedSlots[popName]({ data: node, item: this.item })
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