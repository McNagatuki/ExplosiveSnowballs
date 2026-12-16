# タイマー初期化
function ngtk:timer/initialize
function ngtk:counter/initialize

# ビーコン初期化
function ngtk:beacon/initialize
function ngtk:beacon/place

# デスカウント初期化
function ngtk:death/initialize

# 死亡カウント初期化
# scoreboard players set @a deaths 0

# アイテム配布
clear @a[team=!ignore]
give @a[team=!ignore] minecraft:cooked_beef 64
give @a[team=!ignore] minecraft:stone_shovel{Unbreakable:true}

# ゲームモード
gamemode survival @a[team=!ignore]

# サウンド・タイトル
execute as @a at @s run playsound minecraft:block.anvil.place master @s ~ ~ ~
title @a title "準備フェーズ 開始！"

# カウント開始
function ngtk:counter/start

# フェーズ進行
scoreboard players set ngtk_game phase 2