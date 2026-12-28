#!/bin/bash
# Double-click before the exam. Starts HDFS and MongoDB, checks the data, opens everything, then shows the menu.
cd "$(dirname "$0")" || exit 1
. ./mac_env.sh
caffeinate -dims -w $$ &
clear; echo "Starting HDFS and MongoDB. This takes up to a minute."; echo
./mac_step.sh servers || { echo "Something did not start. Close other programs and double-click this file again."; read -r -p "Press Enter " _; exit 1; }
echo; ok=1
check() { if eval "$2" >/dev/null 2>&1; then echo "  OK       $1"; else echo "  MISSING  $1"; ok=0; fi; }
check "Raw trips in HDFS"          'hdfs dfs -test -e "$RIDELINK_BASE/trips_csv"'
check "Clean trips in Parquet"     'hdfs dfs -test -e "$RIDELINK_BASE/clean_parquet/_SUCCESS"'
check "Clean trips in CSV"         'hdfs dfs -test -e "$RIDELINK_BASE/clean_csv/_SUCCESS"'
check "Demand table"               'hdfs dfs -test -e "$RIDELINK_BASE/demand_features/_SUCCESS"'
check "MongoDB trip documents"     'python -c "from pymongo import MongoClient as M; assert M(serverSelectionTimeoutMS=4000).ridelink.trips.estimated_document_count() > 100000"'
check "Saved predictions"          'test -f results/demand_gbt.csv'
echo; echo "  Testing the live tools (about 30 seconds)..."
printf '2\n5\nq\n' | PYSPARK_SUBMIT_ARGS="--master local[*] --driver-memory $DRIVER_MEM pyspark-shell" python ask_sql.py > results/live_check_sql.log 2> results/live.err
printf '2\n4\n5\n\n6\nJFK\nq\n' | python ask_mongo.py > results/live_check_mongo.log 2>&1
printf 'JFK\n21\nq\n' | python ask_forecast.py > results/live_check_forecast.log 2>&1
check "Live Spark SQL"             '[ $(grep -c "|18 .*658041" results/live_check_sql.log) = 2 ]'
check "Live MongoDB and location"  'grep -q "With the index" results/live_check_mongo.log && grep -q "Times Sq" results/live_check_mongo.log'
check "Live predictions"           'grep -q "Average error this day" results/live_check_forecast.log'
echo; if [ $ok = 1 ]; then echo "Everything is ready."; else echo "Something is missing. Run steps 3, 4, 5 and 6 in the menu to make it again."; fi
echo; [ -n "$AUTO" ] || read -r -p "Press Enter for the menu " _
exec ./"RideLink Demo.command"
