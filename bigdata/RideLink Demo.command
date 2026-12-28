#!/bin/bash
# Double-click to open in Terminal. Type a number or letter and press Enter.
cd "$(dirname "$0")" || exit 1
. ./mac_env.sh
KEEP=data/results_official
pause() { echo; read -r -p "Press Enter to go back to the menu " _; }
restore() { for f in "$KEEP"/*; do cp -p "$f" results/; done; }
if [ ! -d "$KEEP" ]; then mkdir -p "$KEEP"; for f in results/*; do case "$f" in *mongod.log) ;; *) [ -f "$f" ] && cp -p "$f" "$KEEP/";; esac; done; fi
run() {   # run a step live, then put back the results used in the report
  if ! caffeinate -i ./mac_step.sh "$1"; then
    echo; echo "The live run stopped. This is the saved result of the step:"; echo
    [ -f "$KEEP/step$1.log" ] && cat "$KEEP/step$1.log"
  fi
  restore; echo; echo "Live times change a little on every run. The files used in the report are unchanged."
}
sparkpy() { PYSPARK_SUBMIT_ARGS="--master local[*] --driver-memory $DRIVER_MEM pyspark-shell" python "$1" 2> results/live.err || { grep -vE 'WARN|INFO' results/live.err | tail -8; }; }
next() { echo; [ -n "$AUTO" ] || read -r -p "Press Enter to continue " _; clear; printf '\n  %s\n\n' "$1"; }
guided() {
  export DEMO=1
  clear; printf '\n  1 of 6. The data in HDFS: three files, 128 MB blocks, one copy of each\n\n'
  hdfs dfs -ls -h "$RIDELINK_BASE/trips_csv" 2>/dev/null
  hdfs fsck "$RIDELINK_BASE/trips_csv" 2>/dev/null | grep -E 'Total size|Total files|Total blocks|Default replication|HEALTHY'
  next "2 of 6. The raw data: first trips of January"; head -3 data/trips_csv/yellow_tripdata_2024-01.csv
  next "3 of 6. MapReduce and Spark RDD: same counts, saved run (press 2 in the menu to run it live)"; grep -E ' run [123] |identical' "$KEEP/step2.log"
  next "4 of 6. Spark SQL live: the busiest hours, first on Parquet and then on CSV"; printf '2\n5\nq\n' | sparkpy ask_sql.py
  next "5 of 6. MongoDB live: trips per borough, the index, and zones near Times Square"; printf '2\n4\n5\n\nq\n' | python ask_mongo.py
  next "6 of 6. The demand model: Midtown Center on Thursday 21 March"; printf 'Midtown Center\n21\nq\n' | python ask_forecast.py
  restore; unset DEMO; echo; echo "  End of the demo."
}
[ -n "$AUTO" ] && { guided; exit 0; }
while true; do
  clear
  cat <<'M'
  RIDELINK ANALYTICS

  g  GUIDED DEMO, about 3 minutes, press Enter for each part

  RUN LIVE (time it takes)                 ASK LIVE (fast, good for "change it")
  2  MapReduce vs Spark RDD    70 s        w  Spark SQL: type any query
  3  Cleaning and statistics   106 s       m  MongoDB: queries, index, locations
  4  Spark SQL and Parquet     68 s        f  Predictions: pick a zone and a day
  5  MongoDB (loads the data)  21 s
  6  MLlib                     97 s        SHOW
  7  TensorFlow                41 s        h  HDFS files, blocks and replication
                                           a  First rows of the raw data
                                           c  Code of MapReduce and Spark RDD
  s  Stop HDFS and MongoDB                 r  Saved results of each step
  q  Quit                                  p  Charts (opens Preview)
M
  echo; read -r -p "  Choose: " x || exit 0
  case "$x" in
    [2-7]) run "$x"; pause;;
    g) guided; pause;;
    w) sparkpy ask_sql.py; pause;;
    m) python ask_mongo.py; pause;;
    f) python ask_forecast.py; pause;;
    h) hdfs dfs -ls -h "$RIDELINK_BASE" 2>/dev/null | grep -vE "ridelink_seed|^Found"; echo; hdfs fsck "$RIDELINK_BASE/trips_csv" -files -blocks 2>/dev/null | grep -vE '^$|^Connecting|^FSCK started'; pause;;
    a) for f in data/trips_csv/*; do echo "$f"; done; echo; f=$(ls data/trips_csv/* | head -1); head -4 "$f"; echo; echo "Rows in the raw files (with 3 header lines):"; cat data/trips_csv/* | wc -l; pause;;
    c) cat 02_rdd_job.py; echo; echo "---------------- Java MapReduce ----------------"; cat mr/TripsPerZoneHour.java; pause;;
    r) read -r -p "  Which step (2 to 7)? " n; case "$n" in [2-7]) cat "$KEEP/step$n.log";; *) echo "Type a number from 2 to 7";; esac; pause;;
    p) open results/*.png;;
    s) ./mac_step.sh stop; pause;;
    q) exit 0;;
  esac
done
