# 本地开发：验证码 / 登录接口异常排查

## 必须先启动（顺序）

1. **PostgreSQL**（与 `application-druid.yml` 中库名、账号一致）
2. **Redis**（默认 `127.0.0.1:6379`，无密码；验证码会写入 Redis，未启动会 **500**）
3. **若依后端** `ruoyi-admin` → `RuoYiApplication`，端口 **`8081`**（见根目录 `application.yml`）
4. 再 **`npm run dev`** 打开前端（默认 **http://localhost:5173**，Vite 会把 `/dev-api` 代理到 `http://127.0.0.1:8081`）

> 若以前用 `http://localhost:80`，请改访问 **5173**；`npm run dev` 若退出码为 1，请看终端红色报错（多为端口占用）。

## 自检

- 浏览器直接访问：<http://127.0.0.1:8081/captchaImage>  
  - 应返回 **JSON**（含 `img`、`uuid`），不是 404/500。
- 终端里若出现 `http proxy error` + `ECONNREFUSED`：说明 **8081 上没有后端**，先启动 Java。
- 若 captcha 仍 **500**：看后端控制台堆栈，多为 **Redis 连不上** 或 **数据库连不上**。

## 环境变量

`.env.development` 里 **`VITE_APP_BASE_API` 等号两边不要加空格**，否则请求可能变成 `/captchaImage`（无 `/dev-api` 前缀），代理不生效。
