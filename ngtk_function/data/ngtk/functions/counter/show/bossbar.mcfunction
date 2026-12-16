bossbar set ngtk:counter name [{"text":"残り ","color":"gray"},{"score":{"name":"ngtk_counter","objective":"ngtk_counter_m"}},{"text":"分"},{"score":{"name":"ngtk_counter","objective":"ngtk_counter_s"}},{"text":"秒"}]
execute store result bossbar ngtk:counter value run scoreboard players get ngtk_counter ngtk_counter_tick
# 途中参加の人にも表示するため毎回指定
bossbar set ngtk:counter players @a
bossbar set ngtk:counter visible true
