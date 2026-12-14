# Explosive Snowballs — Forge 1.20.1

サーバー専用を意図したMODのソースプロジェクトです。独自のアイテム・エンティティ・通信チャンネルは追加せず、バニラ雪玉のNBTを使います。ビルドと実機接続テストは未実施です。

## ビルド
1. Java 17 (JDK) をインストール。
2. https://files.minecraftforge.net/net/minecraftforge/forge/index_1.20.1.html から Forge 47.2.0 MDK を入手し展開。
3. MDKの gradlew、gradlew.bat、gradle/ フォルダをこのプロジェクト直下にコピー。
4. Windows: `gradlew.bat build` / Linux: `chmod +x gradlew && ./gradlew build`。
5. `build/libs/explosive-snowballs-1.3.0.jar` をForge 1.20.1 サーバーの mods に入れる。クライアントには入れない。

## 設定
初回起動後 `config/explosive_snowballs-common.toml` が生成されます。v1.3.0 ではゲーム内コマンドから設定変更・即時反映・自動保存ができます。既存の設定ファイルをそのまま使用します。直接ファイルを編集する場合はサーバー停止中の編集を推奨します。

```toml
explosiveChance = 1.0
explosionPower = 3.0
cooldown = 1.0
friendlyFire = false
selfDamage = true
blockDamage = false
```

explosiveChance は雪・雪ブロックのドロップの雪玉1個ごとの確率。0=通常のみ、0.5=半々、1=爆発のみ。既存のアイテム、クラフト、チェストなどには適用しない。爆発雪玉は通常雪玉と別スタックになる。金床で名前を変更してもNBTが残る限り爆発する。雪ブロックへのクラフト等でNBTを失うことがある。

爆発威力はバニラの爆発半径パラメータ（クリーパー3、TNT4）。0.1〜16。ブロック破壊の初期値は無効。火は発生しない。friendlyFire=false は同じスコアボードチームのプレイヤーへの直接爆発ダメージとノックバックを除外する。自傷は別設定。二次被害（落下、崩落等）は対象外。チーム未所属者同士は敵扱い。バニラのPvP・チーム設定も適用される。

## コマンド
すべての専用コマンドは OP 権限レベル2以上。コマンドブロックやサーバーコンソールからも実行可能（コンソールでは先頭の / を省略）。

```
/explosivesnowball config
/explosivesnowball config list
/explosivesnowball config explosiveChance 0.5
/explosivesnowball config explosionPower 4.0
/explosivesnowball config cooldown 1.5
/explosivesnowball config friendlyFire false
/explosivesnowball config selfDamage false
/explosivesnowball config blockDamage false
```
値を省略するとその項目の現在値を表示します。数値の範囲は explosiveChance が 0〜1、explosionPower が 0.1〜16 です。cooldown は 0〜60 秒。真偽値は true/false。設定変更は Forge の ConfigValue.set / save を使い、既存の TOML に保存します。爆発威力等は次の着弾から、入手確率は次の雪ドロップから反映されます。すでに所持している雪玉の NBT は変更しません。保存失敗時はエラーを表示し、旧値への復元を試みます。

`/explosivesnowball give @a 16` (OP権限2)
`/give @p minecraft:snowball 16` (通常雪玉)

## v1.2.0: 投擲クールダウン
- `/explosivesnowball config cooldown 1.5` で1.5秒、`0` で無効。値の省略で確認。初期値は1秒。
- 爆発雪玉だけを制限。プレイヤーのUUIDごとに、最後に投げた時点からの経過時間をサーバーの単調時計で計測する（TPSに依存しない実時間）。着弾ではなく投擲が起点。
- 通常雪玉は制限なし。持ち替え、死亡、ディメンション移動、同一サーバー稼働中の再ログインで待ち時間はリセットしない。
- 待機中はサーバー上の投擲・アイテム消費を拒否し、使用したスロットを再同期。アクションバーに残り時間のゲージを表示する。バニラクライアントの予測動作により、一瞬個数や腕の動きが変わる可能性がある。
- 設定変更は最後の投擲時刻に対して即時適用。待機中に拒否された操作は待ち時間を延長しない。0秒設定中も最終投擲時刻は記録する。
- サーバー再起動後も秒数設定は維持するが、個々の待ち時間はリセット。投擲履歴はメモリのみで管理し、投擲時およびゲージ更新時に最大1分に1回、古い記録を整理する。全プレイヤーの検索は行わず、最近の投擲者のUUIDから対象を取得する。
- プレイヤーの通常のアイテム使用を対象とする。ディスペンサーや他MOD独自の投擲には制限を保証しない。

## v1.3.0: アクションバーゲージ
- 投擲直後に赤色20目盛りのゲージと残り秒数を表示し、2サーバーtickごと（20 TPS時は毎秒10回）に更新する。再クリック不要。経過につれて赤色の部分が減り、灰色になる。
- 持ち替えや通常雪玉の使用中でも待機期間中は表示を継続する。待ち時間終了または cooldown=0 で表示を消す。設定変更は既存の cooldown コマンドで行う。
- 秒数計算は従来通り実時間。サーバーが停止・フリーズしている間はパケットを送信できないため画面の更新は遅れる。
- アクションバーはバニラの共有表示領域なので、他MODやコマンドの actionbar メッセージと競合する可能性がある。完了時には空のアクションバーを1回送る。
- Forge全体のビルド・実機での表示確認は未実施。クライアントMODやリソースパックは不要となる設計。

## v1.0.0 / v1.1.0 / v1.2.0 から更新
既存のプロジェクトを利用する場合、src/main/java/jp/snowbattle/ExplosiveSnowballs.java を置き換える。バージョン番号も更新する場合は build.gradle と src/main/resources/META-INF/mods.toml の version を 1.3.0 に変更する。Gradle wrapper は既存のものを利用。配布ZIPには gradle.properties を同梱（ヒープ4GB、メタスペース上限1GB）。PCの搭載メモリに合わせて調整する。
新しいJARを作成し、停止したサーバーの旧JARと入れ替える。旧JARは mods フォルダに残さない。config は削除不要。Forgeが不足する cooldown 項目を補完する設計。

## テスト手順
- cooldown を 2 秒に設定し、爆発雪玉の連打を試す。拒否時に雪玉が減らず、投射物も発生せず、投擲直後から右クリックせずにゲージが減少し、終了時に消えることを確認。
- 2人が別々に投げられること、オフハンド・スロット切り替えでも制限が共通であること、通常雪玉は連射できることを確認。
- 待機中の設定短縮・延長、0秒、再ログイン、死亡、ディメンション移動を確認。再起動後に設定値が保持されることを確認。
- 全設定をコマンドから変更し、値を省略して現在値を確認する。
- TOML に新しい値が記録されていること、再起動後にも維持されることを確認する。
- 許容範囲外の数値や非OPでの変更が拒否されることを確認する。
- MODなしの1.20.1クライアントで接続。
- 通常雪玉と配布雪玉を投げ、ブロック・Mob・プレイヤーに着弾することを確認。
- 雪をシャベルで掘り、確率0 / 1 / 0.5を確認。
- `/team add red`、`/team join red <player>` で味方と敵のダメージを確認。
- 自傷、ブロック破壊の切り替えを確認。
- 敵を倒し、投擲者名がバニラ爆発死亡メッセージに出ることを確認。
- サーバー再起動を挟んだ投射物の挙動を確認。

## 既知の制約
クライアント側の見た目は白い雪玉のまま。死亡メッセージはクライアントの言語設定に依存。投擲者を取得できない場合は名前が出ない。ほかのMODの爆発・ドロップ制御との互換性は未検証。
