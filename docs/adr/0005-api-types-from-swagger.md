# ADR-0005: API の型を swagger.yaml の取り込みから生成する

- ステータス: Accepted
- 日付: 2026-12-21
- 関連: #7, #10, PR #27, ADR-0003, ADR-0007

## コンテキストと課題

Web と同じ既存の NatuEve_API を使い、API 側は変更しない。リクエスト・レスポンスの型を手で書くと、API の変更と食い違う。NatuEve_API の `api/swagger.yaml` は Swagger 2.0 で、モデル名に長い接頭辞 `github_com_GokujyouKaisennDonnburi_NatuEve_API_internal_model.` が付いている。

## 決定

NatuEve_API の `api/swagger.yaml` を、**コミット SHA を固定して**リポジトリの `api/` に取り込み（取得元は `api/SOURCE.md`）、OpenAPI Generator 7.28.0（`kotlin` ジェネレーター、kotlinx_serialization）でモデルだけを `:data/build/generated/` に生成する。生成物は Git に入れず、手で編集しない。

- **ビルド時にネットを使わない。** 取り込みは `./gradlew updateApiSpec -Pref=<40 桁のコミット SHA かブランチ名>` を明示的に実行したときだけ（ブランチ名は SHA に解決される）。
- **接頭辞の除去は `build/` のコピーで行う。** `prepareApiSpec` が接頭辞を取り除いたコピーを `build/` に作り、それを入力にする。`api/swagger.yaml` 自体は加工しない。
- **`type: number` は `kotlin.Double` にする。**
- **短い SHA は受け付けない。** `updateApiSpec` は、40 桁の 16 進数を SHA、7〜39 桁の 16 進数（短い SHA）をエラー、それ以外をブランチ名として扱う。

## 理由

- SHA 固定にすると、いつ誰がビルドしても同じ型ができ、API の変更が意図しない形でアプリに入らない。ブランチ名を渡したときも、その時点の SHA に解決してから SHA 固定の URL で取得し、`SOURCE.md` に SHA を残す。
- ビルド時にネットを使わないので、オフラインや CI でもビルドが同じ結果になる。
- 接頭辞を除くのを `build/` のコピーで行うのは、取り込んだ `api/swagger.yaml` を NatuEve_API と同一に保つため。同じ SHA を取り直しても差分が出ないことを確かめた（PR #27）。
- `type: number` の既定は `java.math.BigDecimal` + `@Contextual` で生成される。kotlinx.serialization は `BigDecimal` を扱えず、**実行時に失敗した**。PR #27 で、`expirationTime` を含む JSON を `CreatePushSubscriptionRequest` に変換するテストを書き、`typeMappings` を外すとテストのコンパイルが失敗することを確かめた。API 側は Go の `float64` なので `kotlin.Double` にした。
- 短い SHA を受け付けないのは、短い SHA は曖昧で、ブランチ名との区別もつきにくいため。意図しないコミットを黙って取り込まないよう、40 桁だけを SHA と認め、短い SHA はエラーで止める（PR #27 のレビューで直した `ref` 判定）。
- 生成ソースは AGP の生成ソースとして登録し、`:data` のコンパイル前に生成が走るようにした。Android Lint は生成ソースを既定で見ない。ktlint と detekt は `build/` 配下を除外する（ADR-0007）。

## 影響（結果）

### 良い影響
- API の型を手書きしないので、swagger と食い違わない。
- 取り込んだ版が `SOURCE.md` に残り、更新の差分をレビューできる。

### トレードオフ・制約
- API が変わったら、人が `updateApiSpec` を実行して取り込む必要がある。
- 現在の swagger には日時の `format` が無いので、日時は `String` で生成される。kotlinx-datetime への変換は data 層で書く。
- `x-nullable` が付いたプロパティはどれも `required` に無く `T? = null` になるため、現在の swagger では `x-nullable` の効果を見分けられない。`x-enum-varnames` は enum の名前に使われる。

## 検討した代替案

- **型を手で書く**: API の変更と食い違う / 不採用。
- **ビルド時に NatuEve_API から取る**: ビルドがネットと API 側の状態に左右される / 不採用。
- **`api/swagger.yaml` の接頭辞を直接書き換える**: NatuEve_API と食い違い、取り直しで差分が出る / 不採用。
- **`number` を `BigDecimal` のままにする**: kotlinx.serialization で変換できず、実行時に失敗する / 不採用。
