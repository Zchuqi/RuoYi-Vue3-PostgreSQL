import vue from '@vitejs/plugin-vue'

import createAutoImport from './auto-import'
import createSvgIcon from './svg-icon'
// 压缩插件文件缺失，先临时关闭以保证本地开发正常运行
// import createCompression from './compression'
import createSetupExtend from './setup-extend'

export default function createVitePlugins(viteEnv, isBuild = false) {
  const vitePlugins = [vue()]
  vitePlugins.push(createAutoImport())
  vitePlugins.push(createSetupExtend())
  vitePlugins.push(createSvgIcon(isBuild))
  // 仅打包时才需要压缩，且当前项目缺少对应文件，先注释掉
  // if (isBuild) {
  //   vitePlugins.push(...createCompression(viteEnv))
  // }
  return vitePlugins
}
