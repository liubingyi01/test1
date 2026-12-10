// vue.config.js配置
const path = require('path')

const packageName = require('./package.json').name;

const time = new Date().getTime();

const px2rem = require('postcss-px2rem')

// 配置基本大小
const postcss = px2rem({
  // 基准大小 baseSize，需要和rem.js中相同
  remUnit: 16
})

// gzip压缩插件
const CompressionWebpackPlugin = require('compression-webpack-plugin')

const WebpackObfuscator = require("webpack-obfuscator");

// 图形化打包详情
// const BundleAnalyzer = require('webpack-bundle-analyzer').BundleAnalyzerPlugin

function resolve(dir) {
  return path.join(__dirname, dir)
}

module.exports = {
  // 是否触发eslint检查
  lintOnSave: false,
  publicPath: '/',
  // 打包文件的出口
  outputDir: 'dist',
  // 放置生成的css和js和img和fonts的目录
  assetsDir: 'static',
  // 存放index.html模板的路径
  indexPath: 'index.html',
  productionSourceMap: false,
  runtimeCompiler: true,
  chainWebpack: config => {

    // 移除prefetch插件，避免加载多余的资源
    config.plugins.delete('prefetch')

    // 定义文件夹的路径
    config.resolve.alias
      .set('@', resolve('src'))
      .set('~', resolve('.'))

    // 压缩图片
    const imagesRule = config.module.rule('images')
    imagesRule.uses.clear()
    imagesRule.use('file-loader')
      .loader('url-loader')
      .options({
        limit: 10240,
        // 必须为 false：否则 require('*.png') 返回的是模块对象 { default: url }
        // 而不是 URL 字符串，模板里 :src="require(...)" 会渲染成 "[object Object]" 导致图片裂开
        // （Vue CLI 默认配置本就带有 esModule: false，此处重写 rule 时不可省略）
        esModule: false,
        fallback: {
          loader: 'file-loader',
          options: {
            outputPath: 'static/images',
            esModule: false
          }
        }
      })

    // 压缩响应的app.json返回的代码压缩
    // config.optimization.minimize(true)

    // 生产环境配置
    if (process.env.NODE_ENV === 'production') {

      

      // 代码压缩去除console.log
      config.optimization.minimizer('terser').tap((args) => {
        args[0].terserOptions.compress.drop_console = true;
        args[0].terserOptions.compress.drop_debugger = true;
        return args;
      });
      // config.plugin('preload').tap(() => [{
      //   rel: 'preload',
      //   include: 'initial',
      //   fileBlacklist: [/\.map$/, /hot-update\.js$/, /runtime\..*\.js$/],
      // }, ]);
    }

    // config.when(process.env.NODE_ENV !== 'development',
    //   config => {
    //     config
    //       .plugin('ScriptExtHtmlWebpackPlugin')
    //       .after('html')
    //       .use('script-ext-html-webpack-plugin', [{
    //         inline: /runtime\..*\.js$/
    //       }])
    //       .end()
    //     config
    //       .optimization.splitChunks({
    //         chunks: 'all',
    //         cacheGroups: {
    //           libs: {
    //             name: 'chunk-libs',
    //             test: /[\\/]node_modules[\\/]/,
    //             priority: 10,
    //             chunks: 'initial' // only package third parties that are initially dependent
    //           },
    //           elementUI: {
    //             name: 'chunk-elementUI', // split elementUI into a single package
    //             priority: 20, // the weight needs to be larger than libs and app or it will be packaged into libs or app
    //             test: /[\\/]node_modules[\\/]_?element-ui(.*)/ // in order to adapt to cnpm
    //           },
    //           commons: {
    //             name: 'chunk-commons',
    //             test: resolve('src/components'), // can customize your rules
    //             minChunks: 3, //  minimum common number
    //             priority: 5,
    //             reuseExistingChunk: true
    //           },
    //           styles: {
    //             name: 'styles',
    //             test: /\.(sa|sc|c)ss$/,
    //             chunks: 'all',
    //             enforce: true
    //           },
    //         }
    //       })
    //     // https:// webpack.js.org/configuration/optimization/#optimizationruntimechunk
    //     config.optimization.runtimeChunk('single')
    //   }
    // )
  },
  // webpack的配置
  configureWebpack: config => {
    // config.output.filename = `[name].${time}.js`
    // config.output.chunkFilename = `[name].${time}.js`
    // 开启gzip压缩
    if(process.env.NODE_ENV !== 'development'){
      // config.plugins.push(
      //   new CompressionWebpackPlugin({
      //     filename: info => {
      //       return `${info.path}.gz${info.query}`
      //     },
      //     algorithm: 'gzip',
      //     threshold: 10240, // 只有大小大于该值的资源会被处理 10240
      //     test: /\.js$|\.html$|\.css/, //匹配文件名
      //     // test: new RegExp('\\.(' + ['js'].join('|') + ')$'),
      //     minRatio: 0.8, // 只有压缩率小于这个值的资源才会被处理
      //     deleteOriginalAssets: false // 删除原文件
      //   }),
      // )

      config.plugins.push(
        new WebpackObfuscator({
          // 旋转字符串数组，增加混淆难度
          rotateUnicodeArray: true,
          // 启用字符串数组混淆
          stringArray: true,
          stringArrayThreshold: 0.2,
          // 空格不进行加密
          reservedStrings: [" "],
        })
        // new WebpackObfuscator(
        //   {
        //     // 旋转字符串数组，增加混淆难度
        //     rotateStringArray: true,

        //     // 启用字符串数组混淆
        //     stringArray: true,

        //     // 字符串数组被混淆的阈值（0~1），越高越多字符串被混淆
        //     stringArrayThreshold: 0.75,

        //     // 启用控制流扁平化，增加代码逻辑复杂度
        //     controlFlowFlattening: true,

        //     // 控制流扁平化的阈值
        //     controlFlowFlatteningThreshold: 0.75,

        //     // 注入死代码，增加反编译难度
        //     deadCodeInjection: true,

        //     // 死代码注入的比例（0~1）
        //     deadCodeInjectionThreshold: 0.4,

        //     // 重命名全局变量，增加代码难度
        //     renameGlobals: false,

        //     reservedStrings: [" "],

        //     // 其他可选项可以根据需要添加
        //     // 例如：ignoreRequireImports: false,
        //   },
        //   // 可以排除不混淆的文件（数组为空表示全部混淆）
        //   []
        // )
      )
    }
    

    // 展示打包图形化信息
    // config.plugins.push(
    //   new BundleAnalyzer()
    // )
  },
  css: {
    // 定义全局scss无需引入即可使用
    extract: true,
    requireModuleExtension: true,
    sourceMap: false,
    loaderOptions: {
      postcss: {
        plugins: [
          postcss
        ]
      },
      scss: {
        prependData: `@import "@/assets/systemcss/config.scss";`,
        // Dart Sass 1.80+ 会把 mix()/darken() 等全局内建函数与 @import 标记为弃用警告，
        // 老项目 theme 文件仍在用，这里统一静默，避免 serve/build 输出刷屏
        sassOptions: {
          quietDeps: true,
          silenceDeprecations: [
            'import',
            'global-builtin',
            'color-functions',
            'legacy-js-api'
          ]
        }
      },
    }
  },
  configureWebpack: {
    output: {
      filename : `[name].${time}.js`,
      chunkFilename : `[name].${time}.js`,
      library: `${packageName}-[name]`,
      libraryTarget: 'umd',
      jsonpFunction: `webpackJsonp_${packageName}`,
    }
  },
  // 需要gzip压缩的文件
  devServer: {
    // host: 'localhost',
    port: 18082, // 端口号
    open: false, // 配置自动启动浏览器
    headers:{
      'Access-Control-Allow-Origin': '*' // 允许跨域
    },
    // before(app, server) {
    //   app.get(/.*.(js)$/, (req, res, next) => {
    //     req.url = req.url + '.gz'
    //     res.set('Content-Encoding', 'gzip')
    //     next()
    //   })
    // },
    proxy: {
      '/api': {
        target: "http://127.0.0.1:15052",
        changeOrigin: true,
        // 去掉 /api 前缀再转发给网关：
        // 网关(15052)的路由规则是 /doLogin**、/sys/**、/application/** 等，
        // 不带 /api 前缀；若不重写，请求 /api/doLogin.do 会导致网关无匹配路由返回 404。
        pathRewrite: {
          '^/api': '',
        },
      },
    },
  }
}