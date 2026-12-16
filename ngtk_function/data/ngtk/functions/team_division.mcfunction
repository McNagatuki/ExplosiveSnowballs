# 人数の少ないチームに参加
# 対象：実行位置から3マス以内の、チーム未所属のプレイヤー
# 1人ずつ振り分けて、残りがいれば自分を呼び直す（人数を毎回数え直すため）

scoreboard objectives add ngtk_auto_team dummy

# 1人選ぶ（auto_team_checked は振り分け失敗時の無限ループ防止）
tag @a remove auto_team_target
tag @p[distance=..3,team=,tag=!auto_team_checked] add auto_team_target
tag @a[tag=auto_team_target] add auto_team_checked

# 人数差（赤 - 青）とコイン（同数のとき用）
execute store result score #red ngtk_auto_team if entity @a[team=red]
execute store result score #blue ngtk_auto_team if entity @a[team=blue]
scoreboard players operation #diff ngtk_auto_team = #red ngtk_auto_team
scoreboard players operation #diff ngtk_auto_team -= #blue ngtk_auto_team
execute store success score #coin ngtk_auto_team if predicate ngtk:coin

# 振り分け
execute if score #diff ngtk_auto_team matches ..-1 run team join red @a[tag=auto_team_target]
execute if score #diff ngtk_auto_team matches 1.. run team join blue @a[tag=auto_team_target]
execute if score #diff ngtk_auto_team matches 0 if score #coin ngtk_auto_team matches 1 run team join red @a[tag=auto_team_target]
execute if score #diff ngtk_auto_team matches 0 if score #coin ngtk_auto_team matches 0 run team join blue @a[tag=auto_team_target]

# 通知
tellraw @a[tag=auto_team_target,team=red] {"text":"赤チームに参加しました","color":"red"}
tellraw @a[tag=auto_team_target,team=blue] {"text":"青チームに参加しました","color":"blue"}
tag @a remove auto_team_target

# 残りがいれば次の1人へ
execute if entity @p[distance=..3,team=,tag=!auto_team_checked] run function ngtk:team_division

# 後始末
tag @a remove auto_team_checked

scoreboard objectives remove ngtk_auto_team