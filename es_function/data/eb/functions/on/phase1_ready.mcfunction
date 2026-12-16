# タイマー初期化
function ngtk:timer/initialize
function ngtk:counter/initialize

# ビーコン初期化
function ngtk:beacon/initialize
function ngtk:beacon/place

# デスカウント初期化
function ngtk:death/initialize

# tp・リス固定
tp @a[team=red] @e[limit=1,name=red_spawn,type=armor_stand]
tp @a[team=blue] @e[limit=1,name=blue_spawn,type=armor_stand]
execute as @a at @s run spawnpoint @s ~ ~ ~

# アイテム配布
clear @a[team=!ignore]
give @a[team=!ignore] minecraft:cooked_beef 64

# ゲームモード変更
gamemode adventure @a[team=!ignore]

# 勝利チーム初期化
scoreboard players set ngtk_game winner 0

# フェーズ
scoreboard players set ngtk_game phase 1
