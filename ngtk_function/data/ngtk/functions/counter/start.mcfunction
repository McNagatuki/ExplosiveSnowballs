scoreboard players operation ngtk_counter ngtk_counter_tick = ngtk_counter ngtk_counter_m
scoreboard players operation ngtk_counter ngtk_counter_tick *= #60 ngtk_counter_const
scoreboard players operation ngtk_counter ngtk_counter_tick += ngtk_counter ngtk_counter_s
scoreboard players operation ngtk_counter ngtk_counter_tick *= #20 ngtk_counter_const

scoreboard players set ngtk_counter ngtk_counter_counting 1
scoreboard players set ngtk_counter ngtk_counter_end 0

# ボスバーの最大値を開始時の残りtickにする（0だと割合が計算できないので最低1）
execute store result bossbar ngtk:counter max run scoreboard players get ngtk_counter ngtk_counter_tick
execute if score ngtk_counter ngtk_counter_tick matches ..0 run bossbar set ngtk:counter max 1