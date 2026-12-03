'use strict'
const path = require('path')

function resolve(dir) {
  return path.join(__dirname, dir)
}

const CompressionPlugin = require('compression-webpack-plugin')

const name = process.env.VUE_APP_TITLE || 'IntelliLearn Administration' // Page title

const baseUrl = process.env.VUE_APP_DEV_API || 'http://localhost:18081' // Backend interface

const port = process.env.port || process.env.npm_config_port || 80 // port

// vue.config.js Configuration instructions
//Official vue.config.js Reference documentation https://cli.vuejs.org/zh/config/#css-loaderoptions
// Here are only some of them，Specific configuration reference document
module.exports = {
  // Deployment in production environment and development environment URL。
  // By default，Vue CLI will assume that your application is deployed at the root of a domain name
  // e.g. https://www.ruoyi.vip/。If the application is deployed on a sub-path，You need to specify this subpath with this option。e.g.，If your application is deployed on https://www.ruoyi.vip/admin/，then set baseUrl for /admin/。
  publicPath: process.env.NODE_ENV === "production" ? "/" : "/",
  // in npm run build or yarn build hours ，Directory name of the generated file（To reconcile The production environment path of baseUrl is consistent）（Default dist）
  outputDir: 'dist',
  // Output directory for generated JavaScript, stylesheets, images, and fonts.
  assetsDir: 'static',
  // If you dont need a production environment source map，This can be set to false to speed up production environment construction。
  productionSourceMap: false,
  transpileDependencies: ['quill'],
  // webpack-dev-server Related configuration
  devServer: {
    host: '0.0.0.0',
    port: port,
    open: true,
    proxy: {
      // detail: https://cli.vuejs.org/config/#devserver-proxy
      '/dev-api': {
        target: baseUrl,
        changeOrigin: true,
        pathRewrite: {
          '^/dev-api': ''
        }
      },
      // springdoc proxy
      '^/v3/api-docs/(.*)': {
        target: baseUrl,
        changeOrigin: true
      }
    },
    disableHostCheck: true
  },
  css: {
    loaderOptions: {
      sass: {
        sassOptions: { outputStyle: "expanded" }
      }
    }
  },
  configureWebpack: {
    name: name,
    resolve: {
      alias: {
        '@': resolve('src')
      }
    },
    plugins: [
      // http://doc.ruoyi.vip/ruoyi-vue/other/faq.html#Use gzip Decompress static files
      new CompressionPlugin({
        cache: false,                                  // Disable file caching
        test: /\.(js|css|html|jpe?g|png|gif|svg)?$/i,  // Compressed file format
        filename: '[path][base].gz[query]',            // Compressed file name
        algorithm: 'gzip',                             // Use gzip Compression
        minRatio: 0.8,                                 // Compression ratio，less than 80% files will not be compressed
        deleteOriginalAssets: false                    // Delete original files after compression
      })
    ],
  },
  chainWebpack(config) {
    config.plugins.delete('preload') // TODO: need test
    config.plugins.delete('prefetch') // TODO: need test

    // set svg-sprite-loader
    config.module
      .rule('svg')
      .exclude.add(resolve('src/assets/icons'))
      .end()
    config.module
      .rule('icons')
      .test(/\.svg$/)
      .include.add(resolve('src/assets/icons'))
      .end()
      .use('svg-sprite-loader')
      .loader('svg-sprite-loader')
      .options({
        symbolId: 'icon-[name]'
      })
      .end()

    config.when(process.env.NODE_ENV !== 'development', config => {
          config
            .plugin('ScriptExtHtmlWebpackPlugin')
            .after('html')
            .use('script-ext-html-webpack-plugin', [{
            // `runtime` must same as runtimeChunk name. default is `runtime`
              inline: /runtime\..*\.js$/
            }])
            .end()

          config.optimization.splitChunks({
            chunks: 'all',
            cacheGroups: {
              libs: {
                name: 'chunk-libs',
                test: /[\\/]node_modules[\\/]/,
                priority: 10,
                chunks: 'initial' // only package third parties that are initially dependent
              },
              elementUI: {
                name: 'chunk-elementUI', // split elementUI into a single package
                test: /[\\/]node_modules[\\/]_?element-ui(.*)/, // in order to adapt to cnpm
                priority: 20 // the weight needs to be larger than libs and app or it will be packaged into libs or app
              },
              commons: {
                name: 'chunk-commons',
                test: resolve('src/components'), // can customize your rules
                minChunks: 3, //  minimum common number
                priority: 5,
                reuseExistingChunk: true
              }
            }
          })
          config.optimization.runtimeChunk('single')
    })
  }
}
