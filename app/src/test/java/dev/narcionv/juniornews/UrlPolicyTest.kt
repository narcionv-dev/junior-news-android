package dev.narcionv.juniornews

import dev.narcionv.juniornews.UrlPolicy.Route
import org.junit.Assert.assertEquals
import org.junit.Test

class UrlPolicyTest {

    @Test
    fun homeAndSubPathsAreInternal() {
        assertEquals(Route.INTERNAL, UrlPolicy.classify(UrlPolicy.HOME_URL))
        assertEquals(Route.INTERNAL, UrlPolicy.classify("https://narcionv-dev.github.io/junior-news-web"))
        assertEquals(
            Route.INTERNAL,
            UrlPolicy.classify("https://narcionv-dev.github.io/junior-news-web/issues/2026-12-28.html?from=archive#quiz")
        )
        assertEquals(
            Route.INTERNAL,
            UrlPolicy.classify("https://NARCIONV-DEV.github.io/junior-news-web/")
        )
    }

    @Test
    fun otherSitesAndPathsAreExternal() {
        assertEquals(Route.EXTERNAL, UrlPolicy.classify("https://example.com/"))
        assertEquals(Route.EXTERNAL, UrlPolicy.classify("https://narcionv-dev.github.io/kkabi-office/"))
        assertEquals(Route.EXTERNAL, UrlPolicy.classify("https://narcionv-dev.github.io/junior-news-web-other/"))
        assertEquals(Route.EXTERNAL, UrlPolicy.classify("https://narcionv-dev.github.io.evil.com/junior-news-web/"))
        assertEquals(Route.EXTERNAL, UrlPolicy.classify("http://narcionv-dev.github.io/junior-news-web/"))
        assertEquals(Route.EXTERNAL, UrlPolicy.classify("https://narcionv-dev.github.io/junior-news-web/../ai-office/"))
    }

    @Test
    fun disallowedSchemesAndBlankAreBlocked() {
        assertEquals(Route.BLOCK, UrlPolicy.classify(null))
        assertEquals(Route.BLOCK, UrlPolicy.classify(""))
        assertEquals(Route.BLOCK, UrlPolicy.classify("   "))
        assertEquals(Route.BLOCK, UrlPolicy.classify("javascript:alert(1)"))
        assertEquals(Route.BLOCK, UrlPolicy.classify("file:///data/data/dev.narcionv.juniornews/files/x.html"))
        assertEquals(Route.BLOCK, UrlPolicy.classify("content://com.example.provider/x"))
        assertEquals(Route.BLOCK, UrlPolicy.classify("intent://scan/#Intent;scheme=zxing;end"))
        assertEquals(Route.BLOCK, UrlPolicy.classify("mailto:someone@example.com"))
        assertEquals(Route.BLOCK, UrlPolicy.classify("about:blank"))
        assertEquals(Route.BLOCK, UrlPolicy.classify("https://[broken-url"))
        // 인코딩된 .. 경로로 /junior-news-web 밖으로 나가는 주소는 앱 안에서 열지 않고 기본 브라우저로 보낸다.
        assertEquals(
            Route.EXTERNAL,
            UrlPolicy.classify("https://narcionv-dev.github.io/junior-news-web/%2e%2e/ai-office/")
        )
    }
}
