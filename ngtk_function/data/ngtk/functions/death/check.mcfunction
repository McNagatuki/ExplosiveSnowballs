# スコア
execute as @a[team=red,scores={ngtk_deaths=1..}] run scoreboard players operation red_team ngtk_death_count += @s ngtk_deaths
execute as @a[team=blue,scores={ngtk_deaths=1..}] run scoreboard players operation blue_team ngtk_death_count += @s ngtk_deaths

# スコアクリア
scoreboard players set @a[scores={ngtk_deaths=1..}] ngtk_deaths 0