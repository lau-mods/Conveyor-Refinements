# Conveyor 開発ガイド

製品仕様と Acceptance Criteria の正本は `PROJECT.md`。
現在の製品コードは Mod ID `ieconveyorrefinements` の M02 実装で、Immersive Engineering 10.2.0-183 を必須依存とする。

## M01: F-001

- `BeltSurfaces` は IE 共通の `ConveyorBlock` と `IConveyorBlockEntity` から搬送面を求める公開APIである。コンベアIDや実装クラスは製品コードで列挙しない。
- 水平面はブロック底面から 2/16、上り・下りはその面を facing 方向へ1ブロック傾け、垂直面は facing 側の厚さ 2/16 の位置とする。水平・下り・垂直ではアイテムAABBが面の有効範囲に接する場合だけ保護する。
- 上りは IE 10.2.0-183 の `IConveyorBelt` に合わせ、底面の衝突板（2/16）から高さ1の搬送領域と、その上0.4ブロック以内の慣性上昇を扱う。IEの上向き速度 `0.17 * 1.15`、アイテム重力0.04と抵抗による上昇幅は0.4未満。平面内でアイテムAABBが重なるコンベアだけを候補とし、上方に別の衝突形状がある場合は、その上のアイテムを保護・接地表示しない。隣接ブロックの一段下も探し、斜め接続を途切れさせない。
- 垂直コンベアは `sigTransportDirections()` の上向き成分で識別する。停止状態は接触判定に影響せず、カバー状態は `BeltContact` に保持する。
- `PickupProtection` はサーバー側の `EntityItemPickupEvent` だけを処理し、搬送面に接するアイテムの回収イベントをキャンセルする。搬送、機械IO、アイテム状態は変更しない。

## M02: F-002 / F-003

- 空手右クリックは `ManualPickupPayload` で対象IDだけを送信し、サーバーが生存・同一level・距離・視線・搬送面を再検証する。`ManualPickupPermit` は対象プレイヤーと対象エンティティにだけ `playerTouch` の間だけ許可を与える。
- 水平・斜面の描画は実座標のX/Zを保ち、高さだけを搬送面へ投影する。IEの上下動を前後の表示移動に変換しない。垂直面では従来どおり法線方向へ投影する。実エンティティの位置・速度・重力は変更しない。
- `BeltItemPose` と `BeltItemPicker` は表示アンカー、姿勢、表示AABB、照準選択を共用する。カバー付き搬送面とブロックで遮られた対象は手動回収しない。
- CLIENT設定 `beltItemVisuals` は既定値 `true`。無効時はバニラ描画と実AABB照準へ戻り、サーバー側の保護と手動回収には影響しない。
- `ieconveyorrefinements.mixins.json` のclient Mixinだけが `ItemEntityRenderer#render` を接触中に置き換え、bobbingとspinを除いてバニラのモデル取得と複数個描画を利用する。

## Forge 1.20.1 移植

- 製品対象は Minecraft 1.20.1、Forge 47.3.0、Java 17、IE 10.2.0-183。
- ModDevGradle の `legacyforge` を使用し、Parchment は 1.20.1 / 2023.09.03。
- IE 10.2.0-183 は公式配布の Modrinth Maven から `modCompileOnly` / `modLocalRuntime` で取得する。
- 通信は Forge `SimpleChannel` のサーバー宛メッセージとし、メインスレッドで再検証する。
- Mixin は Java 17、refmap と JAR の `MixinConfigs` で登録する。1.20.1 では複数個描画ヘルパーがないため、バニラ相当のループを使用する。
- 現行 Harness の `validate` は NeoForge 専用（`NeoForge version is required`）のため、Forge版では Gradle のビルド／GameTestを直接実行する。Harnessの移植は本製品の最小差分移植に含めない。
- Forge用の `pack.mcmeta` は pack format 15。
- GameTest structure のパスは `data/<modid>/structures/`（複数形）。下記 Gradle 検証は Forge 版で実行する。

## E2E runtime（旧1.21.1環境・移植後の検証には使用不可）

以下は旧環境の記録であり、Forge版E2Eの合格を示さない。Forge 1.20.1 / Java 17 / IE 10.2.0-183 に再構築してからE2Eを実施する。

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
  旧環境の IE JAR は兄弟 `tfie` の `.tmp/setup/` にある指定版からコピーした。
- サーバーの `user_jvm_args.txt` とクライアントの `instance.json` で最大 heap を 3 GiB にする。
  両方に `-Dneoforge.readTimeout=120` を指定する。
- Harness は `.harness-config.json` の runtime 設定を使い、ビルドした自 Mod の JAR をサーバーとクライアントへ配置する。
  Gradle は BlameJared Maven の IE を compileOnly と localRuntime で使用し、build、runData、runGameTestServer に供給する。runtime server と client の JAR は準備工程で配置する。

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

- 描画OFFの接触・手動回収E2Eは通電停止したレッドストーンコンベアで行い、待機中のベルト離脱による通常回収を混同しない。
- 手動回収E2Eの照準位置は `(0.5, 4.0, -1.8)`、yaw 0 / pitch 33 とし、サバイバルの操作距離3ブロック以内で確認する。

- `./gradlew build` でビルドする。
- `./gradlew runData` で空の GameTest structure NBT を再生成する。
- `./gradlew runGameTestServer` で 既存6件と斜面回帰9件（4方向×上り下り、領域外・別足場の除外）の計15件を実行し、`build/test-results/gameTestServer/TESTS-GameTest.xml` を確認する。
- `npm --prefix .harness run build` で Harness をビルドし、
  `node .harness/dist/cli/main.js doctor` と `validate` で構成を確認する。
- `tests/e2e/belt-item-motion.mjs` は重力ありの鉄インゴット・石を連続4ブロックの上り／下りへ流す。10 TPSで12フレームを撮影し、4個すべてが終端を離れたことを確認する。終了時は20 TPSへ戻す。GameTestは各tick間の4補間位置でも接地・表示位置を検証する。静止画だけで搬送中の描画を合格にしない。
- runtime の検証ではサーバーとクライアントを起動し、IE が双方で読み込まれ、クライアントがワールドへ参加できることを確認してから停止する。
  この疎通確認と、未実装の製品機能の GameTest / E2E 合格を区別する。
  ローカル疎通確認のログとスクリーンショットは `.harness-state/runtime/smoke/` に保存する。
- 製品仕様、依存関係、検証手順を変えた場合は本書も更新する。
  既存の無関係な変更は編集せず、補助スクリプトと解析物は `.tmp/` に置く。
