# ADR-0007: 静的解析は ktlint 2.0.0 と、ルートだけに適用する detekt 1.23.8

- ステータス: Accepted
- 日付: 2026-12-21
- 関連: #7, #11, #12, PR #28, ADR-0001, ADR-0008

## コンテキストと課題

コードの書式と品質を機械的に保ち、`:domain` の境界（ADR-0001）も守りたい。AGP 9 と Kotlin 2.5.0 の組み合わせで、静的解析のツールが動くかを確かめる必要がある。

## 決定

- ktlint 2.0.0（ktlint-gradle 15.0.1、compose-rules（ktlint）0.7.0）を全モジュールに適用し、`.editorconfig` で設定する。
- detekt 1.23.8 を**ルートプロジェクトにだけ**適用し、全モジュールの `src/**/*.kt` を検査する。**型解析（`detektMain` など）は使わない。**
- `config/detekt/detekt.yml` の ForbiddenImport で、`:domain` の `android.*` / `java.*` / `javax.*` の import を禁止する。
- Android Lint を `:app` と `:data`、`:domain`（`com.android.lint`）で実行し、警告をエラーにする範囲を `lint.xml` で決める。
- ルートの `check` から `ktlintCheck` と `detekt` を呼び、`./gradlew check` で全部が走るようにする。
- ktlint と detekt は、プロジェクトの `build/` ディレクトリ配下のファイルを対象から外す。生成した API の型が対象になるのを防ぐ。

## 理由

- detekt を AGP 9 のモジュールに直接付けると壊れるおそれがあるため、ルートにだけ付けて型解析をしない（#11 の方針）。import を見るだけの ForbiddenImport は、型解析なしで動く。Kotlin 2.5.0・AGP 9.5.3・Gradle 9.8.2 の組み合わせで動くことを #11 で確かめた。
- detekt 2.0 は alpha で、alpha / beta / RC は使わない（ADR-0008）。そのため安定版の 1.23.8 を使う。
- ktlint の除外は、当初は `/build/` を含むパスかどうかで判定していた。PR #28 のレビューで、checkout 先の絶対パスに `build` が含まれていると全ファイルが除外されうると指摘された。そのため、各プロジェクトの `layout.buildDirectory` 配下かどうかで判定するようにした（**build の除外をプロジェクト内に限定した**）。`src/` に書式違反を置くと失敗し、`build/generated/` に置くと通ることを確かめた。
- Lint は生成ソースを既定（`checkGeneratedSources=false`）で対象外にするので、`lint.xml` に `build` のパス除外は書かない。当初書いていた除外もレビュー指摘で削除した。

## 影響（結果）

### 良い影響
- `:domain` に `import java.util.Date` を書くと detekt が失敗する（#11 で確認）。境界が機械的に守られる。
- 生成コードが書式チェックで落ちない。

### トレードオフ・制約
- detekt の型解析が要るルールは使えない。
- detekt をモジュールごとに設定しないので、`config/detekt/detekt.yml` の設定は全モジュール共通。
- detekt 2.0 が stable になったら、新しい ADR で見直す。

## 検討した代替案

- **detekt を各モジュールに適用する**: AGP 9 のモジュールで壊れるおそれ / 不採用。
- **detekt 2.0（alpha）**: alpha は使わない / 不採用。
- **ktlint の除外を `/build/` という文字列の含有で判定する**: checkout 先のパスによっては全ファイルが除外される / PR #28 のレビューで変更。
- **Lint の除外を `lint.xml` で `build` のパスに書く**: Lint は既定で生成ソースを見ないので不要 / PR #28 のレビューで削除。
