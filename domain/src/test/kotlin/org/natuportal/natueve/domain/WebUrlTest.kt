package org.natuportal.natueve.domain

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WebUrlTest {
    @Test
    fun `httpとhttpsの絶対URLは前後の空白を除いて開ける`() {
        listOf(
            "https://example.com",
            "http://example.com/path?q=1#top",
            "https://Example.com:8443/申し込み",
            "https://user@example.com/",
            "https://[::1]:8080/a",
        ).forEach { assertEquals(it, resolveSafeWebUrl("  $it\n")) }
    }

    @Test
    fun `スキームだけを小文字にし、ホスト名やパスは変えない`() {
        assertEquals(
            "https://Example.com:8443/申し込み?Q=A#Top",
            resolveSafeWebUrl("HTTPS://Example.com:8443/申し込み?Q=A#Top"),
        )
        assertEquals("http://example.com/HTTP://A", resolveSafeWebUrl("Http://example.com/HTTP://A"))
    }

    @Test
    fun `途中の空白は符号化する`() {
        assertEquals("https://example.com/a%20b.pdf", resolveSafeWebUrl("https://example.com/a b.pdf"))
    }

    @Test
    fun `httpとhttps以外やホスト名の無いものは開かない`() {
        listOf(
            null,
            "",
            "  ",
            "javascript:alert(1)",
            "intent://example.com#Intent;scheme=https;end",
            "file:///sdcard/a.pdf",
            "content://org.example/a",
            "tel:0312345678",
            "//example.com",
            "example.com",
            "https://",
            "https:///path",
            "https://?q=1",
            "https://exa mple.com",
            "https://example.com\\@evil.example",
            "https://example.com/a\nb",
            "https://example.com:port/",
        ).forEach { assertNull(resolveSafeWebUrl(it), "開いてはいけない: $it") }
    }

    @Test
    fun `Webのイベントのページを組み立てる`() {
        assertEquals("https://web.example/event/a1b2-c3", webEventPageUrl("https://web.example", "a1b2-c3"))
        assertEquals("https://web.example/event/a%2F%3F%E3%81%82", webEventPageUrl("https://web.example/", "a/?あ"))
    }

    @Test
    fun `Webの決まったページを組み立てる`() {
        mapOf(
            WebPage.ABOUT to "https://web.example/about",
            WebPage.FOR_ORGANIZERS to "https://web.example/for-organizers",
            WebPage.EVENT_POST to "https://web.example/event-post",
            WebPage.PRIVACY_POLICY to "https://web.example/privacy",
        ).forEach { (page, url) ->
            assertEquals(url, webPageUrl("https://web.example", page))
            assertEquals(url, webPageUrl("https://web.example/", page))
        }
    }

    @Test
    fun `Webの主催者のページを組み立て、IDが無ければ開かない`() {
        assertEquals("https://web.example/users/a1b2-c3", webUserPageUrl("https://web.example", "a1b2-c3"))
        assertEquals("https://web.example/users/a%2F%3F%E3%81%82", webUserPageUrl("https://web.example/", "a/?あ"))
        listOf(null, "", " ").forEach { assertNull(webUserPageUrl("https://web.example", it)) }
    }
}
