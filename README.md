# med-backend · 慢病管理与随访平台后端

Spring Boot 3 + MyBatis + MySQL 8 + Redis 7 的后端骨架，已完成统一响应、全局异常、登录鉴权、跨域与接口文档，
业务模块（档案、指标、随访、预警、宣教）按 `module` 目录继续扩展。

## 环境要求

| 工具 | 版本 | 说明 |
|---|---|---|
| JDK | 17+ | `java -version` 确认 |
| Maven | 3.9+ | 或使用 IDEA 内置 Maven |
| Docker | 24+ | 用于起 MySQL 与 Redis；已装本机 MySQL 可跳过 |
| MySQL | 8.0 | 端口 3306 |
| Redis | 7 | 端口 6379 |

## 快速开始

```bash
# 1. 启动中间件（首次启动会自动建库建表并写入病种/医生基础数据）
cp .env.example .env
docker compose up -d
docker compose ps          # 等 mysql 变成 healthy

# 2. 启动后端（默认 local 环境）
mvn spring-boot:run

# 3. 验证
curl http://localhost:8080/api/health
# 打开接口文档：http://localhost:8080/swagger-ui.html
```

首次启动会自动写入 6 个演示账号（密码统一 `123456`）：

| 账号 | 姓名 | 角色 |
|---|---|---|
| admin | 系统管理员 | ADMIN |
| huangdeliang | 黄德亮 | DOCTOR |
| tangxin | 唐鑫 | NURSE |
| yangtao | 杨涛 | NURSE |
| jiangqiyang | 蒋齐洋 | ADMIN |
| ph | 公卫演示 | PH |

> 若数据库此前已初始化过（`sys_user` 里还是旧账号），执行一次：
> `docker compose exec mysql mysql -umed -pmed123456 med_cdm -e "UPDATE sys_user SET username='admin', real_name='系统管理员', role_code='ADMIN', team_name='管理组' WHERE username='yonghuasong';";` 或者 `docker compose down -v` 重建。

登录示例：

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"123456"}'
```

## 目录结构

```
src/main/java/com/med/
├─ MedApplication.java          启动类（@MapperScan）
├─ common/                      统一响应、错误码、分页、全局异常
├─ config/                      跨域、拦截器注册、OpenAPI
├─ security/                    JWT 签发校验、登录上下文、拦截器
├─ module/
│   ├─ auth/                    登录/当前用户/退出
│   ├─ system/                  系统用户（登录用）
│   └─ health/                  健康检查
└─ bootstrap/                   演示账号初始化

src/main/resources/
├─ application.yml              公共配置（全部走环境变量，带默认值）
├─ application-local.yml        本地：SQL 日志、Swagger 开启
├─ application-prod.yml         生产：关闭文档、降低日志
└─ mapper/                      MyBatis XML（业务模块使用）

docker/mysql/init/              MySQL 初始化 SQL（建表 + 基础数据）
```

## 环境变量

全部有默认值，本地不改也能跑；部署时用环境变量覆盖即可（见 `.env.example`）。

| 变量 | 默认值 | 说明 |
|---|---|---|
| `DB_HOST` / `DB_PORT` | localhost / 3306 | MySQL 地址 |
| `DB_NAME` | med_cdm | 库名 |
| `DB_USER` / `DB_PASSWORD` | med / med123456 | 业务库账号 |
| `REDIS_HOST` / `REDIS_PORT` | localhost / 6379 | Redis 地址 |
| `JWT_SECRET` | 内置开发密钥 | **生产必须替换**，长度 ≥ 32 字节 |
| `JWT_EXPIRE` | 7200 | token 有效期（秒） |
| `CORS_ORIGINS` | http://localhost:5173 | 允许的前端源，多个用逗号分隔 |
| `SPRING_PROFILES_ACTIVE` | local | local / prod |

## 接口约定

统一响应体：

```json
{ "code": 0, "message": "成功", "data": {} }
```

- `code = 0` 成功；其余为业务错误码（40000 参数错误、40100 未登录、40300 无权限、50000 业务失败、50001 系统异常）。
- 除 `/api/health`、`/api/auth/login`、Swagger 相关路径外，所有 `/api/**` 都需要请求头 `Authorization: Bearer <token>`。
- 新增业务模块时：在 `module/<模块>/` 下建 `controller / service / mapper / entity / dto / vo`，
  Mapper 接口放在 `module/**/mapper`，XML 放 `resources/mapper/`。

## 团队

| 姓名 | 角色 | GitHub |
|---|---|---|
| 雍华松 | 项目经理 / CCB 主席（后端，仓库所有者） | [@0721master-yhs](https://github.com/0721master-yhs) |
| 黄德亮 | 系统分析师（后端，随访执行 / 用药管理） | [@xxiaoshuaii](https://github.com/xxiaoshuaii) |
| 唐鑫 | 软件工程师（全栈，指标记录 / 预警干预） | [@sing799](https://github.com/sing799) |
| 杨涛 | 测试工程师（前端，健康教育 / 前端公共层 / 测试） | [@1saber1111](https://github.com/1saber1111) |
| 蒋齐洋 | 配置管理员（后端，公共基础 / 配置部署） | [@yangwenli291](https://github.com/yangwenli291) |

分支约定：`main` 只放可演示版本（已加保护，必须走 PR），日常开发在 `dev`，个人用 `feature/Fx-xx-名称`。

## 自检脚本

每次改完接口都跑一遍冒烟测试，覆盖健康检查、登录鉴权、档案分页、建档、校验与边界：

```powershell
# 后端已启动的前提下
powershell -ExecutionPolicy Bypass -File scripts\smoke-test.ps1
```

输出 `RESULT: N passed, 0 failed` 才算通过。注意：脚本每跑一次会真实创建一条名为「冒烟测试xxxx」的患者，
测试完可用下面 SQL 清理（或保留作为演示数据）：

```sql
DELETE pd FROM patient_disease pd JOIN patient p ON p.id = pd.patient_id
 WHERE p.name LIKE '冒烟测试%';
DELETE FROM patient WHERE name LIKE '冒烟测试%';
```

## 数据库升级（已有库）

`docker/mysql/init/01-schema.sql` 只对**新建库**生效：`CREATE TABLE IF NOT EXISTS` 不会给已存在的表追加新列，
因此后续功能新增的列需要执行增量脚本，否则接口会出现 `Unknown column ...` 的 500。

| 脚本 | 用途 |
|---|---|
| `sql/alter_2026-12-09.sql` | 补齐 F2/F6 新增列（`health_metric` 3 列、`alert` 5 列），可重复执行 |

```bash
# 已有库升级（一次即可，脚本幂等）
mysql -h127.0.0.1 -P3306 -uroot -p med_cdm < sql/alter_2026-12-09.sql
```

> 约定：以后每次改表结构，除更新 `01-schema.sql` 外，**必须**同时提供 `sql/alter_<日期>.sql`，
> 并在本节登记，保证老环境可平滑升级。

## 发布基线与 tag

| tag | 说明 |
|---|---|
| `v1.0.0` | 结项前稳定版基线：`main` 分支快照，功能 35 项 + 公共基础，冒烟 147 条全过 |

打 tag 规则：只在 `main` 上打；tag 名与《配置管理计划书》一致（`v主版本.次版本.修订号`）；
发布前需确认 `main` 与 `dev` 的 git tree 一致、冒烟通过。

## 常见问题

- **启动报 `Communications link failure`**：MySQL 未起或端口被占用，先 `docker compose ps` 看状态。
- **端口被占用**：改 `.env` 里 `SERVER_PORT` / `DB_PORT`，或停掉占用进程。
- **中文乱码**：确认数据库 `utf8mb4`，连接串已带 `characterEncoding=utf8`；`docker compose down -v` 后重建可重置。
- **想清空重来**：`docker compose down -v` 删除数据卷，再 `up -d` 会重新执行初始化脚本。
