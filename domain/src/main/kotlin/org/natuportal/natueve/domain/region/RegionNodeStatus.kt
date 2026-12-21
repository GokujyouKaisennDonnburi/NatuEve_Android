package org.natuportal.natueve.domain.region

/** 地方・都道府県・市区町村の行のチェックの状態。 */
enum class RegionNodeStatus { CHECKED, INDETERMINATE, UNCHECKED }

/** 地方の行のチェックの状態。地方として選んでいれば全選択、配下を 1 つでも選んでいれば一部選択。 */
fun RegionSelection.regionStatus(regionName: String, regions: List<Region> = Regions.all): RegionNodeStatus {
    val region = regions.firstOrNull { it.name == regionName } ?: return RegionNodeStatus.UNCHECKED
    val anySelected = region.prefectures.any { prefecture ->
        prefecture.name in prefectures || prefecture.cityKeys().any { it in cities }
    }
    return when {
        regionName in this.regions -> RegionNodeStatus.CHECKED
        anySelected -> RegionNodeStatus.INDETERMINATE
        else -> RegionNodeStatus.UNCHECKED
    }
}

/** 都道府県の行のチェックの状態。都道府県として選んでいれば全選択、配下の市区町村を 1 つでも選んでいれば一部選択。 */
fun RegionSelection.prefectureStatus(prefectureName: String, regions: List<Region> = Regions.all): RegionNodeStatus {
    val anyCitySelected = regions.allPrefectures()
        .firstOrNull { it.name == prefectureName }
        ?.cityKeys()
        ?.any { it in cities } == true
    return when {
        prefectureName in prefectures -> RegionNodeStatus.CHECKED
        anyCitySelected -> RegionNodeStatus.INDETERMINATE
        else -> RegionNodeStatus.UNCHECKED
    }
}

/** 市区町村の行のチェックの状態。 */
fun RegionSelection.cityStatus(prefectureName: String, cityName: String): RegionNodeStatus =
    if (cityKey(prefectureName, cityName) in cities) RegionNodeStatus.CHECKED else RegionNodeStatus.UNCHECKED
