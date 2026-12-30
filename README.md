# 魔识 · JavaEE 8 互动答题与素材管理

JavaEE 课程设计（期末大作业）主工程，仓库按 Maven 标准布局组织在根目录：技术栈为 **JDK 11 + JavaEE 8（`javax.servlet.*`）+ Tomcat 9 + JSP/JSTL + Servlet → Service → DAO 分层 + 原生 JDBC + MySQL 8+**，构建产物为 `target/moshi.war`（上下文路径 `/moshi`）。

| 项 | 内容 |
| --- | --- |
| 课程 | JavaEE 程序设计 · 课程设计（期末大作业） |
| 选题 | 魔识 —— 在线答题、排行榜、积分任务、素材库与 AI 出题演示 |
| 抽题编号 | 待补充（按课程设计任务书填写） |
| 作者 | 王文冉 · 学号 24110741089 · 24 软工 2 班 |
| 课程设计仓库 | `https://github.com/yelin-05/javaee-cd-2026-24110741089-wangwenran`（远端名 `kcsj`） |
| 迁移来源 | 原选题仓库 `https://github.com/yelin-05/javaee-cd-2026-24110741089-wangwenran-topic`（保留完整提交历史，未改动；2026-12-30 为给课程设计仓库让出名称而改名） |

## 项目预览

| 首页与功能入口 | 答题中心 |
| :---: | :---: |
| [![魔识首页：答题、任务、素材库与排行榜入口](docs/screenshots/01-home.png)](docs/screenshots/01-home.png) | [![答题中心：五个知识分区与三档难度](docs/screenshots/03-quiz-picker.png)](docs/screenshots/03-quiz-picker.png) |
| **个人中心：资料、答题统计与最近成绩** | **排行榜：总榜与分区榜** |
| [![魔识个人中心](docs/screenshots/09-profile.png)](docs/screenshots/09-profile.png) | [![魔识排行榜](docs/screenshots/08-rank.png)](docs/screenshots/08-rank.png) |

点击图片可查看原始尺寸。`docs/screenshots/` 目录下共 17 张 PNG 截图（`01-home.png` ~ `17-hello.png`，上一段引用的是其中 4 张），以及纯文本证据（`home.html`、`home-headers.txt`、`session-rotation.txt`、`jdk11-home.html`、`jdk11-home-headers.txt`、`jdk11-health.txt`、`jdk11-tomcat-version.txt`）——`.html` / `.txt` 是接口响应抓取记录，不是图片。更多答题、任务、素材上传、大模型 Mock 演示和管理员后台截图见 [`docs/screenshots/`](docs/screenshots/)。

截图有效性复核（可自行复现，结果见 [docs/screenshots/README.md](docs/screenshots/README.md)）：

```powershell
Get-ChildItem docs/screenshots/*.png |
    ForEach-Object { '{0} {1} {2}' -f $_.Name, $_.Length, [System.BitConverter]::ToString((Get-Content -LiteralPath $_.FullName -AsByteStream -TotalCount 8)) }
```

当前结果：17 个 PNG 文件，文件头均为 PNG 魔数 `89-50-4E-47-0D-0A-1A-0A`，单文件 23,306 ~ 145,838 字节（`13-csrf-403.png` 最小、`07-task-claimed.png` 最大）——README 引用的 4 张（`01-home.png`、`03-quiz-picker.png`、`08-rank.png`、`09-profile.png`）与管理员后台截图 `14-admin.png` 都在其中，不是文本文件。

## 功能

- 五分区题库、三档难度、服务端判分、单题限时与速度奖励
- Session 登录、BCrypt 密码摘要、登录后 Session 轮换、账号状态实时校验
- 认证 / 授权 / UTF-8 / CSRF / 安全响应头过滤器
- 成绩入库、总榜与分区榜、个人中心
- 任务进度实时统计、事务 + 行锁 + 唯一键保证奖励只领取一次
- 图片内容校验、UUID 落盘、上传者记录、数据库登记后方可下载
- Mock / OpenAI 兼容真实大模型双通道（默认 Mock，无需密钥即可演示）
- JSP + JSTL + EL，无脚本代码；Servlet → Service → DAO 分层
- `/hello` 课程基础 Servlet 示例与 `/health` 应用 / 数据库健康检查（连库 + 6 张核心业务表可读性探测）

## 环境要求

| 项 | 要求 |
| --- | --- |
| JDK | **11**（构建与运行必须一致；本机验证使用 Temurin 11.0.33） |
| 构建 | Maven Wrapper（`.\mvnw.cmd` / `./mvnw`，无需单独安装 Maven） |
| Web 容器 | Apache Tomcat **9.0.x**（JavaEE 8 / `javax.*`，不要用 Tomcat 10+） |
| 数据库 | MySQL 8.0+（开发环境为 MySQL 9.7），库名 `moshi`，字符集 `utf8mb4` |

> Tomcat 10 及以上使用 Jakarta 命名空间，本项目基于 JavaEE 8，无法直接部署。

## 快速开始

### 1. 初始化数据库

```powershell
mysql -u root -p --default-character-set=utf8mb4 < db/schema-mysql.sql
```

建库建表后，`db/questions*.json`（共 280 道题）与 `db/tasks.json`（5 个任务）会在应用首次启动时由 `DatabaseSeeder` 幂等导入：表为空时写入，非空时跳过（设置 `MOSHI_DB_SEED=false` 可关闭；种子从 classpath 的 `db/` 读取，构建时由 `pom.xml` 复制进 WAR）。演示账号（`admin` / `player01` / `player02`，口令均为 `password`，仅用于本地演示）需手工导入：

```powershell
mysql -u root -p moshi --default-character-set=utf8mb4 < db/data-demo-mysql.sql
```

> `data-demo-mysql.sql` 含公开演示口令，禁止用于公网环境。

### 2. 配置运行参数

数据库账号口令只从**环境变量或 JVM 系统属性**读取，源码中不保存任何口令（`MOSHI_DB_USER` / `MOSHI_DB_PASSWORD` 缺失时启动即报「缺少数据库配置」）：

| 参数 | 读取方式 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `MOSHI_DB_URL` | 环境变量 / `-D` 系统属性 | `jdbc:mysql://localhost:3306/moshi?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai` | JDBC 连接串 |
| `MOSHI_DB_USER` | 环境变量 / `-D` 系统属性 | 无（必填） | 数据库账号 |
| `MOSHI_DB_PASSWORD` | 环境变量 / `-D` 系统属性 | 无（必填） | 数据库口令 |
| `MOSHI_DB_SEED` | 环境变量 / `-D` 系统属性 | 开启 | 设为 `false` 关闭启动时的题库 / 任务种子导入 |
| `moshi.upload.dir` | JVM 系统属性 `-D` | `${user.home}/.moshi/uploads` | 素材上传目录，需可写 |
| `MOSHI_LLM_MODE` | 环境变量 / `-D` 系统属性 | `mock` | 出题通道：`mock`（离线演示）或真实 OpenAI 兼容接口 |
| `MOSHI_LLM_BASE_URL` | 环境变量 / `-D` 系统属性 | `https://api.deepseek.com/v1` | 真实通道接口地址 |
| `MOSHI_LLM_API_KEY` | 环境变量 / `-D` 系统属性 | 空 | 真实通道密钥，不要提交到仓库 |
| `MOSHI_LLM_MODEL` | 环境变量 / `-D` 系统属性 | `deepseek-chat` | 真实通道模型名 |
| `MOSHI_LLM_TIMEOUT_SECONDS` | 环境变量 / `-D` 系统属性 | `30` | 真实通道超时秒数 |

环境变量写法示例（PowerShell）：

```powershell
$env:MOSHI_DB_USER = 'moshi_app'
$env:MOSHI_DB_PASSWORD = '本机设置的密码'
$env:MOSHI_LLM_MODE = 'mock'
```

仓库根的 `.env.example` 是 **docker-compose** 用的变量模板（`MYSQL_ROOT_PASSWORD`、`MOSHI_DB_USER`、`MOSHI_DB_PASSWORD`、`MOSHI_HTTP_PORT`、`MOSHI_CONTEXT_PATH`），复制为 `.env` 后供 `docker compose` 读取；本地 Tomcat 部署请用上面的环境变量或 `-D` 参数。

### 3. 构建

```powershell
# 确认 JDK 版本为 11
java -version
.\mvnw.cmd clean package
```

产物：`target/moshi.war`；测试：`.\mvnw.cmd test`（11 个 JUnit 测试，使用 H2 内存库，不需要 MySQL）。

### 4. 部署运行

把 `target/moshi.war` 复制到 Tomcat 9 的 `webapps/`（或通过 `deploy/` 脚本本地部署），带上述环境变量启动 Tomcat 后访问：

- 首页 `http://localhost:8080/moshi/home`
- 健康检查 `http://localhost:8080/moshi/health`（期望 `{"status":"UP","db":"UP","version":"1.0.0"}`）
- 课程示例 `http://localhost:8080/moshi/hello?name=张三`

详细步骤（独立 Tomcat、端口、日志、验证脚本、Docker 说明与常见问题）见 [`docs/设计/部署说明.md`](docs/设计/部署说明.md)。

## 目录结构

```text
.
├─ pom.xml                  Maven 配置（war 打包，finalName=moshi；db/ 作为资源打入 classpath 的 db/）
├─ mvnw / mvnw.cmd          Maven Wrapper
├─ src/
│  ├─ main/java/com/example/moshi/
│  │  ├─ bootstrap/        DatabaseSeeder（启动时幂等导入题库与任务）
│  │  ├─ dao/ entity/ model/ util/       数据访问、实体、领域模型（QuizRound 等）、工具
│  │  ├─ service/          AuthService、QuizService、TaskService、AssetService、LlmService 等
│  │  └─ web/              servlet/（14 个 Servlet）、filter/（6 个过滤器）、support/（Redirects、SessionIdentity）
│  ├─ main/webapp/         static/ 静态资源、WEB-INF/web.xml、WEB-INF/views/*.jsp（含 views/inc/*.jspf 公共片段）
│  └─ test/                JUnit 5 测试类、H2 测试脚本与 H2 内存库工具
├─ db/                     建库脚本 schema-mysql.sql、演示数据、题库与任务种子 JSON
├─ docs/
│  ├─ 需求/                需求规格说明书
│  ├─ 设计/                架构设计说明书、数据库设计说明书、接口清单、部署说明
│  ├─ 测试/                测试用例集、测试报告、缺陷登记与回归记录、安全自查表与扫描输出
│  └─ screenshots/         真实运行截图与响应记录（17 张 PNG + 7 个文本证据，清单见该目录 README.md）
├─ deploy/                 本地部署与验证脚本、源码安全自查脚本（security-check.ps1）
├─ .github/workflows/      GitHub Actions（构建 + 测试 + WAR 归档）
├─ Dockerfile
├─ docker-compose.yml
├─ .env.example
└─ AI_LOG.md               AI 辅助过程记录
```

> 仓库只保留课程设计交付内容（上表）。实验一至实验八的实验报告、搭档的成绩管理系统副本、2026-12-08 的部署快照（含已构建的 `moshi.war`）等历史材料不随本仓库分发，保存在本地归档与原选题仓库的提交历史中。

## 文档导航

| 文档 | 内容 |
| --- | --- |
| [需求规格说明书](docs/需求/需求规格说明书.md) | 项目背景、干系人、功能需求 FR-01 ~ FR-19（§5.2.1 ~ §5.8.5 逐条编号）、业务规则 R1 ~ R6、数据与接口需求、非功能需求、验收证据与未验证边界 |
| [架构设计说明书](docs/设计/架构设计说明书.md) | 技术基线、分层与包结构、模块划分、过滤器链（编码 → 安全响应头 → CSRF → 会话校验 → 认证 → 授权）、关键流程时序、架构决策 ADR-01 ~ ADR-09、设计边界 |
| [数据库设计说明书](docs/设计/数据库设计说明书.md) | E-R 关系、外键与级联策略（§2.1）、6 张表字段明细、索引与唯一约束、种子数据、事务与并发策略 |
| [接口清单](docs/设计/接口清单.md) | 通用约定、状态码、按功能模块分组的 7 组路由总表（需求编号对应需求文档 §5.x.y）、跨模块需求、过滤器拦截矩阵、13 组接口明细 |
| [部署说明](docs/设计/部署说明.md) | 环境要求、数据库初始化、构建与部署步骤、验证清单、Docker 说明、常见问题 |
| [测试用例集](docs/测试/测试用例集.md) | 13 条自动化用例（含 3 条安全配置回归 + 2 条 `/health` 核心业务表探测）+ 21 条页面 / 部署验收用例、需求追溯矩阵 |
| [测试报告](docs/测试/测试报告.md) | 测试环境、执行结果、通过率统计、未覆盖项、结论与复现步骤 |
| [缺陷登记与回归记录](docs/测试/缺陷登记与回归记录.md) | 15 条真实缺陷的现象、复现、根因、修复与回归证据 |
| [安全自查表](docs/测试/安全自查表.md) | SEC-01 ~ SEC-40 安全与数据合规自查项（SQL 注入、越权、敏感信息、会话、上传、日志、依赖）、2026-12-29 与 2026-12-30 的 6 项整改与未验证边界 |
| [docs/screenshots/README.md](docs/screenshots/README.md) | 截图与文本证据清单：17 张 PNG（文件名、字节数、内容、对应用例）+ 7 个响应记录，含截图有效性校验命令与结果 |
| [AI_LOG.md](AI_LOG.md) | AI 辅助开发过程记录（时间、分级、提示要点、产出、人工修改与验证） |

## 数据库

- 建库建表：`db/schema-mysql.sql`（库 `moshi`，6 张表 `t_user` / `t_question` / `t_score` / `t_task` / `t_user_task` / `t_asset`）
- 演示账号：`db/data-demo-mysql.sql`
- 种子数据：`db/questions.json`（80 题）+ `db/questions-<分区>-<难度>.json`（10 组各 20 题）共 280 题，`db/tasks.json` 5 条任务
- 测试用表结构：`src/test/resources/schema-h2.sql`（H2 内存库）
- 外键策略：`db/schema-mysql.sql` 不定义物理外键（无 `ON DELETE` / `ON UPDATE` 级联），关联列只建索引，一致性由 Service 层与 `status` 软标记保证，详见 [数据库设计说明书](docs/设计/数据库设计说明书.md) §2.1

## AI 工具使用声明

本项目在课程允许范围内使用 AI 编程助手作为**辅助**：用于方案讨论、代码骨架生成、文档草拟与缺陷复盘；所有 AI 产出的内容均经过本人通读、修改与验证，最终以本仓库代码与实测证据为准。

- 使用过程、每次提示要点、AI 产出与人工改动、验证结论：见 [`AI_LOG.md`](AI_LOG.md)
- AI 初稿引入并已修复的问题（Spring Boot 偏离基线、默认口令、会话固定、上传校验、任务并发重复发奖等）见 [缺陷登记与回归记录](docs/测试/缺陷登记与回归记录.md)

## 提交信息规范

- 格式：`类型(范围): 描述`，中文主句写清「改了什么」，例如 `fix(quiz): 修正多选题判分逻辑`、`docs(设计): 接口清单路由总表按功能模块分组`。
- 类型：`feat` / `fix` / `refactor` / `test` / `docs` / `chore`；范围用模块或文档名（`web`、`health`、`dao`、`需求`、`设计`、`AI_LOG` 等）。
- 避免「修复小问题」「fix bug」「update」这类无法回溯的描述；一条提交只做一件事，改代码与改文档按逻辑拆开。
- 历史例外：2026-10 ~ 2026-11 的 4 条早期提交（`Over`、`fixed`×2、`Commit to master`）**不改写**（重写已发布历史会改变提交哈希与远端记录）；自 2026-12-28 起的提交均遵循上述格式，可用 `git log --oneline` 复核。

## 验证状态与已知边界

已验证：`.\mvnw.cmd clean package` 通过（13/13 测试）；`deploy/security-check.ps1` 源码安全扫描 18 项全部 PASS（输出归档在 `docs/测试/安全自查扫描输出.txt`）。JDK 11 + Tomcat 9 + MySQL 真实启动后首页 / 健康检查 / 答题 / 任务 / 素材 / 排行榜 / 管理员后台均正常（证据见 [`docs/screenshots/`](docs/screenshots/)）。

未验证（不作已通过声明）：真实大模型 API 调用、Docker 镜像构建与容器实跑、公网部署、并发压测、数据库断开时 `/health` 返回 503、管理员写操作（后台当前只读）。
