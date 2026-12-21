package org.natuportal.natueve.domain.event

/**
 * タグ名の照合のために文字列をそろえる。Web の normalizeTagName と同じく、全角半角（NFKC）と大文字小文字の違いを無視する。
 * NFKC の正規化は Kotlin の標準ライブラリに無いため、実装は :app に置く（ADR-0010 の決定 7）。
 */
fun interface TagNameNormalizer {
    fun normalize(value: String): String
}

/** 絞り込みのタグの検索で出す候補の最大数。 */
const val MAX_TAG_SUGGESTIONS = 30

/**
 * タグの検索の候補（Web の TagAutocomplete と同じルール）。
 * 入力の前後の空白を除き、正規化したタグ名に部分一致するもの。選んだタグは候補から除く。空の入力なら候補なし。
 */
fun searchTags(allTags: List<Tag>, query: String, selectedIds: Set<String>, normalizer: TagNameNormalizer): List<Tag> {
    val normalizedQuery = normalizer.normalize(query.trim())
    if (normalizedQuery.isEmpty()) return emptyList()
    return allTags
        .filter { it.id !in selectedIds && normalizer.normalize(it.name).contains(normalizedQuery) }
        .take(MAX_TAG_SUGGESTIONS)
}

/**
 * よく使うタグ。表示中のイベントに付いているタグを、付いている数の多い順に並べる（Web と同じ）。
 * 数が同じときは、先に出てきた順。
 */
fun frequentTags(events: List<EventSummary>): List<Tag> {
    val counts = LinkedHashMap<String, Pair<Tag, Int>>()
    events.flatMap { it.tags }.forEach { tag ->
        val current = counts[tag.id]
        counts[tag.id] = tag to (current?.second ?: 0) + 1
    }
    return counts.values.sortedByDescending { it.second }.map { it.first }
}
