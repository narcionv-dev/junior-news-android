package dev.narcionv.juniornews

import java.net.URI
import java.net.URLDecoder
import java.util.Locale

/**
 * WebView 안에서 열어도 되는 주소인지 판단하는 순수 정책 함수 모음.
 * Android 프레임워크에 의존하지 않으며 상태·Context·View 를 전혀 보관하지 않는다.
 */
object UrlPolicy {

    const val HOME_URL = "https://narcionv-dev.github.io/junior-news-web/"
    const val ALLOWED_HOST = "narcionv-dev.github.io"
    const val ALLOWED_PATH_PREFIX = "/junior-news-web"

    enum class Route {
        /** 앱 WebView 안에서 그대로 이동한다. */
        INTERNAL,
        /** 기본 브라우저(ACTION_VIEW)로 연다. */
        EXTERNAL,
        /** 허용하지 않는 스킴·잘못된 주소라 차단한다. */
        BLOCK,
    }

    /**
     * - 같은 host + `/junior-news-web` 경로(하위 경로 포함)의 https 주소만 INTERNAL
     * - 그 밖의 http/https 주소는 EXTERNAL
     * - javascript:, file:, content:, intent:, mailto:, about: 등은 BLOCK
     */
    fun classify(rawUrl: String?): Route {
        val url = rawUrl?.trim().orEmpty()
        if (url.isEmpty()) return Route.BLOCK

        val uri = try {
            URI(url).normalize()
        } catch (_: Exception) {
            return Route.BLOCK
        }

        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return Route.BLOCK
        if (scheme != "https" && scheme != "http") return Route.BLOCK

        val host = uri.host?.lowercase(Locale.ROOT) ?: return Route.BLOCK
        val path = decodedPath(uri)

        val isInternal = scheme == "https" &&
            host == ALLOWED_HOST &&
            hasAllowedPath(path)

        return if (isInternal) Route.INTERNAL else Route.EXTERNAL
    }

    private fun decodedPath(uri: URI): String {
        val raw = uri.rawPath ?: uri.path ?: "/"
        val decoded = try {
            URLDecoder.decode(raw, "UTF-8")
        } catch (_: Exception) {
            return "\u0000"
        }
        // 인코딩된 .. 같은 변칙 경로는 앱 내부로 취급하지 않는다.
        if (decoded.contains('\u0000') || decoded.contains("..")) return "\u0000"
        return decoded.ifEmpty { "/" }
    }

    private fun hasAllowedPath(path: String): Boolean {
        if (path == ALLOWED_PATH_PREFIX) return true
        if (!path.startsWith("$ALLOWED_PATH_PREFIX/")) return false
        return true
    }
}
