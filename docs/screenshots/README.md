# docs/screenshots 证据清单

本目录存放「魔识」的真实运行证据：**17 张 PNG 截图**（页面演示）与 **7 个纯文本响应记录**（`curl` / `Invoke-WebRequest` 抓取，不是图片）。

取证环境：Temurin JDK 11.0.33 + 独立 Tomcat 9.0.121 + MySQL（库 `moshi`），上下文路径 `/moshi`，`http://127.0.0.1:18080/moshi`。

## 1. 截图（PNG）

| 文件 | 字节 | 内容 | 对应用例 |
| --- | ---: | --- | --- |
| `01-home.png` | 131165 | 首页：五分区入口、任务、素材库与排行榜（README 预览第 1 张） | TC-09 |
| `02-login.png` | 97709 | 登录页（含 CSRF 隐藏域） | TC-11 |
| `03-quiz-picker.png` | 123913 | 答题中心：五个知识分区与三档难度（README 预览第 2 张） | TC-15 |
| `04-quiz-question.png` | 95355 | 答题中：单题题干、四选项与倒计时 | TC-15 |
| `05-quiz-result.png` | 122010 | 结算页：答对数、得分与逐题解析 | TC-15 |
| `06-tasks.png` | 143028 | 任务中心：任务列表与进度 | TC-18 |
| `07-task-claimed.png` | 145838 | 领取奖励后任务变为「已领取」 | TC-18 |
| `08-rank.png` | 106145 | 排行榜：总榜与分区榜（README 预览第 4 张） | TC-16 |
| `09-profile.png` | 94239 | 个人中心：资料、答题统计与最近成绩（README 预览第 3 张） | TC-17 |
| `10-assets.png` | 103835 | 素材库列表 | TC-19 |
| `11-asset-uploaded.png` | 121170 | 上传 960×540 PNG 后列表显示新素材且图片可加载 | TC-19 |
| `12-llm-mock.png` | 124324 | 大模型出题 Mock 通道返回的结构完整题目 | TC-21 |
| `13-csrf-403.png` | 23306 | 缺少 `_csrf` 的 POST 被拒（HTTP 403） | TC-13 |
| `14-admin.png` | 126949 | **管理后台只读概览**：注册用户数、题库总题数、成绩记录、素材数量、各分区题量、最新入库题目 | TC-22 |
| `15-register.png` | 110131 | 注册页与提交结果 | TC-10 |
| `16-login-rejected.png` | 100324 | 错误口令 / 禁用账号登录被拒 | TC-12 |
| `17-hello.png` | 84136 | 课程基础 Servlet `/hello?name=张三` 页面 | TC-24 |

关于管理员后台：`14-admin.png` 就是 `/admin` 的界面截图，覆盖了注册用户总数与题库分区统计两块内容；按 [架构设计说明书](../设计/架构设计说明书.md) ADR-07，后台**只做只读概览**，不做用户管理、题目编辑等写操作（[README](../../README.md)「验证状态与已知边界」的未实现清单已注明），因此没有「用户管理」操作页可截图。

## 2. 文本证据（响应抓取，不是截图）

| 文件 | 字节 | 内容 | 对应用例 |
| --- | ---: | --- | --- |
| `home.html` | 3573 | `GET /moshi/home` 的响应正文（HTML 片段） | TC-09 |
| `home-headers.txt` | 475 | `GET /moshi/home` 的响应头：CSP、`X-Content-Type-Options`、`X-Frame-Options`、`Referrer-Policy` | SEC-12 |
| `jdk11-home.html` | 3573 | JDK 11 部署下 `GET /moshi/home` 的响应正文 | TC-09 |
| `jdk11-home-headers.txt` | 475 | JDK 11 部署下首页响应头（与开发时一致） | SEC-12 |
| `jdk11-health.txt` | 133 | `GET /moshi/health` 返回 HTTP 200 与 `{"status":"UP","db":"UP","version":"1.0.0"}`，以及 `verify` 脚本的 PASS 行 | TC-25、TC-28 |
| `jdk11-tomcat-version.txt` | 1445 | Tomcat 9.0.121 与 JVM 11.0.33 的版本输出 | TC-29 |
| `session-rotation.txt` | 48 | 登录前后的 `JSESSIONID` 对比，二者不同 | TC-11 |

## 3. 自助校验

文件是否真的存在、是不是 PNG，可以一条命令复核（Windows PowerShell 7）：

```powershell
# 数量与字节数
Get-ChildItem docs/screenshots/*.png | Measure-Object -Property Length -Sum

# 逐个文件输出「文件名 字节数 前 8 字节」，PNG 应为 89-50-4E-47-0D-0A-1A-0A
Get-ChildItem docs/screenshots/*.png |
    ForEach-Object { '{0} {1} {2}' -f $_.Name, $_.Length, [System.BitConverter]::ToString((Get-Content -LiteralPath $_.FullName -AsByteStream -TotalCount 8)) }
```

**2026-12-30 复核结果**：17 个 PNG、合计 1,853,577 字节，文件头全部为 PNG 魔数 `89-50-4E-47-0D-0A-1A-0A`；单文件 23,306（`13-csrf-403.png`）~ 145,838（`07-task-claimed.png`）字节。README「项目预览」引用的 `01-home.png`、`03-quiz-picker.png`、`08-rank.png`、`09-profile.png` 均在本清单中。
