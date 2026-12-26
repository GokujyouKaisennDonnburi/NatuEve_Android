# ADR-0011: 画像の読み込みに Coil 3 を使い、ディスクにはキャッシュしない

- ステータス: Accepted
- 日付: 2026-12-21
- 関連: #7, #40, ADR-0003, ADR-0008, ADR-0009, ADR-0010

## コンテキストと課題

イベント一覧（#40）のカードに、イベントの写真（`thumbnailUrl`）と主催者のアバター（`avatarUrl`）を出す。Compose で URL の画像を出すには画像読み込みのライブラリが要るが、親 Issue #7 の採用バージョン表には無い。#40 で計画担当に相談し、人の判断で Coil 3（`coil-compose` + `coil-network-ktor3`）の追加が決まった。

写真には撮影した場所の位置情報（EXIF）が残っている可能性がある。画像読み込みのライブラリは一般に画像を端末のストレージにキャッシュするので、そのままでは「生の座標を端末内の保存領域に残さない」（親 Issue #7 の CRITICAL）に反するおそれがある。

## 決定

画像の読み込みに Coil 3（BOM 3.7.0。`coil-compose` と `coil-network-ktor3`）を使う。`ImageLoader` は **ディスクキャッシュを無効**（`diskCache(null)`）にし、**メモリキャッシュだけ**を使う。設定は `NatuEveApplication`（`SingletonImageLoader.Factory`）の 1 か所に置く。

| ライブラリ | 版 | 用途 |
|---|---|---|
| `io.coil-kt.coil3:coil-bom` | 3.7.0 | Coil の版をそろえる |
| `io.coil-kt.coil3:coil-compose` | BOM | Compose の `AsyncImage` |
| `io.coil-kt.coil3:coil-network-ktor3` | BOM | 画像の取得に Ktor 3 を使う |

## 理由

- **ディスクキャッシュを無効にする**: 写真の EXIF に位置情報が残っていても、端末のストレージに書き出さなければ「端末内の保存領域に残さない」を守れる。アプリが終われば消えるメモリキャッシュだけにする。画像を EXIF ごと保存しないかは人の注意ではなく設定で保証する（ADR-0003 で Logging プラグインを入れないのと同じ考え方）。
- **Coil 3**: Kotlin Multiplatform に対応している（ADR-0010 の決定 8）。Compose 向けの API（`AsyncImage`）が標準で、Kotlin で書かれている。
- **`coil-network-ktor3`**: 通信は Ktor に決まっている（ADR-0003）。OkHttp を直接使う `coil-network-okhttp` より、iOS でも同じ形で使える。Ktor の版は Ktor BOM（3.6.3）にそろえる。
- **3.7.0**: 2026-12-21 に Maven Central と GitHub Releases で最新の安定版（2026-12-08 公開）であることを確かめた。Kotlin 2.5.0 でビルドされている。alpha / beta / RC ではない（ADR-0008）。

確認した公式情報:

- Coil のリリース: https://github.com/coil-kt/coil/releases/tag/3.7.0
- Maven Central（coil-bom）: https://repo1.maven.org/maven2/io/coil-kt/coil3/coil-bom/

## 影響（結果）

### 良い影響
- 写真の EXIF が端末のストレージに残らない。アプリの `cache/` に画像のファイルができないことを、エミュレータで確かめた（#40）。
- 画像の取得も Ktor を通るので、通信の仕組みが 1 つにまとまる。

### トレードオフ・制約
- アプリを起動し直すたびに画像を取り直すので、通信量が増え、表示が少し遅くなる。
- 画像の通信も本文をログに出さない（Ktor の Logging プラグインは入れない。ADR-0003）。
- 新しく `ImageLoader` を作るときは、必ず `diskCache(null)` にする。
- 写真の配信ドメイン（stg `assets-dev.natuportal.org`、prod `assets.natuportal.org`）は、最小 TLS を 1.2 にする。1.3 限定にすると Android 8〜9 で写真が出ない（標準の TLS が 1.3 を既定で使うのは Android 10 から。#45）。設定は Cloudflare にあり、このリポジトリには無い。

## 検討した代替案

- **Glide**: Android で実績が長い / Android 専用で KMP に対応していない（ADR-0010 の決定 8）。不採用。
- **Landscapist**: Coil や Glide を包んで Compose 向けにするライブラリ / 結局 Coil か Glide を中で使うので、依存が 1 つ増えるだけ。不採用。
- **Coil 3 をディスクキャッシュありのまま使う**: 通信量は減る / 写真の EXIF の位置情報が端末に残るおそれがある。不採用。
- **画像を出さない**: 依存が増えない / Web のカードと構成が大きく変わる。人の判断で不採用。
