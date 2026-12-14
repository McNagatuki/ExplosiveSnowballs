# Explosive Snowballs — Forge 1.20.1

サーバー専用を意図したMODのソースプロジェクトです。独自のアイテム・エンティティ・通信チャンネルは追加せず、バニラ雪玉のNBTを使います。ビルドと実機接続テストは未実施です。

## ビルド
1. Java 17 (JDK) をインストール。
2. https://files.minecraftforge.net/net/minecraftforge/forge/index_1.20.1.html から Forge 47.2.0 MDK を入手し展開。
3. MDKの gradlew、gradlew.bat、gradle/ フォルダをこのプロジェクト直下にコピー。
4. Windows: `gradlew.bat build` / Linux: `chmod +x gradlew && ./gradlew build`。
5. `build/libs/explosive-snowballs-1.4.0.jar` をForge 1.20.1 サーバーの mods に入れる。クライアントには入れない。

## 設定
初回起動後 `config/explosive_snowballs-common.toml` が生成されます。v1.4.0 ではゲーム内コマンドから設定変更・即時反映・自動保存ができます。既存の設定ファイルをそのまま使用します。直接ファイルを編集する場合はサーバー停止中の編集を推奨します。

```toml
explosiveChance = 1.0
explosionPower = 3.0
cooldown = 1.0
friendlyFire = false
friendlyKnockback = false
selfDamage = true
selfKnockback = true
blockDamage = false
```

explosiveChance は雪・雪ブロックのドロップの雪玉1個ごとの確率。0=通常のみ、0.5=半々、1=爆発のみ。既存のアイテム、クラフト、チェストなどには適用しない。爆発雪玉は通常雪玉と別スタックになる。金床で名前を変更してもNBTが残る限り爆発する。雪ブロックへのクラフト等でNBTを失うことがある。

爆発威力はバニラの爆発半径パラメータ（クリーパー3、TNT4）。0.1〜16。ブロック破壊の初期値は無効。火は発生しない。friendlyFire は同じスコアボードチームのプレイヤーへの直接爆発ダメージ許可、selfDamage は自分への直接爆発ダメージ許可。各ダメージ設定が false の場合、対応する friendlyKnockback / selfKnockback で爆風の有無を選べる。ダメージ設定が true の場合はノックバック設定にかかわらずバニラの爆発処理を使用する。二次被害（落下、崩落等）は対象外。チーム未所属者同士は敵扱い。バニラのPvP・チーム設定も適用される。

## コマンド
すべての専用コマンドは OP 権限レベル2以上。コマンドブロックやサーバーコンソールからも実行可能（コンソールでは先頭の / を省略）。

```
/explosivesnowball config
/explosivesnowball config list
/explosivesnowball config explosiveChance 0.5
/explosivesnowball config explosionPower 4.0
/explosivesnowball config cooldown 1.5
/explosivesnowball config friendlyFire false
/explosivesnowball config friendlyKnockback false
/explosivesnowball config selfDamage false
/explosivesnowball config selfKnockback true
/explosivesnowball config blockDamage false
```
値を省略するとその項目の現在値を表示します。数値の範囲は explosiveChance が 0〜1、explosionPower が 0.1〜16 です。cooldown は 0〜60 秒。真偽値は true/false。設定変更は Forge の ConfigValue.set / save を使い、既存の TOML に保存します。爆発威力等は次の着弾から、入手確率は次の雪ドロップから反映されます。すでに所持している雪玉の NBT は変更しません。保存失敗時はエラーを表示し、旧値への復元を試みます。

`/explosivesnowball give @a 16` (OP権限2)
`/give @p minecraft:snowball 16` (通常雪玉)

## 既知の制約
クライアント側の見た目は白い雪玉のまま。死亡メッセージはクライアントの言語設定に依存。投擲者を取得できない場合は名前が出ない。ほかのMODの爆発・ドロップ制御との互換性は未検証。

## 自分・味方の爆風設定
初期値 selfKnockback=true / friendlyKnockback=false は v1.3.1 の挙動を維持する。

| ダメージ設定 | 対応する爆風設定 | 結果（MOD側） |
|---|---|---|
| true | true / false | 通常のバニラ爆発処理（ダメージと爆風を許可） |
| false | true | 直接ダメージなし、爆風あり |
| false | false | 直接ダメージも爆風もなし |

ダメージ設定が true の場合は爆風設定を無視する（保存値は維持）。バニラの PvP / friendlyFire、無敵、防具、距離などの条件は従来通り。自分には self 設定が優先され、同じチームの別プレイヤーには friendly 設定が適用される。敵、チーム未所属の別プレイヤー、Mob の処理は従来通り。投擲者が不明な場合も従来通り。TNT・クリーパー・通常雪玉には介入しない。落下などの二次ダメージは対象外。

完全無効は ExplosionEvent.Detonate で対象から除外し、爆風のみは LivingAttackEvent で直接ダメージをキャンセルする。速度・座標の強制補正、パケット改変、Mixin、追加の tick 監視は行わない。
