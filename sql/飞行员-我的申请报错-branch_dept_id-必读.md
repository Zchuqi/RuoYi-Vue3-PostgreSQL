# 飞行员打开「我的申请」报错：`column "branch_dept_id" does not exist`

## 原因（不是代码问题）

当前连接到的 **PostgreSQL 库**里，表 `flight_application` 是**旧结构**，缺少字段：

- `branch_dept_id`
- `root_dept_id`

程序里的 MyBatis 已按**新结构**查询这两列，所以一打开列表就会报错。

> `CREATE TABLE IF NOT EXISTS` **不会**在表已经存在时自动加新列，所以只跑过旧版建表脚本时，必须再执行一次 **ALTER**。

## 你要做的事

1. 打开 **`application-druid.yml`**（或你实际用的数据源配置），确认 **url 里的库名**（例如 `jdbc:postgresql://127.0.0.1:5432/你的库名`）。
2. 用 **同一个库**，在 pgAdmin / DBeaver / psql 里执行下面脚本（或整文件）：

**文件路径：** `sql/flight_approval_two_level_migration.sql`

**最少只需这几句也能消除当前报错：**

```sql
ALTER TABLE flight_application ADD COLUMN IF NOT EXISTS branch_dept_id BIGINT;
ALTER TABLE flight_application ADD COLUMN IF NOT EXISTS root_dept_id BIGINT;
ALTER TABLE approval_history ADD COLUMN IF NOT EXISTS approval_step VARCHAR(32);
```

3. 执行成功后 **重启 Java 后端**，飞行员再进「我的申请」即可。

## 若执行 ALTER 仍报错

- 确认没有在**另一个数据库**里执行（库名与 JDBC 不一致最常见）。
- 若提示表不存在，请先执行 `sql/flight_approval_tables.sql` 建表。
