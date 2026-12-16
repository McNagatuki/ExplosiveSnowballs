give @a[scores={ngtk_respawn_check=1}] minecraft:stone_shovel{Unbreakable:true}
tp @a[scores={ngtk_respawn_check=1},team=red] @e[limit=1,name=red_spawn,type=armor_stand]
tp @a[scores={ngtk_respawn_check=1},team=blue] @e[limit=1,name=blue_spawn,type=armor_stand]
execute as @a[scores={ngtk_respawn_check=1}] at @s run spawnpoint @s ~ ~ ~