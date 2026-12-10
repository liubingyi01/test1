<script>
export default {
  name: 'searchItem',
  props: {
    item: {
      required: true,
    },
    data: {
      required: true,
    },
  },
  render() {
    const $search = this.getSearch(this);
    const node = this.item;
    const popName = this.item.prop;
    return $search.$scopedSlots[popName] ? $search.$scopedSlots[popName]({ name: node.prop, data: this.data }) : '';
  },
  methods: {
    getSearch(e) {
      if (e && e.$el && e.isPop == false) {
        return e;
      }
      return this.getSearch(e.$parent);
    },
  },
};
</script>
