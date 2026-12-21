package org.natuportal.natueve.domain.region

/**
 * 地域の絞り込みで選んだもの。ルールは Web（src/utils/regionFilterState.ts）と同じ。
 *
 * - 地方・都道府県を選ぶと、配下の市区町村をすべて選んだ状態に広げる。
 * - 配下がすべて選ばれていれば上位も選んだことにし、1 つでも欠ければ上位は外す。
 * - 市区町村は「都道府県名 + 市区町村名」（[cityKey]）で持つ。府中市のように同じ名前の市が複数の県にあるため。
 *
 * @property regions 選んだ地方の名前。
 * @property prefectures 選んだ都道府県の名前。
 * @property cities 選んだ市区町村のキー（[cityKey]）。
 */
data class RegionSelection(
    val regions: Set<String> = emptySet(),
    val prefectures: Set<String> = emptySet(),
    val cities: Set<String> = emptySet(),
) {
    val isEmpty: Boolean get() = regions.isEmpty() && prefectures.isEmpty() && cities.isEmpty()
}

/** 市区町村を一意に表すキー。API の location に送る形（例: 福島県伊達市）と同じ。 */
fun cityKey(prefectureName: String, cityName: String): String = "$prefectureName$cityName"

internal fun Prefecture.cityKeys(): List<String> = cities.map { cityKey(name, it.name) }

internal fun List<Region>.allPrefectures(): List<Prefecture> = flatMap { it.prefectures }

// 市区町村の選択から、都道府県と地方の選択を計算し直す。
// 市区町村を持たない都道府県は市区町村から決められないため、今の選択をそのまま使う。
private fun syncAncestors(
    currentPrefectures: Set<String>,
    cities: Set<String>,
    regions: List<Region>,
): RegionSelection {
    val prefectures = regions.allPrefectures()
        .filter { prefecture ->
            if (prefecture.cities.isEmpty()) {
                prefecture.name in currentPrefectures
            } else {
                prefecture.cityKeys().all { it in cities }
            }
        }
        .mapTo(LinkedHashSet()) { it.name }
    val selectedRegions = regions
        .filter { region -> region.prefectures.all { it.name in prefectures } }
        .mapTo(LinkedHashSet()) { it.name }
    return RegionSelection(regions = selectedRegions, prefectures = prefectures, cities = cities)
}

/** 地方の選択を反転する。選ぶときは配下の市区町村をすべて選び、外すときはすべて外す。 */
fun RegionSelection.toggleRegion(regionName: String, regions: List<Region> = Regions.all): RegionSelection {
    val region = regions.firstOrNull { it.name == regionName } ?: return this
    val regionCityKeys = region.prefectures.flatMap { it.cityKeys() }.toSet()
    val lonePrefectures = region.prefectures.filter { it.cities.isEmpty() }.map { it.name }.toSet()
    val selected = regionName in this.regions
    val nextCities = if (selected) cities - regionCityKeys else cities + regionCityKeys
    val nextPrefectures = if (selected) prefectures - lonePrefectures else prefectures + lonePrefectures
    return syncAncestors(nextPrefectures, nextCities, regions)
}

/** 都道府県の選択を反転する。選ぶときは配下の市区町村をすべて選び、外すときはすべて外す。 */
fun RegionSelection.togglePrefecture(prefectureName: String, regions: List<Region> = Regions.all): RegionSelection {
    val prefecture = regions.allPrefectures().firstOrNull { it.name == prefectureName } ?: return this
    val keys = prefecture.cityKeys().toSet()
    val selected = prefectureName in prefectures
    val nextCities = if (selected) cities - keys else cities + keys
    // 市区町村を持たない都道府県は、都道府県そのものを反転する
    val nextPrefectures = when {
        keys.isNotEmpty() -> prefectures
        selected -> prefectures - prefectureName
        else -> prefectures + prefectureName
    }
    return syncAncestors(nextPrefectures, nextCities, regions)
}

/** 市区町村の選択を反転する。 */
fun RegionSelection.toggleCity(
    prefectureName: String,
    cityName: String,
    regions: List<Region> = Regions.all,
): RegionSelection {
    val key = cityKey(prefectureName, cityName)
    val nextCities = if (key in cities) cities - key else cities + key
    return syncAncestors(prefectures, nextCities, regions)
}

/**
 * 選んだ地域を API の location に送る値に変える（Web の buildLocationFilters と同じ）。
 *
 * - 市区町村をすべて選んだ都道府県は、都道府県名 1 件にまとめる。
 * - 一部だけ選んだ都道府県は「都道府県名 + 市区町村名」を送る。
 * - 全都道府県を選んだときは絞り込む意味が無いので、空にする（location を送らない）。
 */
fun RegionSelection.buildLocationFilters(regions: List<Region> = Regions.all): List<String> {
    val values = LinkedHashSet<String>()
    val allPrefectures = regions.allPrefectures()
    for (prefecture in allPrefectures) {
        val selectedCities = prefecture.cities.filter { cityKey(prefecture.name, it.name) in cities }
        when {
            prefecture.cities.isNotEmpty() && selectedCities.size == prefecture.cities.size ->
                values += prefecture.name

            selectedCities.isNotEmpty() ->
                selectedCities.forEach { values += cityKey(prefecture.name, it.name) }

            prefecture.name in prefectures -> values += prefecture.name
        }
    }
    if (allPrefectures.all { it.name in values }) return emptyList()
    return values.toList()
}
