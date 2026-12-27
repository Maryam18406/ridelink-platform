#!/usr/bin/env bash
# Step 1b. Load into HDFS with an explicit block size and replication factor, then prove it with fsck.
set -e
cd "$(dirname "$0")"
H=${RIDELINK_BASE:?run first: export RIDELINK_BASE=/user/\$USER/ridelink}
BLOCK=134217728   # 128 MB
REPL=1            # one DataNode, so more replicas have nowhere to go
hdfs dfs -mkdir -p "$H"
hdfs dfs -rm -r -f -skipTrash "$H/trips_csv" "$H/zones.csv"
hdfs dfs -D dfs.blocksize=$BLOCK -D dfs.replication=$REPL -put data/trips_csv data/zones.csv "$H/"
hdfs dfs -ls -h "$H/trips_csv"
hdfs fsck "$H/trips_csv" -files -blocks | tee results/hdfs_fsck.txt
python3 - <<P
import re
from common import save
t = open("results/hdfs_fsck.txt").read()
save("hdfs", block_mb=$BLOCK // 1048576, replication=$REPL,
     blocks=int(re.search(r"Total blocks \(validated\):\s*(\d+)", t).group(1)), healthy="is HEALTHY" in t)
P
