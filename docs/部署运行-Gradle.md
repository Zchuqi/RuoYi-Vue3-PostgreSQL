# 后台管理系统（Gradle）部署与运行

本文档适用于本仓库后端已切换为 **Gradle 多模块** 的情况（已移除 Maven `pom.xml`）。

## 1. 环境准备

- **JDK**：建议 17（你本机当前就是 17，也可运行）；项目源码兼容 Java 8 语法目标。
- **PostgreSQL**：需提前安装并创建数据库。
- **Redis**：需提前启动。
- **Node.js + Yarn**：用于前端（`ruoyi-ui-vue3`）。

## 2. 初始化数据库

- 按 `sql/` 下脚本顺序执行（你目前常用的是 `sql/第一步-postgresql.sql`）。

## 3. 配置后端

修改：
- `ruoyi-admin/src/main/resources/application.yml`
- `ruoyi-admin/src/main/resources/application-druid.yml`（数据源）

确保 PostgreSQL 与 Redis 连接信息正确。

## 4. 启动后端（Gradle bootRun）

在仓库根目录执行：

```powershell
cd D:\ruoyi\RuoYi-Vue3-PostgreSQL
.\gradlew.bat :ruoyi-admin:bootRun
```

如果需要指定 profile：

```powershell
.\gradlew.bat :ruoyi-admin:bootRun --args="--spring.profiles.active=dev"
```

## 5. 打包后端（生成可部署 jar）

```powershell
cd D:\ruoyi\RuoYi-Vue3-PostgreSQL
.\gradlew.bat clean :ruoyi-admin:bootJar
```

产物位置通常在：
- `ruoyi-admin/build/libs/ruoyi-admin.jar`

运行 jar：

```powershell
java -jar .\ruoyi-admin\build\libs\ruoyi-admin.jar
```

## 6. 启动前端（开发模式）

```powershell
cd D:\ruoyi\RuoYi-Vue3-PostgreSQL\ruoyi-ui-vue3
yarn
yarn dev
```

浏览器访问通常为：
- `http://localhost:5173`

## 7. 构建前端（生产包）

```powershell
cd D:\ruoyi\RuoYi-Vue3-PostgreSQL\ruoyi-ui-vue3
yarn build:prod
```

生成的静态资源在 `ruoyi-ui-vue3/dist/`，可交给 Nginx/静态服务器部署。

