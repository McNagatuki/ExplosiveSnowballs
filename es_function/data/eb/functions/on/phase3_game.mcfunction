# タイマー初期化
function ngtk:timer/initialize
function ngtk:counter/initialize

# ビーコン初期化
function ngtk:beacon/initialize
function ngtk:beacon/place

# デスカウント初期化
function ngtk:death/initialize

# アイテム配布
clear @a[team=!ignore]
give @a[team=!ignore] minecraft:cooked_beef 64
give @a[team=!ignore] minecraft:stone_shovel{Unbreakable:true}

# ゲームモード
gamemode survival @a[team=!ignore]

# サウンド・タイトル
execute as @a at @s run playsound minecraft:item.goat_horn.sound.0 master @s ~ ~ ~
title @a title "開始！"

# カウント開始
function ngtk:counter/start
function ngtk:timer/start

# フェーズ進行
scoreboard players set ngtk_game phase 3