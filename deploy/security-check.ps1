<#
.SYNOPSIS
    魔识 · 源码安全自查（静态扫描）。

.DESCRIPTION
    对应《docs/测试/安全自查表.md》的 SEC-01 ~ SEC-18：
    只读扫描仓库内的源码与配置，不连接数据库、不启动应用。
    每项输出 PASS / FAIL 与结论，存在 FAIL 时退出码为 1，可直接用于提交前复查。
    一次扫描的运行结果归档在 docs/测试/安全自查扫描输出.txt。

.EXAMPLE
    powershell -ExecutionPolicy Bypass -File deploy/security-check.ps1

.EXAMPLE
    powershell -ExecutionPolicy Bypass -File deploy/security-check.ps1 -Root 'D:\JavaEE实训\Java EE期末大作业'
#>
param(
    [string]$Root = (Split-Path -Parent $PSScriptRoot)
)

$ErrorActionPreference = 'Stop'

function Get-RepoFiles {
    param([string]$RelativeDir, [string[]]$Include)

    $dir = Join-Path $Root $RelativeDir
    if (-not (Test-Path -LiteralPath $dir)) {
        return @()
    }
    return @(Get-ChildItem -LiteralPath $dir -Recurse -File -Include $Include | ForEach-Object { $_.FullName })
}

$javaFiles = Get-RepoFiles 'src\main\java' @('*.java')
$jspFiles = Get-RepoFiles 'src\main\webapp' @('*.jsp', '*.jspf')
$daoFiles = @($javaFiles | Where-Object { $_ -match '\\dao\\' })
$errorPages = @($jspFiles | Where-Object { $_ -match 'error-(404|500)\.jsp$' })
$webXml = Join-Path $Root 'src\main\webapp\WEB-INF\web.xml'
$pom = Join-Path $Root 'pom.xml'
$gitignore = Join-Path $Root '.gitignore'
$headerFilter = Join-Path $Root 'src\main\java\com\example\moshi\web\filter\SecurityHeadersFilter.java'
$csrfFilter = Join-Path $Root 'src\main\java\com\example\moshi\web\filter\CsrfFilter.java'
$authService = Join-Path $Root 'src\main\java\com\example\moshi\service\AuthService.java'
$dbUtil = Join-Path $Root 'src\main\java\com\example\moshi\util\DBUtil.java'

$resultList = New-Object System.Collections.ArrayList

function Test-SecurityRule {
    param(
        [string]$Id,
        [string]$Title,
        [string]$Pattern,
        [string[]]$Paths,
        [ValidateSet('absent', 'present')]
        [string]$Expect
    )

    $hits = New-Object System.Collections.ArrayList
    $scanned = 0
    foreach ($path in $Paths) {
        if ([string]::IsNullOrWhiteSpace($path) -or -not (Test-Path -LiteralPath $path)) {
            continue
        }
        $scanned++
        $text = Get-Content -LiteralPath $path -Raw -Encoding UTF8
        if ($null -ne $text -and $text -match $Pattern) {
            [void]$hits.Add((Split-Path -Leaf $path))
        }
    }

    $pass = if ($Expect -eq 'absent') { $hits.Count -eq 0 } else { $hits.Count -gt 0 }
    $expectText = if ($Expect -eq 'absent') { '期望不出现' } else { '期望出现' }
    $detail = if ($pass) {
        if ($Expect -eq 'absent') { "未命中（扫描 $scanned 个文件）" } else { "命中（扫描 $scanned 个文件）" }
    } else {
        if ($hits.Count -gt 0) { '命中文件：' + (($hits | Select-Object -Unique) -join ', ') } else { "未命中（扫描 $scanned 个文件）" }
    }

    [void]$resultList.Add([pscustomobject]@{
            Id     = $Id
            Title  = $Title
            Pass   = $pass
            Expect = $expectText
            Detail = $detail
        })

    $tag = if ($pass) { 'PASS' } else { 'FAIL' }
    Write-Host ("[{0}] {1} | {2}（{3}）-> {4}" -f $tag, $Id, $Title, $expectText, $detail)
}

Write-Host '魔识 · 源码安全自查（对应 docs/测试/安全自查表.md）'
Write-Host ("仓库根：{0}" -f $Root)
Write-Host ("时间：{0}" -f (Get-Date -Format 'yyyy-MM-dd HH:mm:ss zzz'))
Write-Host ("PowerShell：{0}" -f $PSVersionTable.PSVersion.ToString())
Write-Host ("扫描文件：Java {0} 个，JSP/JSPF {1} 个，配置 3 个" -f $javaFiles.Count, $jspFiles.Count)
Write-Host ''

# ---- SQL 注入与数据访问 ----
Test-SecurityRule 'SEC-01' '源码不使用 Statement 拼接 SQL' '\.createStatement\s*\(' $javaFiles 'absent'
Test-SecurityRule 'SEC-02' 'DAO 使用 PreparedStatement 占位符' 'prepareStatement\s*\(' $daoFiles 'present'
Test-SecurityRule 'SEC-03' '不使用 Jakarta 命名空间（JavaEE 8 基线）' 'jakarta\.' (@($javaFiles) + @($jspFiles) + @($pom)) 'absent'

# ---- 敏感信息与配置 ----
Test-SecurityRule 'SEC-04' '源码不写死口令 / 密钥字面量' '(?i)\b(password|passwd|secret|api_?key)\b\s*=\s*"[^"\r\n]{3,}"' $javaFiles 'absent'
Test-SecurityRule 'SEC-05' '数据库配置来自环境变量或 JVM 系统属性' 'System\.(getenv|getProperty)\(' @($dbUtil) 'present'
Test-SecurityRule 'SEC-06' '不向标准输出打印堆栈（printStackTrace / System.out）' 'printStackTrace|System\.out\.print' $javaFiles 'absent'

# ---- 输入输出与文件 ----
Test-SecurityRule 'SEC-07' 'JSP 不含 Java scriptlet（只用 JSTL / EL）' '<%(?!@|--|=|!)' $jspFiles 'absent'
Test-SecurityRule 'SEC-08' '错误页不输出异常明细' '(?i)(exception|stackTrace|getMessage\(\))' $errorPages 'absent'

# ---- 会话与传输 ----
Test-SecurityRule 'SEC-09' 'web.xml 显式声明会话 Cookie HttpOnly' '<http-only>\s*true\s*</http-only>' @($webXml) 'present'
Test-SecurityRule 'SEC-10' 'web.xml 只允许 Cookie 追踪会话（禁用 URL 重写）' '<tracking-mode>\s*COOKIE\s*</tracking-mode>' @($webXml) 'present'
Test-SecurityRule 'SEC-11' '代码未使用 encodeURL / encodeRedirectURL' 'encodeURL|encodeRedirectURL' $javaFiles 'absent'

# ---- 认证、授权与请求防护 ----
Test-SecurityRule 'SEC-12' '安全响应头过滤器设置 CSP 与 X-Frame-Options' '(?s)(?=.*Content-Security-Policy)(?=.*X-Frame-Options)' @($headerFilter) 'present'
Test-SecurityRule 'SEC-13' 'CSRF 校验使用常量时间比较' 'MessageDigest\.isEqual' @($csrfFilter) 'present'
Test-SecurityRule 'SEC-14' '口令摘要使用 BCrypt' 'BCrypt' @($authService) 'present'

# ---- 依赖与交付配置 ----
Test-SecurityRule 'SEC-15' 'pom.xml 以 WAR 打包交付' '<packaging>war</packaging>' @($pom) 'present'
Test-SecurityRule 'SEC-16' 'pom.xml 不引入 Spring 等课程基线外框架' '(?i)spring' @($pom) 'absent'
Test-SecurityRule 'SEC-17' 'pom.xml 声明 Servlet API 为 provided' '<scope>provided</scope>' @($pom) 'present'
Test-SecurityRule 'SEC-18' '.gitignore 忽略 .env、target/ 与 *.log' '(?s)(?=.*(?m)^\.env\s*$)(?=.*(?m)^target/\s*$)(?=.*(?m)^\*\.log)' @($gitignore) 'present'

$failed = @($resultList | Where-Object { -not $_.Pass })
Write-Host ''
Write-Host ("汇总：{0} 项检查，通过 {1}，未通过 {2}" -f $resultList.Count, ($resultList.Count - $failed.Count), $failed.Count)

if ($failed.Count -gt 0) {
    Write-Host ('未通过项：' + (($failed | ForEach-Object { $_.Id }) -join ', '))
    exit 1
}
exit 0
