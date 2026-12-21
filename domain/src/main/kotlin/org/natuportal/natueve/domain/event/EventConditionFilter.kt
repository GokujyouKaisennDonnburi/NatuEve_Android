package org.natuportal.natueve.domain.event

/**
 * 「絞り込み」で選ぶ条件（タグと開催状況）。
 * Web の絞り込みには価格もあるが、API が価格の絞り込みに対応していないため入れない。
 */
data class EventConditionFilter(
    val tagIds: Set<String> = emptySet(),
    val statuses: Set<EventStatusFilter> = emptySet(),
) {
    val count: Int get() = tagIds.size + statuses.size

    fun toggleTag(tagId: String): EventConditionFilter =
        copy(tagIds = if (tagId in tagIds) tagIds - tagId else tagIds + tagId)

    fun toggleStatus(status: EventStatusFilter): EventConditionFilter =
        copy(statuses = if (status in statuses) statuses - status else statuses + status)
}

/** 「絞り込み」ボタンの表示。1 件のときは選んだもの、2 件以上のときは件数を出す（Web と同じ）。 */
sealed interface ConditionFilterLabel {
    data object None : ConditionFilterLabel

    data class SingleTag(val name: String) : ConditionFilterLabel

    data class SingleStatus(val status: EventStatusFilter) : ConditionFilterLabel

    data class Count(val count: Int) : ConditionFilterLabel
}

/**
 * 「絞り込み」ボタンの表示を決める。
 * 選んだタグがタグ一覧に見つからない（選んだ後に消えたなど）ときは、名前を出せないので件数にする。
 */
fun EventConditionFilter.label(allTags: List<Tag>): ConditionFilterLabel {
    val selectedTagId = tagIds.singleOrNull()
    val selectedStatus = statuses.singleOrNull()
    return when {
        count == 0 -> ConditionFilterLabel.None

        count > 1 -> ConditionFilterLabel.Count(count)

        selectedTagId != null ->
            allTags.firstOrNull { it.id == selectedTagId }
                ?.let { ConditionFilterLabel.SingleTag(it.name) }
                ?: ConditionFilterLabel.Count(1)

        selectedStatus != null -> ConditionFilterLabel.SingleStatus(selectedStatus)

        else -> ConditionFilterLabel.Count(count)
    }
}
