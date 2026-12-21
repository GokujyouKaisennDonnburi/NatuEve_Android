package org.natuportal.natueve.domain.region

/** 「地域」ボタンの表示。1 件のときは選んだ名前、2 件以上のときは件数を出す（Web と同じ）。 */
sealed interface RegionFilterLabel {
    data object None : RegionFilterLabel

    data class Single(val name: String) : RegionFilterLabel

    data class Count(val count: Int) : RegionFilterLabel
}

/**
 * 「地域」ボタンの表示を決める。
 * 全選択の地方・都道府県は配下を数えず 1 件と数える（例: 「近畿」を選んだだけなら 1 件）。
 * 市区町村は都道府県名を付けない名前で出す（例: 地域：神戸市）。
 */
fun RegionSelection.label(regions: List<Region> = Regions.all): RegionFilterLabel {
    val names = mutableListOf<String>()
    for (region in regions) {
        if (regionStatus(region.name, regions) == RegionNodeStatus.CHECKED) {
            names += region.name
            continue
        }
        for (prefecture in region.prefectures) {
            if (prefectureStatus(prefecture.name, regions) == RegionNodeStatus.CHECKED) {
                names += prefecture.name
                continue
            }
            prefecture.cities
                .filter { cityKey(prefecture.name, it.name) in cities }
                .forEach { names += it.name }
        }
    }
    return when (names.size) {
        0 -> RegionFilterLabel.None
        1 -> RegionFilterLabel.Single(names.single())
        else -> RegionFilterLabel.Count(names.size)
    }
}
