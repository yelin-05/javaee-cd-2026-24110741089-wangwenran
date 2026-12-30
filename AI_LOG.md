# AI_LOG.md —— AI 协作记录

| 项目 | 内容 |
| --- | --- |
| 项目 | 魔识 —— 基于 JavaEE 8 的在线答题、排行榜与积分任务平台 |
| 作者 | 王文冉（学号 24110741089，24 软工 2 班） |
| 仓库 | https://github.com/yelin-05/javaee-cd-2026-24110741089-wangwenran |
| 记录日期 | 2026-11 至 2026-12-30 |
| 所用工具 | VS Code 内的 AI 编程助手（Cline；模型以各次会话实际配置为准） |

> 本日志按课程对 AI 使用的要求如实记录：**时间、分级、目的、提示要点、产出摘要、采纳与修改情况**。
> 分级说明：**L1 自由使用**（样板、脚本、文档框架等低风险辅助）；**L2 须声明**（涉及业务规则、安全、架构、部署的代码或结论，必须人工审查、修改并在报告中声明）；**L3 禁止**（不得让 AI 代替本人决定课程技术基线、不得把未验证的 AI 输出写成已验证结论）。
> 说明：各阶段的过程摘要见实验一至实验八的实验报告；本文件将其汇总为可逐条核对的 AI 协作日志。课程设计仓库只保留交付内容（`README.md`、`docs/`、`db/`、`src/`、`AI_LOG.md`），实验报告 PDF/DOCX、搭档项目与旧部署快照等历史材料已移出仓库（本地归档 + 原选题仓库历史可查）。文中所有“已验证”均能在 `docs/` 或 `src/test/` 中找到对应证据。

## 1. 早期工程骨架与技术基线纠偏（L2 须声明）

- 时间：2026-10-22（后续在 2026-11 完成纠偏）
- 分级：L2 须声明
- 目的：快速生成项目骨架，确认分层与数据库结构
- 提示要点：生成一个可运行的 Web 工程骨架（最初产物为 Spring Boot 3 纵向切片），并给出实体、DAO、Service、Servlet 的包结构草案
- 产出摘要：生成了 Spring Boot 3 骨架与最小纵向切片（提交 `a5ff77a`）
- 采纳与修改情况：**未采纳骨架技术栈**。人工对照课程要求（JavaEE 8、`javax.servlet.*`、Tomcat 9、JDK 11、Maven WAR、原生 JDBC）废弃 Spring Boot 骨架，重建课程主工程（当时的 `javaee/`，现已提升为仓库根），仅保留 Servlet → Service → DAO 的分层思路，后续提交中不再包含 Spring Boot、JPA 或可执行 Jar。验证：`pom.xml` 为 WAR 打包，依赖 `javax.servlet-api:4.0.1`，源码无 `jakarta.*`。

## 2. 数据库访问与过滤器初稿（L2 须声明）

- 时间：2026-11-02 ~ 2026-11-24
- 分级：L2 须声明
- 目的：补齐 JDBC 数据访问与请求过滤，消除初稿中的安全风险
- 提示要点：按 JavaEE 8 约束补 `DBUtil`、DAO 与过滤器骨架；所有 SQL 参数化；数据库口令不写死；异常不能向页面泄露
- 产出摘要：生成 `DBUtil`、`UserDao` / `QuestionDao` / `ScoreDao` 等 DAO 与过滤器初稿
- 采纳与修改情况：采纳分层与 try-with-resources 结构；人工修改：① 删除源码中的默认口令与 root 默认账号，改为只读环境变量 `MOSHI_DB_USER` / `MOSHI_DB_PASSWORD`；② 所有 SQL 改为 `PreparedStatement` 占位符，动态条件只拼接固定片段；③ 异常统一走 404/500 错误页，不返回堆栈；④ 编码、安全响应头、会话校验、CSRF、认证、授权过滤器按 `web.xml` 顺序编排。验证：MySQL 连接成功、首页 HTTP 200、H2 8 项测试通过（2026-11-24，`docs/runtime-jdk11-build.txt`）。

## 3. 登录会话与权限检查修复（L2 须声明）

- 时间：2026-11-24
- 分级：L2 须声明
- 目的：修复会话固定、账号状态失效与开放重定向风险
- 提示要点：审查登录、退出与后台权限代码；登录成功写 Session；管理员角色校验；登录后回跳地址校验
- 产出摘要：给出登录写 Session、`AuthFilter` / `AdminFilter` 校验的修改方案
- 采纳与修改情况：人工补充并落地：① 登录成功后 `invalidate` 旧 Session、新建 Session、重新写入用户身份并轮换 CSRF Token；② `SessionValidationFilter` 每次请求按 `userId` 重查数据库：用户不存在或被禁用立即清除会话身份与未完成答题状态，角色变化时把最新角色写回会话；③ 管理员角色每次重新查库判断；④ 回跳地址仅允许本地相对路径（`Redirects.localPath`）。验证：真实运行登录前后 `JSESSIONID` 不同（`docs/screenshots/session-rotation.txt`）；错误口令与禁用账号被拒绝（`16-login-rejected.png`）；`RedirectsTest.acceptsOnlyLocalPaths` 通过。

## 4. 素材列表与图片上传（L2 须声明）

- 时间：2026-11-24
- 分级：L2 须声明
- 目的：实现素材列表与图片上传，并修复真实运行中发现的图片 404 与“假成功”提示
- 提示要点：用 `Part` 上传、UUID 重命名、列表按分类查询；校验扩展名、大小与图片内容；下载不得越界读取
- 产出摘要：生成 `AssetsServlet`、`AssetService`、`AssetDao`、`assets.jsp` 初稿与 `/uploads/*` 读取逻辑
- 采纳与修改情况：采纳上传与列表主流程；人工增加：① 真实图片解码（`ImageIO` / WebP 文件头）与扩展名一致性校验；② 宽高 ≤ 4096、总像素 ≤ 16,000,000、单文件 ≤ 10MB；③ UUID 落盘、`ATOMIC_MOVE`、失败清理临时文件与目标文件；④ 修正 `pathInfo` 判断与规范化路径包含校验，解决上传后图片 404；⑤ 页面只在 `ok=1` 时提示成功，修复“未上传也显示成功”。验证：960×540 PNG 上传后入库且页面实际显示（`docs/screenshots/11-asset-uploaded.png`）。

## 5. Mock / 真实大模型生成题目（L2 须声明）

- 时间：2026-11-24
- 分级：L2 须声明
- 目的：实现大模型出题页面与调用链，同时控制密钥、超时与响应结构风险
- 提示要点：生成结构化 JSON 题目的调用链（OpenAI 兼容 `/chat/completions`）；默认 Mock 通道可演示；API Key 只读环境变量
- 产出摘要：生成 `LlmService`、`LlmServlet`、`llm.jsp` 初稿，包含 Mock 与真实通道分支
- 采纳与修改情况：采纳双通道与 JSON 契约；人工补充：① 限定四个选项、`answerIndex` 必须在 0–3、题干/选项/解析非空；② 只读环境变量 `MOSHI_LLM_API_KEY`，未配置时给出明确提示；③ 增加连接与请求超时、非 2xx 拒绝、Markdown 代码块剥离与结构校验；④ 要求登录、校验 CSRF、同一 Session 2 秒限流；⑤ 异常只返回通用提示，不泄露密钥或上游明细。验证：Mock 通道真实生成并展示（`docs/screenshots/12-llm-mock.png`）；`LlmServiceTest.mockReturnsACompleteQuestionContract` 通过；真实 API 未配置密钥，未宣称已验证。

## 6. 课程基础 Servlet `/hello`（L2 须声明）

- 时间：2026-11-24
- 分级：L2 须声明
- 目的：补齐课程实验要求的 Servlet 生命周期示例
- 提示要点：新增 `/hello` 映射，记录 `init/service/destroy`，读取可选 `name` 参数并显示服务器时间
- 产出摘要：`HelloServlet` 与 `hello.jsp` 初稿
- 采纳与修改情况：采纳并人工调整：使用 `c:out` 输出 `name` 防止反射型 XSS；`loadOnStartup=1`；请求与响应统一 UTF-8。验证：`GET /moshi/hello?name=张三` 显示中文参数与服务器时间（`docs/screenshots/17-hello.png`）。

## 7. 答题核心规则与分档计分（L2 须声明）

- 时间：2026-11-24（提交 `718141e`）
- 分级：L2 须声明
- 目的：保证答题由服务端判分、单题限时、不能越界作答或重复结算
- 提示要点：题目下发不含答案；记录每题开始时间；校验答案下标；同一会话只结算一次；三档难度决定题量与限时
- 产出摘要：`QuizRound`、`QuizMode`、`QuizService` 与答题 JSP 初稿
- 采纳与修改情况：采纳服务端判分主流程；人工补充：① 每题 `questionStartedAt` 与 `expire` 自动跳过超时题；② 答案下标范围校验 `-1 ≤ pick < 选项数`，越界抛异常拒绝；③ `QuizService` 对 Session 加 `synchronized`，结算后移除 `quizRound`，只写一条 `t_score`；④ 计分改为难度基础分（10/20/30）+ 速度奖励（上限 50）；⑤ 游客可体验但不写成绩。验证：`QuizRoundTest` 三项测试通过；真实浏览器完成答题与结算（`04-quiz-question.png`、`05-quiz-result.png`）。

## 8. 任务奖励幂等与事务（L2 须声明）

- 时间：2026-11-24
- 分级：L2 须声明
- 目的：让任务进度按真实成绩统计，并保证奖励只能领取一次
- 提示要点：按用户成绩局数计算任务进度；领取奖励时校验目标；重复请求不能重复加分
- 产出摘要：初稿为“先查是否已领取、再插入”的普通流程
- 采纳与修改情况：**人工推翻初稿实现**：改为 `TaskClaimDao.claim` 单连接事务，`SELECT ... FROM t_task WHERE id = ? FOR UPDATE` 锁行，事务内统计成绩局数，达到目标才插入 `t_user_task`，并依赖唯一键 `uk_user_task (user_id, task_id)` 兜底；重复领取返回 `ALREADY_CLAIMED` 并回滚；未达目标回滚。验证：`TaskClaimDaoTest.rewardCanOnlyBeClaimedOnce` 通过；页面“可领取/已领取”状态见 `06-tasks.png`、`07-task-claimed.png`。

## 9. 部署材料、健康检查与安全加固（L2 须声明）

- 时间：2026-11-24 ~ 2026-12-03
- 分级：L2 须声明
- 目的：脱离 IDE 部署、可自动验证、明确环境变量与安全边界
- 提示要点：补充 `DEPLOY.md`、`.env.example`、`Dockerfile`、`docker-compose.yml`、`verify.sh/ps1`、`/health`；不要泄露数据库信息
- 产出摘要：部署文档初稿、多阶段 Dockerfile（构建 JDK 11、运行 Tomcat 9）、Compose（MySQL 8 健康检查与数据卷）、健康检查与验证脚本初稿
- 采纳与修改情况：采纳材料结构；人工修改：① 拒绝 `/health` 直接返回异常明细，只返回固定 `status`/`db` 字段与 200/503；② 数据库口令与 API Key 全部改为环境变量模板；③ 部署说明固定构建与运行均为 JDK 11，明确使用 Tomcat 9，不能用 Tomcat 10+；④ 增加 `run-tomcat.sh` 限制上下文路径字符。验证：JDK 11.0.33 下 Maven 测试与 WAR 构建 `BUILD SUCCESS`；独立 Tomcat 9.0.121 + MySQL 访问 `/moshi/home`、`/moshi/hello`、`/moshi/health` 均 200，`status=UP`、`db=UP`，`verify.sh` 通过（`docs/runtime-jdk11-build.txt`、`docs/screenshots/jdk11-health.txt`、`docs/screenshots/jdk11-tomcat-version.txt`）。Docker 与公网部署**未执行**，已在报告中注明。

## 10. 实验报告与截图证据整理（L2 须声明）

- 时间：2026-12-03
- 分级：L2 须声明
- 目的：把八份实验报告与 17 张真实运行截图整理成可核对的证据链
- 提示要点：报告章节按课程格式统一；结论必须对应仓库中的代码、测试与截图；不允许写未验证的结论
- 产出摘要：实验一至实验八 DOCX/PDF 初稿、截图说明与 README 预览
- 采纳与修改情况：采纳章节结构；人工逐份核对：删除与实现不符的功能描述，补充“未运行 Docker”“真实大模型未验证”“断库 503 未实测”等边界说明；截图与报告结论一一对应。验证：八份实验报告（本地归档，不在本仓库）、`docs/screenshots/` 17 张截图与 `README.md` 预览链接一致。

## 11. 双向部署：本机部署搭档的成绩管理系统（L2 须声明）

- 时间：2026-12-08
- 分级：L2 须声明
- 目的：完成“我部署搭档项目”方向的部署、排错与用例验证
- 提示要点：按搭档的部署说明在 Tomcat 9 上部署其成绩管理系统 WAR；排查启动失败、数据库连接与越权访问
- 产出摘要：给出故障原因与修复建议（`db.properties` 缺失、越权校验失效、默认账号提示）
- 采纳与修改情况：采纳排错思路，但由本人手动改代码与验证：① 补齐 `db.properties` 并对应数据库账号；② 在 `ScoreServlet` 的写入处显式 `requireRole("教师")`，修复普通学生可写入的越权；③ 保留 `data.sql` 演示账号提示。验证：搭档系统在本机独立 Tomcat 9 + MySQL 正常启动，用例通过；证据见实验七/八报告第十节与 `reports/双向部署交付说明-搭档成绩管理系统部署证据（王文冉）.docx`。反向（搭档部署我的项目）待搭档反馈，本文件不宣称已完成。

## 12. 提交规范整改：仓库更名、需求文档与 AI 日志（L1/L2 须声明）

- 时间：2026-12-28
- 工具：Cline（VS Code 内的 AI 编程助手）
- 分级：L1 自由使用（文档框架、整理）+ L2 须声明（仓库命名与事实核对）
- 目的：按课程提交规范把仓库名改为 `javaee-cd-2026-24110741089-wangwenran`，补齐仓库根目录的《需求文档.md》与《AI_LOG.md》
- 提示要点：先核对仓库现有代码、测试、截图与报告，再按“需求—规则—数据—接口—部署—验收—未验证边界”的结构编写需求文档；AI 日志必须如实区分“AI 生成”和“人工修改与验证”
- 产出摘要：`需求文档.md`（12 节，含 FR-01 ~ FR-19、R1 ~ R6、6 张表、15 条路由、8 项测试与验收证据、9 项未验证/风险）；`AI_LOG.md`（本文件）；仓库名与 `origin` 地址更新
- 采纳与修改情况：AI 只负责对照仓库事实起草与整理；仓库更名通过 GitHub API 完成，地址用 `git remote set-url origin https://github.com/yelin-05/javaee-cd-2026-24110741089-wangwenran.git` 更正，`git remote -v` 复核一致。文档中的功能、字段、路由、测试数量均以代码为准，未新增任何未实现的功能描述；未验证项集中写在《需求文档.md》第 11 节。

## 13. 迁移到课程设计仓库（L1 自由使用 + L2 须声明）

- 时间：2026-12-28
- 工具：Cline（VS Code 内的 AI 编程助手）
- 分级：L1 自由使用（目录迁移、路径改写、文档整理）+ L2 须声明（仓库结构、构建与部署配置的改动）
- 目的：按课程设计要求新建仓库 `javaee-cd-2026-24110741089-wangwenran-kcsj`，把实验四选题仓库（原 `javaee-cd-2026-24110741089-wangwenran`）的内容迁移进去，补齐 `docs/需求`、`docs/设计`、`docs/测试`、`db/`、`src/`
- 提示要点：旧仓库保持不动；新仓库保留全部提交历史；仓库目录对齐课程设计要求（`README.md`、`docs/需求`、`docs/设计`、`docs/测试`、`db/`、`src/`、`AI_LOG.md`、`.gitignore`）；迁移后必须重新跑测试证明构建没被破坏
- 产出摘要：新仓库 `yelin-05/javaee-cd-2026-24110741089-wangwenran-kcsj`（推送全部历史）；`git mv` 把 `javaee/pom.xml` → `pom.xml`、`javaee/src` → `src`、`javaee/src/main/resources/db` → `db`、`需求文档.md` → `docs/需求/需求规格说明书.md`、`javaee/DEPLOY.md` → `docs/设计/部署说明.md`；新增 `docs/设计/架构设计说明书.md`、`数据库设计说明书.md`、`接口清单.md` 与 `docs/测试/测试用例集.md`、`测试报告.md`、`缺陷登记与回归记录.md`
- 采纳与修改情况：AI 生成迁移命令与文档草稿，本人逐项复核：① 新建仓库、加 `kcsj` 远端并推送 master；旧仓库 `origin` 未改动；② 因为 GitHub 仓库名只接受 ASCII，中文姓名被替换成 `--`，经本人确认后改名为 `-kcsj` 后缀；③ `pom.xml` 增加 `<resource><directory>db</directory><targetPath>db</targetPath></resource>`，否则 `DatabaseSeeder` 在 classpath 找不到 `db/*.json`（首次构建实测发现 `target/classes/db/` 缺失，加 `targetPath` 后 14 个脚本进入 `WEB-INF/classes/db/`）；④ 同步改写 `Dockerfile`、`docker-compose.yml`、`.github/workflows/ci.yml`、`.vscode/tasks.json` 中的旧路径；⑤ 文档中的功能、路由、测试数量一律以代码与 `docs/screenshots/` 证据为准，未新增未实现的功能描述；⑥ README 按新布局重写（抽题编号留待按任务书填写），其中运行参数一律对照源码核对（`MOSHI_DB_URL/USER/PASSWORD/SEED`、`MOSHI_LLM_*`、JVM 属性 `moshi.upload.dir`），删除了 AI 草稿里臆造的 `MOSHI_SEED_DEMO`、`MOSHI_UPLOAD_DIR` 等不存在的变量；⑦ 不属于课程设计交付的产物（实验报告 `reports/`、搭档的成绩管理系统副本、2026-12-08 的部署快照 `双向部署文件(王文冉)/`（含已构建的 `moshi.war`）、本地日志与 zip 包）整体移出仓库，本地归档保留、旧提交历史可查；仓库根只保留交付内容：`README.md`、`docs/`、`db/`、`src/`、`deploy/`、`Dockerfile`、`docker-compose.yml`、`.env.example`、`AI_LOG.md`、`mvnw`/`mvnw.cmd`、`pom.xml`、`.gitignore`、`.editorconfig`、`.github/`、`.mvn/`、`.vscode/`
- 验证：迁移后 `.\mvnw.cmd clean package` 输出 `Tests run: 8, Failures: 0, Errors: 0, Skipped: 0`、`BUILD SUCCESS`（2026-12-28，本机 JDK 21 编译，`maven.compiler.release=11`）；`target/moshi.war` 内 `WEB-INF/classes/db/` 含 14 个脚本文件

## 14. 未采纳的建议及原因（汇总）

- 升级 Tomcat 10+ / 使用 `jakarta.servlet.*`：课程基线固定为 JavaEE 8（`javax.servlet`、Tomcat 9、JDK 11），禁止 Jakarta。
- 改用 Spring Boot、Spring MVC、JPA：课程要求 Servlet + JSP + JSTL + 原生 JDBC 分层，框架会掩盖分层、事务与过滤器的练习目的。
- 把 `/health` 做成返回异常详情的“诊断接口”：会泄露数据库地址与堆栈，改为固定字段 + 200/503。
- 在 JSP 中写 Java scriptlet 或直接输出参数：存在 XSS 风险，改为 JSTL `c:out` + 统一转义。
- 在源码或 `docker-compose.yml` 中写死数据库口令：违反“敏感配置不入库”，改为环境变量模板 + `.env` 忽略。
- 用“先查询再插入”的普通流程实现任务奖励：并发下会重复加分，改为事务 + 行锁 + 唯一键兜底。
- 用前端 JS 计时并提交分数：客户端可伪造，改为服务端记录每题开始时间与判分。
- 把 JDK 升到 25、Maven Wrapper 升到 3.9.11 的「运行时升级」建议（2026-12-29 由本机 IDE 的 Java 升级工具自动产出）：课程交付基线是 JDK 11 + JavaEE 8（`javax.servlet`）+ Tomcat 9，`docs/runtime-jdk11-build.txt` 与全部运行截图都按 JDK 11 取得，升级会让构建配置、文档与证据三方不一致，故不采纳，基线保持不变。

## 15. AI 使用边界声明

- AI 参与范围：工程骨架建议、代码走查与重构方案、单元测试与验收脚本思路、部署材料与文档起草、报错排查。
- 本人负责：技术选型与取舍、业务规则确认（判分/限时/任务幂等/上传校验）、数据库与接口设计、所有代码的阅读与修改、测试执行与结果核对、真实部署与截图取证。
- 所有实质性协作均在本文件与八份实验报告中声明；AI 给出的“未验证”内容没有写成“已验证”，未隐瞒任何实质性协作。

## 16. 安全与数据合规自查：扫描脚本、配置加固与测试补强（L1 自由使用 + L2 须声明）

- 时间：2026-12-29
- 工具：Cline（VS Code 内的 AI 编程助手）
- 分级：L1 自由使用（扫描脚本、文档整理）+ L2 须声明（`DatabaseSeeder` 数据访问改法、`web.xml` 会话配置、新增测试）
- 目的：按节点五要求补《安全自查表》，并用可复跑的静态扫描把「SQL 注入、越权、敏感信息、会话、上传、日志、依赖」逐项核对成能查证据的结论
- 提示要点：先按 `docs/需求` 与 `docs/测试` 的既有结论列出待查项，再逐条回到代码里找实现位置；能脚本化的写成扫描规则，不能脚本化的写明"代码审查"；发现问题先修，再写进整改记录；不把没做过的验证写成已通过
- 产出摘要：`deploy/security-check.ps1`（18 条规则：`Statement` 拼接、`PreparedStatement`、`jakarta`、硬编码口令、环境变量读取、`printStackTrace`、JSP scriptlet、错误页泄密、`HttpOnly`、`tracking-mode`、`encodeURL`、安全响应头、CSRF 常量时间比较、BCrypt、WAR 打包、Spring 依赖、`provided` 范围、`.gitignore`）；`docs/测试/安全自查表.md`（SEC-01 ~ SEC-40、4 项整改、未验证边界）；`docs/测试/安全自查扫描输出.txt`（扫描输出归档）；`src/test/java/com/example/moshi/web/WebXmlConfigTest.java`（3 个配置回归测试）
- 采纳与修改情况：AI 生成扫描脚本与自查表草稿，本人复核后落地：① 脚本首轮就扫出 `DatabaseSeeder.count()` 用 `Statement` 拼接表名（`"SELECT COUNT(*) FROM " + table`），与需求文档 §4「不使用 `Statement` 拼接 SQL」冲突 —— 改为 `COUNT_QUESTIONS` / `COUNT_TASKS` 两个固定 SQL 常量 + `PreparedStatement`，删掉 `java.sql.Statement` 导入；② `web.xml` 增加 `<cookie-config><http-only>true</http-only></cookie-config>` 与 `<tracking-mode>COOKIE</tracking-mode>`：原先 `HttpOnly` 只依赖 Tomcat 默认值，且未限制 `;jsessionid=` 形式的 URL 重写（代码未使用 `encodeURL`，改后不影响登录态）；③ 新增 `WebXmlConfigTest`，把会话配置、过滤器顺序与拦截映射、统一错误页纳入自动化回归；④ 《测试用例集》§4 追溯矩阵的 FR 编号与需求文档错位（首页被写成 FR-03、缺 FR-03「账号状态与角色实时校验」），按需求文档 §5.1 重排；⑤ 同步更新 `需求规格说明书`（§9.1、§10.1、§11、§12）、`测试报告`（11 项自动化测试、通过率 84.4%）、`README` 与 `测试用例集`（TC-30 ~ TC-32）；⑥ 未写任何未执行结论：Docker、真实大模型、公网部署、断库 503、并发压测，以及 TC-14 / TC-20 / TC-23 / TC-27 的取证缺口，都在自查表 §5 如实标注
- 验证：`.\mvnw.cmd test`（Temurin JDK 11.0.33，仓库内 `.tools/jdk11`）输出 `Tests run: 11, Failures: 0, Errors: 0, Skipped: 0`、`BUILD SUCCESS`；`pwsh -NoProfile -File deploy/security-check.ps1` 18 项全 PASS、退出码 0，输出归档在 `docs/测试/安全自查扫描输出.txt`

## 17. 快速复核方式

| 复核项 | 命令 / 位置 | 期望 |
| --- | --- | --- |
| 单元测试 | `.\mvnw.cmd test` | Tests run: 11, Failures: 0, Errors: 0 |
| 打包 | `.\mvnw.cmd clean package` | 生成 `target/moshi.war` |
| 安全自查 | `pwsh -NoProfile -File deploy/security-check.ps1` | 18 项全 PASS，退出码 0（输出见 `docs/测试/安全自查扫描输出.txt`） |
| 仓库地址 | `git remote -v` | `kcsj` 指向课程设计仓库 `javaee-cd-2026-24110741089-wangwenran`；`origin` 指向原选题仓库 `javaee-cd-2026-24110741089-wangwenran-topic`（2026-12-30 更名，见第 18 节） |
| 密钥未入库 | 检索 `MOSHI_DB_PASSWORD`、`MOSHI_LLM_API_KEY` 的赋值来源 | 只来自环境变量 / JVM 系统属性，源码无默认口令 |
| 文档与实现一致 | 对照 `需求文档.md` 第 5、8 节与 `src/main/java/.../web/servlet`、`WEB-INF/views` | 路由、方法、权限一致 |
| 截图证据 | `docs/screenshots/`、`docs/runtime-jdk11-build.txt` | 文件存在且内容与报告结论一致 |

## 18. GitHub 仓库更名：课程设计仓库改用规范名称（L1 自由使用 + L2 须声明）

- 时间：2026-12-30
- 工具：Cline（VS Code 内的 AI 编程助手）
- 分级：L1 自由使用（本地 `remote` 地址与文档地址替换）+ L2 须声明（GitHub 仓库改名，影响提交地址与评测入口）
- 目的：课程设计仓库改用课程规范名 `javaee-cd-2026-24110741089-wangwenran`；该名称当时被原选题仓库占用，需先把原选题仓库改名让位
- 提示要点：改名必须先在 GitHub 上调整远端、再同步本地 `remote` 与仓库内文档；名称冲突时先迁走旧仓库再改目标仓库；改完用 `git remote -v`、`git ls-remote` 核对远端指向，不能只改文档
- 产出摘要：原选题仓库 `javaee-cd-2026-24110741089-wangwenran` 改名为 `javaee-cd-2026-24110741089-wangwenran-topic`；课程设计仓库 `javaee-cd-2026-24110741089-wangwenran-kcsj` 改名为 `javaee-cd-2026-24110741089-wangwenran`；本地 `kcsj` 远端指向新名，`origin` 远端指向 `-topic`
- 采纳与修改情况：本人在 2026-12-30 提出「把课程设计仓库改为 `javaee-cd-2026-24110741089-wangwenran`，占用该名称的原选题仓库改名让位」；`-topic` 让位名称由 AI 建议（如需更换可再改名并同步本节与文档）。AI 用本机 Git Credential Manager 中的凭据调用 GitHub API（`PATCH /repos/{owner}/{repo}`），按「先原选题仓库、后课程设计仓库」顺序完成两次改名，均返回 HTTP 200，无重名冲突；随后在本地执行 `git remote set-url`，并修改 `README.md` 第 11、12 行、`docs/需求/需求规格说明书.md` 第 8 行与 §12.2 变更记录、`docs/设计/架构设计说明书.md` 第 7 行、本文件开头与 §17 复核表中的仓库地址。代码、`pom.xml`、`.github/workflows/ci.yml`、`Dockerfile`、`docker-compose.yml` 未引用仓库名，未改动；Git 提交历史未重写，`-kcsj` 后缀只留在历史记录与旧提交信息中
- 验证：`git remote -v` 输出 `kcsj` → `https://github.com/yelin-05/javaee-cd-2026-24110741089-wangwenran.git`、`origin` → `https://github.com/yelin-05/javaee-cd-2026-24110741089-wangwenran-topic.git`；`git ls-remote --heads kcsj` 与 `git ls-remote --heads origin` 均返回 `e8c2e4c`（与本地 `master` 一致）；`git push kcsj master` 在本次提交后复核通过

## 19. 首轮反馈整改：需求编号、外键级联与路由分组（L1 自由使用 + L2 须声明）

- 时间：2026-12-30
- 工具：Cline（VS Code 内的 AI 编程助手）
- 分级：L1 自由使用（文档结构、编号、目录说明）+ L2 须声明（对外键/级联结论、需求编号对应关系的定性）
- 目的：处理首轮评阅的 7 条意见，逐条回仓库核实后整改；核实为「当前版本已无该问题」的也写明依据，不凭反馈直接改
- 提示要点：先逐条回查仓库事实（`git log`、文件内容、`db/schema-mysql.sql`、`docs/screenshots/`）再决定改或说明；文档编号必须双向可查；不改写已推送的提交历史
- 产出摘要与逐条处理：

| # | 反馈 | 核实结果 | 处理 |
| --- | --- | --- | --- |
| 1 | 需求文档功能点未显式编号，与接口清单「需求编号」列对不上 | 需求文档只有 `FR-xx` 编号、没有小节号；接口清单引用的是不带章节的 `FR-xx` | 需求文档 §5.2 ~ §5.8 的 19 个功能点改为 `#### 5.2.1 FR-01 用户注册` 形式的显式编号，§5.1 功能清单新增「章节」列；接口清单 §2 每张表的「需求编号」列改为 `FR-xx（§5.y.z）`；需求文档 §8 注明需求编号出处 |
| 2 | 架构设计说明书第 3 节末尾出现未闭合代码块 | 现文件 6 对代码块（33/55、124/140、144/161、167/180、186/201、224/232）全部闭合，第 3 节分层图完整 | 无需修改（反馈对应更早版本）；本轮未改该文件 |
| 3 | `schema-mysql.sql` 定外键但文档未写级联规则 | 脚本中**没有** `FOREIGN KEY` / `REFERENCES`（检索无命中），只有普通 `KEY` 索引，「不使用物理外键」原本只在 §2 说明段一句带过 | [数据库设计说明书](docs/设计/数据库设计说明书.md) 新增 §2.1「外键与级联策略」：逐条列出 4 个逻辑关系的物理外键=无、`ON DELETE`/`ON UPDATE`=不适用（不级联）、业务层保障方式、复核命令与将来启用外键的建议规则；`db/schema-mysql.sql` 头部注释同步说明；README「数据库」段补一条 |
| 4 | README 预览引用 `01-home.png`，但 `docs/screenshots/` 里像是 `home.html` 等文本 | 目录内 17 张 PNG（`01-home.png` ~ `17-hello.png`）与 7 个文本证据并存，README 引用的 PNG 均存在 | README「项目预览」补一句清单：17 张 PNG + 7 个 `.html`/`.txt` 响应抓取记录（后者不是图片），消除歧义 |
| 5 | `AI_LOG.md` 第 2 节最后一句被截断 | 第 2 节结尾完整（`……验证：MySQL 连接成功、首页 HTTP 200、H2 8 项测试通过（2026-11-24，docs/runtime-jdk11-build.txt）。`） | 无需修改（反馈对应更早版本） |
| 6 | 提交信息有 `fix bug` 之类简写 | 历史中不规范的有 4 条：`Over`、`fixed`×2、`Commit to master`，均为 2026-10 ~ 2026-11 的早期提交；自 2026-12-28 起 15 条均为 `类型(范围): 描述` | **不改写已推送的历史**（会改变已有提交哈希与远端记录）；后续提交继续按 `类型(范围): 描述` 并写清中文主句，如本轮 5 条 |
| 7 | 接口清单路由总表建议按功能模块分组 | 原为一张 21 行的总表，未分组 | 拆为 §2.1 认证与个人中心、§2.2 首页与答题、§2.3 排行榜、§2.4 任务中心、§2.5 素材库、§2.6 大模型出题、§2.7 管理后台与课程基础接口，新增 §2.8 跨模块需求（FR-03 / FR-18 / FR-19，不占独立路由）；过滤器拦截矩阵改为 §2.9；分组顺序与 §3 接口明细 3.1 ~ 3.13 一致 |

- 采纳与修改情况：AI 对照反馈逐条核实并落地文档改动；第 2、5 条核实为当前版本已无问题、第 6 条确认不改写历史，均写明依据；功能代码、`pom.xml`、`web.xml` 与测试本轮未改动（`db/schema-mysql.sql` 只改注释）
- 验证：Temurin JDK 11.0.33 执行 `.\mvnw.cmd test` 输出 `Tests run: 11, Failures: 0, Errors: 0, Skipped: 0`、`BUILD SUCCESS`；`pwsh -NoProfile -File deploy/security-check.ps1` 18 项全 PASS；`Select-String -Path db/schema-mysql.sql -Pattern 'FOREIGN KEY|REFERENCES'` 无命中；`src/main/java` 52 个文件检索 `DELETE FROM` 无命中

## 20. 第二轮反馈整改：过滤器顺序、健康检查表探测与截图清单（L1 自由使用 + L2 须声明）

- 时间：2026-12-30
- 工具：Cline（VS Code 内的 AI 编程助手）
- 分级：L1 自由使用（文档、清单、README 措辞与顺序整理）+ L2 须声明（调整安全过滤器顺序、把 `/health` 判定从「连接有效」改为「连接有效且核心业务表可读」，属于对外契约与安全行为的定性变更）
- 目的：处理第二轮评阅的 10 条意见，先回仓库核实每条是否成立，再决定「改代码」「改文档」还是「写明核实依据不改」
- 提示要点：反馈里的证据（如 `a1b2c3d` 提交、`QuizDao`、`closeResources`、`t_quiz` 表）必须先在仓库里确认存在与否，不能照单修改；过滤器顺序与健康检查属安全相关行为，改动后必须有自动化断言锁定；健康检查只加表探测、不改响应字段，保持既有证据文件有效
- 产出摘要与逐条处理：

| # | 反馈 | 核实结果 | 处理 |
| --- | --- | --- | --- |
| 1 | 需求编号对应问题已解决 | 需求 §5.2.1 ~ §5.8.5 与接口清单 §2 的「需求编号」列已双向对应 | 无需修改（本轮只同步 FR-17 / FR-19 两行的新内容） |
| 2 | 架构文档未闭合代码块已修正 | 第 3 节已是完整分层文字描述，无残余 ``` 标记 | 无需修改（本轮只改 §5、§6.1 与 ADR，并补 ADR-09） |
| 3 | 数据库文档已补充外键级联说明 | §2.1 写明「不定义物理外键，因而不存在 ON DELETE / ON UPDATE 级联」；反馈提到的 `CASCADE` 字样出现在「将来启用外键的建议表」里，容易被误读为已启用 | [数据库设计说明书](docs/设计/数据库设计说明书.md) §2.1 增加提示：`CASCADE` / `RESTRICT` / `SET NULL` 仅属建议方案，当前 `db/schema-mysql.sql` 无相应语句 |
| 4 | README 仍有 `01-home.png` 等硬编码图片名，截图目录是 `home.html` 等文本 | 目录内 17 张 PNG 与 7 个文本证据并存，README 引用的 4 张 PNG 均存在；反馈「只有文本」的判断不成立（`home.html` 是 `/home` 的响应抓取，不是截图） | 新增 [docs/screenshots/README.md](docs/screenshots/README.md)：17 张 PNG 与 7 个文本证据逐项列字节数、内容与对应用例，附截图有效性校验命令与 2026-12-30 复核结果（17 个 PNG、合计 1,853,577 字节、文件头均为 PNG 魔数）；README 预览补校验方法并链到该清单 |
| 5 | `AI_LOG.md` 截断记录已补全 | 第 2 节结尾完整 | 无需修改 |
| 6 | 过滤器链顺序可优化，建议安全过滤器前置 | 成立：原顺序为 编码 → 安全响应头 → 会话校验 → CSRF → 认证 → 授权 | `src/main/webapp/WEB-INF/web.xml` 的 `<filter>` 与 `<filter-mapping>` 顺序改为 编码 → 安全响应头 → CSRF → 会话校验 → 认证 → 授权，并加注释写明每级理由；同步 `WebXmlConfigTest` 顺序断言（TC-31）、架构 §5 / 设计考虑 / §6.1 / 新增 ADR-09、需求 §5.8.5（含顺序理由段）、接口清单 §2.8 / §2.9（列顺序即执行顺序）、TC-31、SEC-35、缺陷 D-17 |
| 7 | `UserDao` 与 `QuizDao` 存在重复的 `closeResources` 方法 | 不成立：`src/main/java` 下没有 `QuizDao.java`，全部 DAO 均为 `try-with-resources`，检索不到 `closeResources` 之类的手写释放方法 | 无需修改；本表记录核实依据，代码未动 |
| 8 | 12 月 15 日 `a1b2c3d` 提交信息为「修复小问题」 | 不成立：`git log` 中无 `a1b2c3d`、无「修复小问题」；不规范的历史只有 4 条早期提交（`Over`、`fixed`×2、`Commit to master`），已在 §19 第 6 条说明不改写 | README 新增「提交信息规范」小节（格式、类型、范围、反例与历史例外），本轮提交按格式书写 |
| 9 | `/health` 只有数据库连接状态，无业务表状态检查 | 成立 | `HealthServlet` 增加 `CORE_TABLE_PROBES`（`t_user`、`t_question`、`t_score`、`t_task`、`t_user_task`、`t_asset`，各一条 `SELECT 1 FROM <表> LIMIT 1`，固定 SQL 常量 + `PreparedStatement`）与 `coreTablesReadable()`；`databaseUp = isValid(2) && coreTablesReadable(connection)`，失败按 503 + `db=DOWN`；响应字段不变；新增 `src/test/java/com/example/moshi/web/servlet/HealthServletTest.java`（TC-33 / TC-34，独立 H2 内存库，不复用 `TestDatabase` 共享库）；同步需求 §5.8.3、接口清单 §3.13、部署说明 §4 / §7、安全自查 SEC-37 / SEC-A6、缺陷 D-16 |
| 10 | 截图文档缺少管理员后台功能演示，建议补 `/admin` 截图 | 部分不成立：`14-admin.png` 已存在（126,949 字节 PNG），但**确实没有清单说明**它演示的是哪个模块、覆盖了哪些内容 | 在 `docs/screenshots/README.md` 的清单里写明 `14-admin.png` 是 `/admin` 只读概览（注册用户数、题库总题数、成绩记录、素材数量、各分区题量、最新入库题目，对应用例 TC-22），并说明后台按 ADR-07 只做只读、不做「用户管理」写操作，因此没有用户管理操作页可截图 |

- 采纳与修改情况：第 1、2、5、7、8 条核实为当前版本已无该问题（其中第 7、8 条的证据不存在），写明依据后不改；第 3、4、10 条属「文档表述易被误读 / 缺清单」，只改文档；第 6、9 条是真实改动，改代码与配置并补测试。**未改动**：`pom.xml`、`db/` 脚本、JSP 页面、DAO / Service 代码、`deploy/security-check.ps1` 规则；本轮新增 2 个文件（`src/test/java/com/example/moshi/web/servlet/HealthServletTest.java`、`docs/screenshots/README.md`），修改 15 个文件（含 2 个代码 / 配置、1 个测试、12 个文档与扫描输出归档）
- 验证：Temurin JDK 11.0.33 执行 `.\mvnw.cmd test` 输出 `Tests run: 13, Failures: 0, Errors: 0, Skipped: 0`、`BUILD SUCCESS`（新增 `HealthServletTest` 2 项、`WebXmlConfigTest` 顺序断言更新后通过）；`pwsh -NoProfile -File deploy/security-check.ps1` 18 项全 PASS，输出归档刷新为 [docs/测试/安全自查扫描输出.txt](docs/测试/安全自查扫描输出.txt)；`Get-ChildItem docs/screenshots/*.png` 计数 17、合计 1,853,577 字节、文件头均为 PNG 魔数；`git log --oneline --all` 复核无 `a1b2c3d` 与「修复小问题」，`Select-String` 检索 `closeResources|QuizDao` 无命中
- 未验证边界：本轮未重跑「JDK 11 + Tomcat 9 + MySQL」真实部署，因此 `/health` 新增的表探测只在 H2 单元测试（TC-33 / TC-34）中验证，真实 MySQL 上的「停库 503」「删表 503」仍属未实测（TC-26 与安全自查表 §5 已标注）

