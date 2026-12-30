package com.example.moshi.web;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * web.xml 安全配置回归测试。
 *
 * <p>把「会话 Cookie 显式 HttpOnly、只允许 Cookie 追踪、过滤器顺序、统一错误页、路由拦截映射」
 * 这几项写死在测试里，防止后续改动 web.xml 时无意改坏（对应《安全自查表》SEC-09 ~ SEC-11）。
 */
class WebXmlConfigTest {

    private static Document webXml;

    @BeforeAll
    static void loadWebXml() throws Exception {
        Path base = Path.of(System.getProperty("basedir", ".")).toAbsolutePath();
        Path path = base.resolve("src").resolve("main").resolve("webapp").resolve("WEB-INF").resolve("web.xml");
        assertTrue(Files.exists(path), "找不到 web.xml：" + path);
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        // 解析的是仓库内本地文件，禁用 DOCTYPE 避免解析器读取外部实体
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        webXml = factory.newDocumentBuilder().parse(path.toFile());
    }

    private static List<String> textsOf(String tagName) {
        List<String> values = new ArrayList<>();
        NodeList nodes = webXml.getElementsByTagName(tagName);
        for (int i = 0; i < nodes.getLength(); i++) {
            values.add(nodes.item(i).getTextContent().trim());
        }
        return values;
    }

    /** 只取 <filter> 下的 <filter-name>，不含 <filter-mapping> 里的引用。 */
    private static List<String> declaredFilterNames() {
        List<String> names = new ArrayList<>();
        NodeList filters = webXml.getElementsByTagName("filter");
        for (int i = 0; i < filters.getLength(); i++) {
            Element filter = (Element) filters.item(i);
            names.add(filter.getElementsByTagName("filter-name").item(0).getTextContent().trim());
        }
        return names;
    }

    /** 取某个过滤器在 <filter-mapping> 中声明的全部 url-pattern。 */
    private static List<String> mappedPatternsOf(String filterName) {
        List<String> patterns = new ArrayList<>();
        NodeList mappings = webXml.getElementsByTagName("filter-mapping");
        for (int i = 0; i < mappings.getLength(); i++) {
            Element mapping = (Element) mappings.item(i);
            String name = mapping.getElementsByTagName("filter-name").item(0).getTextContent().trim();
            if (!filterName.equals(name)) {
                continue;
            }
            NodeList urls = mapping.getElementsByTagName("url-pattern");
            for (int j = 0; j < urls.getLength(); j++) {
                patterns.add(urls.item(j).getTextContent().trim());
            }
        }
        return patterns;
    }

    @Test
    void declaresHttpOnlySessionCookieWithCookieTrackingOnly() {
        assertTrue(textsOf("session-timeout").contains("60"), "会话超时应为 60 分钟");
        assertTrue(textsOf("http-only").contains("true"),
                "会话 Cookie 必须在 web.xml 中显式声明 HttpOnly");
        assertEquals(List.of("COOKIE"), textsOf("tracking-mode"),
                "只允许 Cookie 追踪，禁用 ;jsessionid= 形式的 URL 重写");
    }

    @Test
    void declaresFilterChainInRequiredOrder() {
        assertEquals(List.of(
                        "encodingFilter",
                        "securityHeadersFilter",
                        "csrfFilter",
                        "sessionValidationFilter",
                        "authFilter",
                        "adminFilter"),
                declaredFilterNames(),
                "过滤器顺序必须是：编码 → 安全响应头 → CSRF → 会话校验 → 认证 → 授权（ADR-09）");

        assertEquals(List.of(
                        "/login", "/register", "/logout", "/quiz", "/tasks", "/assets", "/llm"),
                mappedPatternsOf("csrfFilter"),
                "所有状态变更入口都必须经过 CSRF 过滤");
        assertEquals(List.of("/profile", "/profile/*", "/tasks", "/assets", "/llm"),
                mappedPatternsOf("authFilter"),
                "登录保护范围被改动，请同步更新需求规格说明书与接口清单");
        assertEquals(List.of("/admin", "/admin/*"),
                mappedPatternsOf("adminFilter"),
                "后台入口必须经过管理员权限过滤");
    }

    @Test
    void declaresUnifiedErrorPagesWithoutLeakingDetails() {
        NodeList pages = webXml.getElementsByTagName("error-page");
        List<String> actual = new ArrayList<>();
        for (int i = 0; i < pages.getLength(); i++) {
            Element page = (Element) pages.item(i);
            actual.add(page.getElementsByTagName("error-code").item(0).getTextContent().trim()
                    + " -> " + page.getElementsByTagName("location").item(0).getTextContent().trim());
        }
        assertEquals(List.of(
                        "404 -> /WEB-INF/views/error-404.jsp",
                        "500 -> /WEB-INF/views/error-500.jsp"),
                actual,
                "404/500 必须统一走不泄露异常明细的错误页");
    }
}
