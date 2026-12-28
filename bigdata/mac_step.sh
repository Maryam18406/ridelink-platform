#!/bin/bash
# usage: ./mac_step.sh 0 | 1 | 2 ... 9 | all | from 5 | stop
set -eo pipefail
cd "$(dirname "$0")"; mkdir -p results data/raw tools
. ./mac_env.sh
say() { printf '\n\033[1;36m========== %s ==========\033[0m\n' "$*"; }
die() { printf '\033[1;31mSTOPPED: %s\033[0m\n' "$*"; exit 1; }

job() {   # run one Spark script; details go to results/<name>.err
  if ! spark-submit --master 'local[*]' --driver-memory $DRIVER_MEM $1.py 2> results/$1.err; then
    grep -vE 'WARN|INFO' results/$1.err | tail -25 || true; die "$1 failed, see results/$1.err"; fi
}
hdfs_up() {
  hdfs dfsadmin -safemode get >/dev/null 2>&1 || { echo "Starting HDFS (existing data is kept)"; hdfs --daemon start namenode; }
  jps | grep -q DataNode || hdfs --daemon start datanode
  for i in $(seq 40); do hdfs dfsadmin -safemode get 2>/dev/null | grep -q OFF && hdfs dfsadmin -report 2>/dev/null | grep -q 'Live datanodes (1)' && { echo "HDFS is up: http://localhost:9870"; return; }; sleep 3; done
  die "HDFS did not start, see $HADOOP_HOME/logs"
}
mongo_up() {
  nc -z localhost 27017 2>/dev/null || { mkdir -p data/mongo; nohup mongod --dbpath data/mongo --bind_ip 127.0.0.1 > results/mongod.log 2>&1 & }
  for i in $(seq 30); do nc -z localhost 27017 2>/dev/null && { echo "MongoDB is up"; return; }; sleep 1; done
  tail -5 results/mongod.log; die "MongoDB did not start"
}

step0() {
  say "STEP 0  Setup"
  echo "macOS $(sw_vers -productVersion), $(( $(sysctl -n hw.memsize) / 1073741824 )) GB memory, $(df -g . | awk 'NR==2{print $4}') GB free"
  [ "$(df -g . | awk 'NR==2{print $4}')" -ge 12 ] || die "less than 12 GB of free disk space"
  [ -x "$JAVA_HOME/bin/javac" ] || die "no Java 17, 11 or 8 JDK found. Installed: $(/usr/libexec/java_home -V 2>&1 | head -5)"
  echo "Java: $JAVA_HOME"
  if [ ! -x .venv/bin/python ]; then
    for p in python3.11 python3.12 python3.10 "$HOME/anaconda3/bin/python3" python3; do
      p=$(command -v "$p") || continue
      case "$("$p" -c 'import sys;print("%d.%d"%sys.version_info[:2])')" in 3.10|3.11|3.12) PY=$p; break;; esac
    done
    [ -n "$PY" ] || die "needs Python 3.10, 3.11 or 3.12; found $(python3 --version 2>&1)"
    echo "Python: $PY"; "$PY" -m venv .venv
  fi
  .venv/bin/python -m pip install --progress-bar off -r requirements.txt | grep -v 'already satisfied' || true
  .venv/bin/python -c "import pyspark, tensorflow as tf, pyarrow; print('PySpark', pyspark.__version__, '| TensorFlow', tf.__version__)"
  if ! command -v mongod >/dev/null; then
    echo "Downloading MongoDB 8.0.3 (the lab version) into tools/"
    curl -fL --progress-bar -o tools/mongodb.tgz https://fastdl.mongodb.org/osx/mongodb-macos-$( [ "$(uname -m)" = arm64 ] && echo arm64 || echo x86_64 )-8.0.3.tgz
    mkdir -p tools/mongodb && tar -xzf tools/mongodb.tgz -C tools/mongodb --strip-components 1
  fi
  mongod --version | head -1; echo "Setup OK"
}
step1() {
  say "STEP 1  Real NYC taxi data, then HDFS"
  B=https://d37ci6vzurychx.cloudfront.net; rm -f data/SYNTHETIC
  for f in trip-data/yellow_tripdata_2024-01.parquet trip-data/yellow_tripdata_2024-02.parquet trip-data/yellow_tripdata_2024-03.parquet misc/taxi_zones.zip; do
    o=data/raw/$(basename $f); [ -s $o ] || { echo "$f"; curl -fL --progress-bar -o $o.part $B/$f && mv $o.part $o; }
  done
  python 01_prepare.py; hdfs_up; bash 01_load_hdfs.sh
}
step2() { say "STEP 2  MapReduce vs Spark RDD"; hdfs_up; python 02_compare.py 2> results/02_compare.err || { tail -20 results/02_compare.err results/mapreduce.log; die "step 2 failed"; }; }
step3() { say "STEP 3  Cleaning, statistics, hypothesis tests"; hdfs_up; job 03_clean_explore; }
step4() { say "STEP 4  Spark SQL, CSV vs Parquet"; hdfs_up; job 04_sql_parquet; }
step5() { say "STEP 5  MongoDB"; hdfs_up; mongo_up; job 05_mongo; }
step6() { say "STEP 6  Machine learning with MLlib"; hdfs_up; job 06_mllib; }
step7() { say "STEP 7  Deep learning with TensorFlow"; hdfs_up; job 07_deep; }
step9() { say "STEP 9  RideLink export as seed data"; hdfs_up; job 09_ridelink_seed; }
step8() { say "STEP 8  Report"; python 08_report.py; open report.docx || true; }

case "$1" in
  [0-9]) step$1 2>&1 | tee results/step$1.log; say "STEP $1 FINISHED";;
  all) for n in 0 1 2 3 4 5 6 7 8; do step$n 2>&1 | tee results/step$n.log; done; say "EVERYTHING FINISHED";;
  from) for n in 0 $(seq $2 8); do step$n 2>&1 | tee results/step$n.log; done; say "EVERYTHING FINISHED";;
  servers) hdfs_up; mongo_up;;
  stop) hdfs --daemon stop datanode; hdfs --daemon stop namenode; pkill -f 'mongod --dbpath data/mongo' || true; echo "HDFS and the project's MongoDB are stopped";;
  *) sed -n 2p "$0";;
esac
