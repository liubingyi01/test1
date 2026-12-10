<template>
    <div class="scrollResponseContent">
        <!-- 顶部搜索栏 -->
        <bw-search :cols="searchList" :model="modelSlice" :foldNum="2" :fold="true" @search="searchTitle">
            <template #btns>
                <el-button size="small" v-permission="'capacityUpperLimit'" @click="capacityUpperLimit"
                    type="primary">容量设置</el-button>
                <el-button size="small" v-permission="'log_calcAnalysis'" @click="calcAnalysis"
                    type="primary">统计分析</el-button>
                <el-button size="small" v-permission="'log_backup'" @click="backup" type="primary">备份</el-button>
                <el-button size="small" v-permission="'log_excel'" @click="exp" type="primary">导出</el-button>
            </template>
        </bw-search>
        <!-- 表格展示数据 -->

        <bw-table class="content" :cols="tableList" ref="table" :pageSize="15" url="/sys/log/load.do" :where="where" height="100%" 
        :selectEcho="true" />

        <bw-popup :width="1100" title="统计分析" :model.sync="popSearchModel" :show.sync="show">
            <template #customize>
                <bw-search :cols="popSearch" :model="popSearchModel" :foldNum="1" @search="search"></bw-search>
                <el-tabs v-model="activeName">
                    <el-tab-pane label="日志列表" name="first">
                        <bw-table :cols="popList" :select="false" ref="tableUser" :pageSize="10" url="/sys/log/queryListInfo.do"
                            :where="whereListInfo" :height="300"></bw-table>
                    </el-tab-pane>
                    <el-tab-pane label="统计一览图" name="second">
                        <div class="echartPop" ref="echartPop"></div>
                    </el-tab-pane>
                </el-tabs>
            </template>
        </bw-popup>

        <bw-popup :show.sync="showCapacity" title="容量设置" :width="30" :model.sync="capacityModel">
            <div class="d-flex ai-center jc-end">
                <el-button size="small" @click="showCapacity = false">取消</el-button>
                <el-button type="primary" size="small" @click="saveCapacity">确认</el-button>
            </div>
            <bw-form :cols="capacityCols" :model.sync="capacityModel" ref="capacity"></bw-form>
        </bw-popup>
    </div>
</template>

<script>
import { backup, excel, updateCap, checkCap, queryChartInfo } from '@/api/log';
import { formatDate, asyncExport, loadingPop } from "@/utils/auth";
import { searchList, tableList, popList, popSearch, capacityCols, echartRnderFn } from "./custom"
import { systemLogWarning } from "@/config"
import * as echarts from "echarts"
import templateVue from "@/mixins/template.vue"
export default {
  extends: templateVue,
    data() {
        return {
            show: false,
            count: 0,
            modelSlice: {
                operatorTime: [formatDate('yyyy-MM-dd', new Date()), formatDate('yyyy-MM-dd', new Date())],
                operatorTimeBegin: formatDate('yyyy-MM-dd', new Date()),
                operatorTimeEnd: formatDate('yyyy-MM-dd', new Date()),
                riskLevel: ""
            },
            capacityCols,
            searchList, tableList, popList, popSearch,
            whereListInfo: {},
            where: {
                operatorTimeBegin: formatDate('yyyy-MM-dd', new Date()),
                operatorTimeEnd: formatDate('yyyy-MM-dd', new Date()),
            },
            popData: [],
            activeName: 'first',
            popCount: 0,
            popSearchModel: {},
            tableData: [],
            // 搜索事件顶部
            model: {},
            type: false,
            showCapacity: false,
            capacityModel: {}
        }
    },
    methods: {
        // 容量检测
        checkCap() {
            checkCap().then((res) => {
                if (res.msg && res.code == 0) {
                    if (res.msg.indexOf('上限') != -1) {
                        this.$message.info(res.msg);
                    } else {
                        this.$message.error(res.msg);
                    }
                }
            });
        },
        capacityUpperLimit() {
            this.showCapacity = true
        },
        saveCapacity() {
            this.$refs.capacity.verify().then(() => {
                updateCap(this.capacityModel).then(res => {
                    this.$message.success(res.msg);
                    this.showCapacity = false;
                });
            });
        },
        searchTitle(val) {
            if (val.operatorTime && val.operatorTime[0] && val.operatorTime[1]) {
                val.operatorTimeBegin = val.operatorTime[0];
                val.operatorTimeEnd = val.operatorTime[1];
            }else{
                val.operatorTimeBegin = "";
                val.operatorTimeEnd = "";
            }
            delete val.operatorTime;
            this.where = val
            this.type = true;
            this.$refs.table.init()
        },
        // 开启统计分析弹窗
        calcAnalysis() {
            this.show = true;
            this.fetchPopup();
            this.initEchart()
        },
        // 初始化图表数据
        async initEchart() {
            await this.$nextTick();
            let res = await queryChartInfo(this.popSearchModel);
            var myChart = echarts.init(this.$refs.echartPop);
            myChart.clear();
            let option = echartRnderFn(res)
            myChart.resize();
            myChart.setOption(option);
        },
        // 初始化表格数据
        fetchPopup() {
            this.whereListInfo = Object.assign({}, this.popSearchModel);
            this.$nextTick(() => { this.$refs.tableUser.init() })
        },
        search() { 
            this.fetchPopup()
            this.initEchart()
        },

        exp() {
            // 导出事件
            this.$confirm('是否确认导出？', "提示信息").then(() => {
                const model = { ...this.where };
                delete model.operatorTime
                const loading = loadingPop('文件正在下载中...');
                excel(model).then((res) => {
                    asyncExport(res, loading);
                    this.$message.success('导出成功');
                })
            })
        },

        backup() {
            // 备份事件
            this.$confirm('确定要备份吗？（温馨提示：默认备份前3个月数据！）', "提示信息").then(() => {
                backup({}).then((res) => {
                    this.$message.success(res.msg);
                });
            })
        },
        async warningLog(){
            const time = new Date(new Date().setDate(new Date().getDate() - 90))
            const filterModel = {
                // 近期90天
                operatorTimeBegin: formatDate('yyyy-MM-dd', time),
                operatorTimeEnd: formatDate('yyyy-MM-dd', new Date()),
                // 高风险日志
                riskLevel: "1",
            }
            const res = await this.$Post("/sys/log/load.do", filterModel)
            if(res.data && res.data.items.length){
                await this.$confirm("当前系统最近90天存在高风险日志数据，是否查看?", "提示")
                this.modelSlice = filterModel
                this.searchTitle({ ...this.modelSlice })
                this.$message.success("已帮您筛选出近90天内的全部高风险日志数据")
            }
        }
    },
    mounted() {
        this.checkCap();
        this.$refs.table.init();
        // 校验是否预警日志
        systemLogWarning && this.warningLog();
    }
    
}
</script>

<style lang='scss' scoped>
.content {
    width: 100%;
    height: calc(100% - 50px);
}
.echartPop {
    width: 1100px;
    height: 400px;
}
</style>
