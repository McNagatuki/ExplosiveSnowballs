# setup
function ngtk:setup
function eb:respawn/setup

# チーム作成
team add ignore
team add red
team add blue

team modify red color red
team modify blue color blue 
team modify red friendlyFire false
team modify blue friendlyFire false

# ゲーム用スコアボード
scoreboard objectives add phase dummy
scoreboard objectives add winner dummy
scoreboard players set ngtk_game phase 0
scoreboard players set ngtk_game winner 0

# ticket表示
function ngtk:ticket/show_sidebar

# ワールド設定
gamerule doDaylightCycle false
gamerule commandBlockOutput false
defaultgamemode adventure

# ゲーム設定
function ngtk:ticket/enable_beacon_count
function ngtk:ticket/enable_death_count
