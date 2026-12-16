# Note

## 準備作業

- リス空間を作成
- リス地にブロックを設置（羊毛と岩盤）
- リス地とビーコンにアーマースタンド設置
- ワールドスポーン設定

## ルール

- 液体禁止（水・溶岩）
- XRay
- ベッド使用

## Config

|      config       | setting |
|:-----------------:|:-------:|
|    blockDamage    |  false  |
|     cooldown      |   1.0   |
|  explosionPower   |   2.0   |
|  explosiveChance  |   1.0   |
|   friendlyFire    |  false  |
| friendlyKnockback |  false  |
|    selfDamage     |  false  |
|   selfKnockback   |  true   |

- 威力は
  - 装備なしで2発
  - 鉄フルで3発
  - ダイヤフルで4初

## スコア

- 赤チームスコア
  - 赤チーム ngtk_ticket
- 青チームスコア
  - 青チーム ngtk_ticket
- フェーズ
  - ngtk_game phase
- 勝利チーム
  - ngtk_game winner
    - 1：赤
    - 2：青
    - 0：no contest

## Phase

- Phase 0: 試合開始前
- Phase 1: 試合準備
- Phase 2: なし
- Phase 3: 試合中（戦闘フェーズ）
- Phase 4: 試合終了

## 設定

- チケット：500
- 時間
  - 戦闘：30分

## 場所

- 赤チームリス
  - red_spawn
- 青チームリス
  - blue_spawn
- ビーコン
  - beacon

## コマンド

## 既知の問題

### Overview

- 初期化
  - タイマー・ビーコン・チケット用の初期化
  - リスポーン時処理用の初期化
  - チーム作成
  - スコアボード
  - 右側にスコア表示
  - ワールド設定
    - DaylightCycle false
    - commandBlockOutput false
    - デフォルトゲームモード アドベンチャー
  - ゲーム設定
    - 死んだらチケット減る（チケット数1）
    - ビーコン掘ったらチケット減る（チケット数1）
  - （手動）MOD設定

    ```command
    explosivesnowball config blockDamage false
    explosivesnowball config cooldown 1.0
    explosivesnowball config explosionPower 2.0
    explosivesnowball config explosiveChance 1.0
    explosivesnowball config friendlyFire false
    explosivesnowball config friendlyKnockback false
    explosivesnowball config selfDamage false
    explosivesnowball config selfKnockback true
    ```

- 試合準備
  - （手動）チームスコア指定
    - `scoreboard players set 青チーム ngtk_ticket 500`
    - `scoreboard players set 赤チーム ngtk_ticket 500`
  - タイマー初期化
  - ビーコン初期化・設置
  - デスカウント初期化
  - tp・リス固定
  - アイテムクリア・肉配布
  - ゲームモード アドベンチャー
  - 勝利チーム初期化
  - Phaseを1に
  - （手動）時間設定
    - `scoreboard players set ngtk_counter ngtk_counter_m 30`
    - `scoreboard players set ngtk_counter ngtk_counter_s 0`

- 戦闘フェーズ開始
  - タイマー初期化
  - ビーコン初期化・設置
  - デスカウント初期化
  - アイテム配布
    - 肉 64個
    - 石シャベル（不可壊）
  - ゲームモード サバイバル
  - サウンド・タイトル
  - カウント開始
  - Phaseを3に

- 戦闘フェーズ
  - （手動・別実装）敵拠点近くに行ったら盲目と弱体化
  - （手動）ビーコンチェック
    - `execute if score ngtk_game phase matches 3 run function ngtk:beacon/check`
    - `execute if score ngtk_game phase matches 3 run function ngtk:beacon/place`
  - （手動）死亡チェック
    - `execute if score ngtk_game phase matches 3 run function ngtk:death/check`
  - （手動）チケット更新（死んだら・ビーコン掘られたらチケット-1）
    - `execute if score ngtk_game phase matches 3 run function ngtk:ticket/check`
  - （手動）時間カウント
    - `execute if score ngtk_game phase matches 3 run function ngtk:counter/countdown`
  - （手動）チームスコアが0になったらPhase4に（試合終了）
    - `execute if score ngtk_game phase matches 3 if score 赤チーム ngtk_ticket matches ..0 run function eb:on/phase4_end_game`
    - `execute if score ngtk_game phase matches 3 if score 青チーム ngtk_ticket matches ..0 run function eb:on/phase4_end_game`
  - （手動）時間経過でPhaseを4に（試合終了）
    - `execute if score ngtk_game phase matches 3 if score ngtk_counter ngtk_counter_end matches 1 run function eb:on/phase4_end_game`

- 試合終了処理
  - 勝利判定
  - サウンド
  - タイトル
  - 時間経過でPhaseを4に

- Phase 0, 1 常時実行
  - 弱体化
    - `execute if score ngtk_game phase matches ..1 run effect give @a[team=!ignore] minecraft:weakness 1 3 true`
- Phase 2, 3 常時実行
  - リス保護
    - `tag @a[tag=ngtk_spawn_inside] remove ngtk_spawn_inside`
    - `execute if score ngtk_game phase matches 2..3 at @e[limit=1,name=red_spawn,type=armor_stand] run tag @a[team=blue,distance=..50] add ngtk_spawn_inside`
    - `execute if score ngtk_game phase matches 2..3 at @e[limit=1,name=blue_spawn,type=armor_stand] run tag @a[team=red,distance=..50] add ngtk_spawn_inside`
    - `function ngtk:respawn_protection/apply`
  - 死んだら
    - シャベルを渡す
    - リスにtp・リス固定
    - `execute if score ngtk_game phase matches 2..3 run function eb:respawn/loop`
  - 10秒に一回アイテムを消す

    ```command
    execute if score ngtk_game phase matches 2..3 run function ngtk:timer/countup
    execute if score ngtk_timer ngtk_timer_s matches 10.. run kill @e[type=minecraft:item,nbt={Item:{id:"minecraft:snowball"}}]
    execute if score ngtk_timer ngtk_timer_s matches 10.. run kill @e[type=minecraft:item,nbt={Item:{id:"minecraft:stone_shovel"}}]
    execute if score ngtk_timer ngtk_timer_s matches 10.. run scoreboard players set ngtk_timer ngtk_timer_s 0
    ```

- 常時起動
  - （手動）残り時間の表示
    - `function ngtk:counter/show/actionbar`
    - ボスバーで表示する場合：`function ngtk:counter/show/bossbar`（消すときは `function ngtk:counter/hide/bossbar`）
  - （手動）湧き位置の保護
    - `function ngtk:respawnpoint/keep`
