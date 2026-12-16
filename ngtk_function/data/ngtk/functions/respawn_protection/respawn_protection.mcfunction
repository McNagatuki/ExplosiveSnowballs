# 範囲判定用タグのリセット
tag @a[tag=ngtk_spawn_inside] remove ngtk_spawn_inside

# 敵がリス周辺にいるか判定
execute at @e[limit=1,name=red_spawn,type=armor_stand] run tag @a[team=blue,distance=..30] add ngtk_spawn_inside
execute at @e[limit=1,name=blue_spawn,type=armor_stand] run tag @a[team=red,distance=..30] add ngtk_spawn_inside

function ngtk:respawn_protection/apply