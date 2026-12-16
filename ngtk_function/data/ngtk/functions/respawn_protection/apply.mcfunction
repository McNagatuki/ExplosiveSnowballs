# 盲目・弱体化
effect give @a[tag=ngtk_spawn_inside] blindness 2 1
effect give @a[tag=ngtk_spawn_inside] weakness 1 1

# ゲームモード変更対象を記録
tag @a[tag=ngtk_spawn_inside,gamemode=survival] add ngtk_spawn_protected

# アドベンチャーモードに変更
gamemode adventure @a[tag=ngtk_spawn_inside,tag=ngtk_spawn_protected,gamemode=survival]

# 範囲外に出たらサバイバルに戻す
gamemode survival @a[tag=!ngtk_spawn_inside,tag=ngtk_spawn_protected,gamemode=adventure]

# 管理用タグを解除
tag @a[tag=!ngtk_spawn_inside,tag=ngtk_spawn_protected] remove ngtk_spawn_protected