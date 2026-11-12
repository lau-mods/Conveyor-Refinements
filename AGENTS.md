# Conveyor 開発ガイド

製品仕様と Acceptance Criteria の正本は `PROJECT.md`。
現在の製品コードは MDK の `examplemod` テンプレートで、製品機能と受け入れテストは未実装。

## E2E runtime

- `poweredtfc` の Harness runtime 構成を参考に、独立した環境を `.harness-state/runtime/` に置く。
  このディレクトリと `.tmp/`、依存 JAR、ビルド生成物は Git 管理外。
- Minecraft 1.21.1、NeoForge 21.1.264、Java 21、Immersive Engineering 12.4.2-194 を使用する。
  Gradle の Parchment は 1.21.1 / 2024.11.17。ビルドと runtime の Minecraft / NeoForge を揃える。
- MC Pilot CLI 0.20.2 は `pilot/node_modules/.bin/mct`。
  `pilot/node_modules/@kzheart_/mc-pilot/data/variants.json` の `1.21.1-neoforge` も NeoForge 21.1.264 に合わせる。
- 専用サーバーは `server/`、接続先は `127.0.0.1:25591`。
  `server.properties` の `server-ip=127.0.0.1` を維持する。
  offline-mode の検証専用環境で、ワールド `harness-world` は Harness が E2E ごとに再作成する。
  `generator-settings` は plains biome、下から bedrock 1層・dirt 2層・grass_block 1層の flat world とする。
- クライアント名は `conveyor-a` / `conveyor-b`、offline account は `conveyor_a` / `conveyor_b`。
  macOS では CPU architecture に合う Java 21 を使う。現環境の `instance.json` は Homebrew の ARM64 Java 21 を指定する。
- IE の配布 JAR は `server/mods/` と 各 `mct-home/clients/<client>/minecraft/mods/` へ配置する。
  MC Pilot client mod はクライアントだけに配置する。Create は不要。
  今回の IE JAR は兄弟 `tfie` の `.tmp/setup/` にある指定版からコピーした。
- サーバーの `user_jvm_args.txt` とクライアントの `instance.json` で最大 heap を 3 GiB にする。
  両方に `-Dneoforge.readTimeout=120` を指定する。
- Harness は `.harness-config.json` の runtime 設定を使い、ビルドした自 Mod の JAR をサーバーとクライアントへ配置する。
  IE の配置は runtime 準備工程で行う。現在、Gradle の IE API 依存設定は未実装。

MC Pilot を直接操作するときはリポジトリ root で以下を設定する。Harness 経由では自動設定される。

```sh
export MCT_HOME="$PWD/.harness-state/runtime/mct-home"
export MCT_CACHE_DIR="$PWD/.harness-state/runtime/mct-cache"
export MCT_SKILL_TARGETS=none
.harness-state/runtime/pilot/node_modules/.bin/mct client list
```

再構築時は CLI 0.20.2、NeoForge 21.1.264 の dedicated server、上記バージョンの client をこの配置に用意する。
兄弟環境からコピーする場合は world・config・実行中 PID を持ち込まず、client の絶対パス、名前、account を更新し、CLI の symlink を保持する。
クライアント作成時は `mct client create conveyor-a --loader neoforge --version 1.21.1 --java <Java 21 の実行パス>` を使う。`conveyor-b` も同様に作成する。

## 検証

- `./gradlew build` でビルドする。
- `npm --prefix .harness run build` で Harness をビルドし、
  `node .harness/dist/cli/main.js doctor` と `validate` で構成を確認する。
- runtime の検証ではサーバーとクライアントを起動し、IE が双方で読み込まれ、クライアントがワールドへ参加できることを確認してから停止する。
  この疎通確認と、未実装の製品機能の GameTest / E2E 合格を区別する。
  ローカル疎通確認のログとスクリーンショットは `.harness-state/runtime/smoke/` に保存する。
- 製品仕様、依存関係、検証手順を変えた場合は本書も更新する。
  既存の無関係な変更は編集せず、補助スクリプトと解析物は `.tmp/` に置く。
