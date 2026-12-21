package org.natuportal.natueve.domain.region

/** 地方（例: 関東）。配下に都道府県を持つ。 */
data class Region(val name: String, val hiragana: List<String>, val prefectures: List<Prefecture>)

/** 都道府県。配下に市区町村（東京都は特別区）を持つ。 */
data class Prefecture(val name: String, val hiragana: List<String>, val cities: List<City>)

/** 市区町村（東京都は特別区）。 */
data class City(val name: String, val hiragana: String)

/**
 * イベント一覧の地域の絞り込みで使う地域のデータ。
 * Web（NatuEve_Web_Frontend の src/constants/regions.ts）から取り込んだものを、ビルド時に生成している。
 */
object Regions {
    val all: List<Region> = RegionData.regions
}
