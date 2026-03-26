# Gradle 双轨迁移说明

当前仓库后端已切换为 **Gradle 多模块**（已移除 Maven `pom.xml`）。

## 已新增文件

- `settings.gradle`
- `build.gradle`
- `gradle.properties`
- `ruoyi-admin/build.gradle`
- `ruoyi-common/build.gradle`
- `ruoyi-framework/build.gradle`
- `ruoyi-generator/build.gradle`
- `ruoyi-quartz/build.gradle`
- `ruoyi-system/build.gradle`

## 本机首次使用

本仓库已自带 Gradle Wrapper，无需安装全局 `gradle`。

## 常用命令

- 全量构建（Windows）：`.\gradlew.bat clean build`
- 启动后端：`.\gradlew.bat :ruoyi-admin:bootRun`
- 打包后端：`.\gradlew.bat :ruoyi-admin:bootJar`

## 说明

- 详细部署运行步骤见：`docs/部署运行-Gradle.md`
