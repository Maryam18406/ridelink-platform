#!/usr/bin/env bash
# Runs steps 2 to 8. Reads HDFS when RIDELINK_BASE is set, otherwise the local data folder.
set -eo pipefail
cd "$(dirname "$0")"; mkdir -p results
export PYSPARK_PYTHON=${PYSPARK_PYTHON:-$(which python3)} PYSPARK_DRIVER_PYTHON=${PYSPARK_DRIVER_PYTHON:-$(which python3)}
echo "=== 02 MapReduce vs RDD"; python3 02_compare.py
for f in 03_clean_explore 04_sql_parquet 05_mongo 06_mllib 07_deep; do
  echo "=== $f"; spark-submit --master 'local[*]' --driver-memory "${DRIVER_MEM:-4g}" $f.py 2> results/$f.err | tee results/$f.log
done
python3 08_report.py
