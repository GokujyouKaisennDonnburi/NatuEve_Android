# Web から取り込んだ画像とアイコン

取り込み元は [NatuEve_Web_Frontend](https://github.com/GokujyouKaisennDonnburi/NatuEve_Web_Frontend) のコミット `472cec62f8f9e6e06071711dea0753c22492e7c8`（PR #533。取り込んだ日: 2026-12-26）。
Web 側で画像が変わったら、読むコミットを決めて取り込み直し、この表も直す。

## 画像（`app/src/main/res/drawable-nodpi/`）

| アプリのファイル | Web のファイル | 加工 |
|---|---|---|
| `hero_participant_mobile.webp` | `public/images/hero_participant_mobile.webp` | なし |
| `hero_participant_desktop.webp` | `public/images/hero_participant_desktop.webp` | なし |
| `hero_organizer_mobile.webp` | `public/images/hero_organizer_mobile.webp` | なし |
| `hero_organizer_desktop.webp` | `public/images/hero_organizer_desktop.webp` | なし |
| `web_logo.png` | `src/assets/images/NatuEve_logo.png` | 1024px（1.4MB）を 192px に縮小 |
| `web_leaf_pattern.png` | `public/images/bg_common_01.png` | 柄の 1 周期（左上の 347px 四方）を切り出し、葉の濃さだけを透明度として残した。色は `ui/theme/Color.kt` の `leafPattern` で付ける |

## アプリのアイコン

元の画像は Web の `src/assets/images/NatuEve_logo.png`（1024px。コミットは上と同じ）。stg と prod で同じものを使う。

| アプリのファイル | 内容 |
|---|---|
| `app/src/main/res/mipmap-anydpi/ic_launcher.xml` | アダプティブアイコン（背景・前景・単色） |
| `app/src/main/res/drawable/ic_launcher_foreground.xml` | 鳥とチケットのベクター。前景と単色で共用する |
| `app/src/main/res/values/colors.xml` | 背景 `#FFFFFF`、鳥 `#131313`（元の画像の不透明な部分の中央値） |
| `docs/store/play_icon_512.png` | Google Play のストア用（512px、白背景、角丸・影なし）。APK には入らない |

加工のしかた:

1. 透明度（0〜255）が 128 未満の部分は影なので落とす。
2. 4 倍に拡大し、輪郭のぎざぎざを消すために半径 6px（元の画像で 1.5px）のガウスぼかしをかけ、透明度 128 の線を potrace（potracer。`turdsize=20`、`alphamax=1.0`、`opttolerance=1`）でベクターにする。
3. 鳥とチケットを囲む四角形の中心（元の画像の 511.5, 511.5）をアイコンの中心に合わせ、全体が直径 66dp の円に収まる大きさにする。
4. ストア用は、同じベクターの中央 72dp（端末で見える範囲）を 512px に描いたもの。

元の画像との輪郭のずれは、1024px の元の画像で 1px 未満。

## アイコン（`app/src/main/res/drawable/`）

次のアイコンは、Web が使っている [Lucide](https://lucide.dev/) v0.525.0 の SVG をベクター drawable に書き直したもの。ライブラリは足していない。

| アプリのファイル | Lucide の名前 |
|---|---|
| `ic_arrow_up.xml` | arrow-up |
| `ic_book_open.xml` | book-open |
| `ic_calendar_days.xml` | calendar-days |
| `ic_chevron_left.xml` / `ic_chevron_right.xml` | chevron-left / chevron-right |
| `ic_circle_play.xml` | circle-play |
| `ic_description.xml` | file-text |
| `ic_external_link.xml` | external-link |
| `ic_help.xml` | circle-question-mark（Web での名前は CircleHelp） |
| `ic_pause.xml` / `ic_play.xml` | pause / play |
| `ic_place.xml` | map-pin |
| `ic_search.xml` | search |
| `ic_sort.xml` | arrow-up-down |
| `ic_users.xml` | users |
| `ic_yen.xml` | japanese-yen |

そのほかのアイコン（`ic_check.xml`、`ic_expand_less.xml`、`ic_expand_more.xml`）は Material Icons（Apache License 2.0）。

### Lucide のライセンス

```
ISC License

Copyright (c) for portions of Lucide are held by Cole Bemis 2013-2022 as part of Feather (MIT). All other copyright (c) for Lucide are held by Lucide Contributors 2022.

Permission to use, copy, modify, and/or distribute this software for any
purpose with or without fee is hereby granted, provided that the above
copyright notice and this permission notice appear in all copies.

THE SOFTWARE IS PROVIDED "AS IS" AND THE AUTHOR DISCLAIMS ALL WARRANTIES
WITH REGARD TO THIS SOFTWARE INCLUDING ALL IMPLIED WARRANTIES OF
MERCHANTABILITY AND FITNESS. IN NO EVENT SHALL THE AUTHOR BE LIABLE FOR
ANY SPECIAL, DIRECT, INDIRECT, OR CONSEQUENTIAL DAMAGES OR ANY DAMAGES
WHATSOEVER RESULTING FROM LOSS OF USE, DATA OR PROFITS, WHETHER IN AN
ACTION OF CONTRACT, NEGLIGENCE OR OTHER TORTIOUS ACTION, ARISING OUT OF
OR IN CONNECTION WITH THE USE OR PERFORMANCE OF THIS SOFTWARE.
```
