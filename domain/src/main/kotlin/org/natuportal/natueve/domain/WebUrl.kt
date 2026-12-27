package org.natuportal.natueve.domain

// http / https で、ホスト名がある絶対 URL。「\」はブラウザによって「/」と読まれ、ホスト名を偽れるので認めない
private val SAFE_WEB_URL = Regex(
    """https?://(?:[^\s/?#@\\]*@)?(?:\[[0-9a-f:.]+]|[^\s/?#@:\\\[\]]+)(?::\d{1,5})?(?:[/?#].*)?""",
    RegexOption.IGNORE_CASE,
)

/**
 * 端末のアプリで開いてよい URL か確かめ、開く URL を返す。開いてはいけないものは null（Web の resolveSafeExternalUrl に当たる）。
 * API の文字列をそのまま開くと、`javascript:` や `intent:` などで別の動作をさせられるため、必ずこれを通す。
 * スキームは小文字にそろえる。Android は大文字と小文字を区別するので、`HTTPS:` のままでは開けるアプリが見つからない。
 */
fun resolveSafeWebUrl(value: String?): String? {
    val url = value?.trim().orEmpty()
    if (url.any { it.isISOControl() } || !SAFE_WEB_URL.matches(url)) return null
    val scheme = url.substringBefore(':')
    return scheme.lowercase() + url.removePrefix(scheme).replace(" ", "%20")
}

/** アプリから開く、決まった場所にある Web のページ。 */
enum class WebPage(internal val path: String) {
    /** 参加者向けの説明。 */
    ABOUT("about"),

    /** 主催者向けの説明。 */
    FOR_ORGANIZERS("for-organizers"),

    /** イベントの投稿。 */
    EVENT_POST("event-post"),

    PRIVACY_POLICY("privacy"),
}

/** Web の決まったページの URL。 */
fun webPageUrl(webBaseUrl: String, page: WebPage): String = "${webBaseUrl.trimEnd('/')}/${page.path}"

/** Web のイベント詳細ページの URL。 */
fun webEventPageUrl(webBaseUrl: String, eventId: String): String =
    "${webBaseUrl.trimEnd('/')}/event/${encodePathSegment(eventId)}"

/** Web の利用者（主催者）のページの URL。ID が無ければ、開く先が無いので null。 */
fun webUserPageUrl(webBaseUrl: String, profileId: String?): String? =
    profileId?.takeIf { it.isNotBlank() }?.let { "${webBaseUrl.trimEnd('/')}/users/${encodePathSegment(it)}" }

private val URL_UNRESERVED = (('a'..'z') + ('A'..'Z') + ('0'..'9') + "-_.~".toList()).toSet()

// ID は UUID のはずだが、想定外の文字が入っても別のページを指さないように符号化する
private fun encodePathSegment(value: String): String = buildString {
    value.encodeToByteArray().forEach { byte ->
        val char = byte.toInt().toChar()
        if (char in URL_UNRESERVED) {
            append(char)
        } else {
            append('%').append(byte.toUByte().toString(radix = 16).uppercase().padStart(2, '0'))
        }
    }
}
