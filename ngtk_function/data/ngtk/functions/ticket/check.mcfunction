# スコアにチケット変化の倍率を書ける
scoreboard players operation red_team ngtk_beacon_mine_count *= ngtk_ticket_config ngtk_ticket_config_beacon_times
scoreboard players operation blue_team ngtk_beacon_mine_count *= ngtk_ticket_config ngtk_ticket_config_beacon_times
scoreboard players operation red_team ngtk_death_count *= ngtk_ticket_config ngtk_ticket_config_death_times
scoreboard players operation blue_team ngtk_death_count *= ngtk_ticket_config ngtk_ticket_config_death_times

# ビーコン
execute if score ngtk_ticket_config ngtk_ticket_config_beacon matches 1 run scoreboard players operation 青チーム ngtk_ticket -= red_team ngtk_beacon_mine_count
execute if score ngtk_ticket_config ngtk_ticket_config_beacon matches 1 run scoreboard players operation 赤チーム ngtk_ticket -= blue_team ngtk_beacon_mine_count

# デス数
execute if score ngtk_ticket_config ngtk_ticket_config_death matches 1 run scoreboard players operation 青チーム ngtk_ticket -= blue_team ngtk_death_count
execute if score ngtk_ticket_config ngtk_ticket_config_death matches 1 run scoreboard players operation 赤チーム ngtk_ticket -= red_team ngtk_death_count

# クリア
scoreboard players set red_team ngtk_beacon_mine_count 0
scoreboard players set red_team ngtk_death_count 0
scoreboard players set blue_team ngtk_beacon_mine_count 0
scoreboard players set blue_team ngtk_death_count 0