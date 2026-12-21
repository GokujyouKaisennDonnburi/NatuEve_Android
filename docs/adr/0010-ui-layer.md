# ADR-0010: UI 層は ViewModel と UiState の単方向データフローにし、ルールは domain に置く

- ステータス: Accepted
- 日付: 2026-12-21
- 関連: #7, #39, ADR-0001, ADR-0002, ADR-0004

## コンテキストと課題

これから画面を作り始める。画面ごとに書き方がばらつくと、ルール（入力チェックや判定）が ViewModel や Compose に散らばり、テストしにくくなる。また、将来 iOS 版を作る可能性がある（KMP か Swift かは未定）。そのときに `:domain` をそのまま使えるよう、UI とルールの関心を分けておきたい。

決めること:

- UI 層の置き場所とファイルの分け方
- 画面・ViewModel・UiState の間のデータの流れ
- ルールを書く場所と、ViewModel が呼んでよいもの
- Android 固有の機能（位置情報、カメラなど）の扱い
- Koin と Navigation 3 での ViewModel の作り方と破棄のタイミング
- KMP に移行するかどうか

## 決定

Android 公式のアーキテクチャガイド（UI 層・ドメイン層・データ層）に合わせ、次のとおりにする。

1. **層とモジュール**: UI 層 = `:app`、ドメイン層 = `:domain`、データ層 = `:data`（ADR-0001 の 3 モジュールのまま）。
2. **機能ごとのパッケージ**: `:app` の `ui/<機能>/` に、`XxxScreen.kt`（Compose）、`XxxViewModel.kt`、`XxxUiState.kt` を置く。
3. **単方向データフロー**:
   - ViewModel は画面の状態を `StateFlow<XxxUiState>` で公開する。
   - 画面は `collectAsStateWithLifecycle()` で集めて描く。
   - 利用者の操作は、画面から ViewModel の関数を呼んで伝える。画面が状態を直接書き換えない。
4. **ルールは `:domain`**: 入力チェック、並び替え、判定などのルールは `:domain`（UseCase やモデル）に書き、ViewModel や Compose に書かない。**座標の公開判定はアプリでは作らない**（API サーバーの責務。親 Issue #7 の CRITICAL）。
5. **ViewModel が呼ぶもの**: `:domain` の UseCase と Repository インターフェースだけ。`:data` のクラス（Ktor の `HttpClient`、生成した API の型、Repository の実装など）を直接使わない。
6. **画面（Compose）の役目**: UiState を描き、操作を ViewModel に伝えるだけ。ルールや通信を書かない。
7. **Android 固有の機能**: 位置情報、カメラ、ファイル、端末内保存などは、`:domain` にインターフェースを置き、実装は `:app` か `:data` に置く。`:domain` は Android / Java 固有の API に依存させない（ADR-0001）。
8. **ライブラリの選び方**: 同じ目的なら、iOS でも使えるもの（Kotlin Multiplatform 対応）を優先する。
9. **KMP には今は移行しない**: iOS 版を作ると決まってから移行する。
10. **Koin**: ViewModel は Koin のモジュールで `viewModel { }` で登録し、画面では `koinViewModel()` で受け取る。
11. **Navigation 3**: `NavDisplay` に `entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator(), rememberViewModelStoreNavEntryDecorator())` をこの順で入れ（`entryDecorators` を指定すると既定のデコレーターが置き換わるため、`rememberSaveableStateHolderNavEntryDecorator()` も明示する）、画面（entry）ごとに ViewModel を持たせる。`rememberViewModelStoreNavEntryDecorator()` は `lifecycle-viewmodel-navigation3` にある。entry がバックスタックから外れたら、その ViewModel は破棄される。

追加した依存（`:app`）:

| ライブラリ | 版 | 用途 |
|---|---|---|
| `androidx.lifecycle:lifecycle-viewmodel-compose` | 2.11.1 | Compose から ViewModel を使う |
| `androidx.lifecycle:lifecycle-runtime-compose` | 2.11.1 | `collectAsStateWithLifecycle()` |
| `androidx.lifecycle:lifecycle-viewmodel-navigation3` | 2.11.1 | Navigation 3 の entry ごとの ViewModel |
| `org.jetbrains.kotlinx:kotlinx-coroutines-test` | coroutines BOM 1.11.0 | ViewModel の単体テスト（`testImplementation`） |

Koin の ViewModel 対応は、既存の `koin-androidx-compose`（Koin BOM 4.2.2）で足りる。これが `koin-compose-viewmodel`（`koinViewModel()`）と `koin-core-viewmodel`（`viewModel { }`）を連れてくる。`koinViewModel()` は Compose の `LocalViewModelStoreOwner` を使うので、Navigation 3 の entry ごとの ViewModelStore にそのまま乗る。

## 理由

- **公式ガイドに合わせる**: 書き方の根拠を公式ドキュメントに置けるので、人も AI も同じ形で書ける。レビューでも「ガイドどおりか」で判断できる。
- **単方向データフロー**: 状態の持ち主が ViewModel 1 つに決まるので、画面の表示が状態から一意に決まる。`collectAsStateWithLifecycle()` は画面が見えていないときに集めるのを止めるので、無駄な処理をしない。
- **ルールを `:domain` に置く**: `:domain` は純粋な Kotlin なので、Android の端末やエミュレータ無しで単体テストできる。iOS 版を作るときにも、ルールをそのまま使い回せる（KMP の場合）か、少なくとも仕様の正本になる（Swift の場合）。
- **ViewModel から `:data` を直接使わない**: 通信の方式や API の型が変わっても、ViewModel と画面に影響しない。テストでは Repository インターフェースの偽物を渡せる。
- **Android 固有の機能をインターフェースで隠す**: `:domain` の純粋さを保ち、iOS では同じインターフェースを iOS 側で実装すればよい。
- **KMP 対応のライブラリを優先する**: iOS で KMP を選んだときに、ライブラリを入れ替えずに済む。今使っている Ktor、kotlinx.serialization、kotlinx-coroutines、kotlinx-datetime、Koin、supabase-kt、androidx.lifecycle（ViewModel）、`navigation3-runtime`、`lifecycle-viewmodel-navigation3` は KMP に対応している。ただし androidx の `navigation3-ui`（`NavDisplay`）は Android 向けだけ（他のプラットフォームはスタブ）なので、iOS で UI まで共通にするなら JetBrains の Compose Multiplatform 版が別に要る。
- **KMP に今は移行しない**: iOS 版を作るか、作るなら KMP か Swift かがまだ決まっていない。今 KMP の構成（`kotlin("multiplatform")`、`commonMain` など）にすると、ビルド設定が複雑になり、使わないかもしれない iOS のために手間を払うことになる。`:domain` を純粋な Kotlin に保っておけば、後から KMP のモジュールに変えるのは大きな作業にならない。
- **Koin の `viewModel { }` / `koinViewModel()`**: DI は Koin に決まっている（ADR-0004）。追加のライブラリ無しで ViewModel を注入できる。
- **Navigation 3 で entry ごとに ViewModel を持たせる**: Navigation 3 の既定では、ViewModel は Activity に紐づき、画面を閉じても残る。entry ごとにすると、画面を閉じたときに状態とコルーチンが片付き、同じ画面を開き直したときに古い状態が残らない。

確認した公式情報:

- アーキテクチャガイド: https://developer.android.com/topic/architecture
- UI 層: https://developer.android.com/topic/architecture/ui-layer
- ドメイン層: https://developer.android.com/topic/architecture/domain-layer
- Lifecycle のリリース: https://developer.android.com/jetpack/androidx/releases/lifecycle
- Navigation 3 で ViewModel を entry ごとに持たせる（Scoping ViewModel instances to NavEntry objects）: https://developer.android.com/guide/navigation/navigation-3/save-state
- Koin の `koinViewModel()`: https://insert-koin.io/docs/reference/koin-compose/compose-viewmodel/

## 影響（結果）

### 良い影響
- 画面ごとの書き方がそろい、AI に任せても形がぶれにくい。
- ルールが `:domain` に集まるので、単体テストで確かめやすい。
- iOS 版を作ると決まったときに、`:domain` とライブラリの多くをそのまま使える。

### トレードオフ・制約
- 小さな画面でも Screen / ViewModel / UiState の 3 ファイルを作るので、ファイル数が増える。
- Koin は実行時に依存を解決するので、ViewModel の登録漏れは画面を開いたときに分かる（ADR-0004 と同じ）。
- `NavDisplay` に `rememberViewModelStoreNavEntryDecorator()` を入れ忘れると、ViewModel が Activity に紐づいて画面を閉じても残る。`entryDecorators` を指定したときに `rememberSaveableStateHolderNavEntryDecorator()` を入れ忘れると、entry の `rememberSaveable` の状態が保存されない。画面を作る Issue で 2 つとも決定 11 の順で入れる。
- KMP に移行するときは、そのときに改めてモジュール構成とビルド設定を見直す ADR を書く。

## 検討した代替案

- **ViewModel を使わず、Compose の `remember` だけで状態を持つ**: 画面の回転などで状態が消え、ルールが Compose に入りやすい / 不採用。
- **画面ごとに状態を複数の `StateFlow` で公開する**: 画面の状態の組み合わせが分かりにくくなる / 不採用（1 画面 1 つの UiState にする）。
- **ViewModel から `:data` の Repository 実装を直接使う**: `:domain` のインターフェースを経ないと、テストで差し替えにくく、iOS で使い回せない / 不採用。
- **今すぐ KMP の構成にする**: iOS をやるか決まっていないのにビルドが複雑になる / 不採用（iOS をやると決まってから）。
- **ViewModel を Activity に紐づけたままにする（Navigation 3 の既定）**: 画面を閉じても ViewModel が残る / 不採用。
- **Koin の `koin-compose-navigation3` を追加する**: Koin のモジュールで Navigation 3 の entry を宣言できるが、ViewModel を entry ごとに持たせるだけなら不要。親 Issue #7 の表に無い / 今は不採用。
