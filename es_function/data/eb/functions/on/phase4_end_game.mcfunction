# カウントストップ
function ngtk:counter/stop
function ngtk:timer/stop

# 勝利判定
scoreboard players set ngtk_game winner 0
execute if score 赤チーム ngtk_ticket > 青チーム ngtk_ticket run scoreboard players set ngtk_game winner 1
execute if score 赤チーム ngtk_ticket < 青チーム ngtk_ticket run scoreboard players set ngtk_game winner 2
execute if score 赤チーム ngtk_ticket = 青チーム ngtk_ticket run scoreboard players set ngtk_game winner 0

# アナウンス
execute if score ngtk_game winner matches 1 run title @a title {"text":"赤チームの勝利","color":"red"}
execute if score ngtk_game winner matches 2 run title @a title {"text":"青チームの勝利","color":"blue"}
execute if score ngtk_game winner matches 0 run title @a title "引き分け"

execute if score ngtk_game winner matches 1 run tellraw @a {"text":"赤チームの勝利","color":"red"}
execute if score ngtk_game winner matches 2 run tellraw @a {"text":"青チームの勝利","color":"blue"}
execute if score ngtk_game winner matches 0 run tellraw @a "引き分け"
execute as @a at @s run playsound minecraft:block.anvil.use player @s ~ ~ ~ 1 1

# フェーズ
scoreboard players set ngtk_game phase 4
