"""Step 2. The same count as TripsPerZoneHour.java, written with Spark RDD transformations.
usage: spark-submit 02_rdd_job.py <input> <output>"""
import sys
from common import spark

s = spark("RDD trips per zone and hour")
sc = s.sparkContext
src, dst = sys.argv[1], sys.argv[2]
p = s._jvm.org.apache.hadoop.fs.Path(dst)
p.getFileSystem(s._jsc.hadoopConfiguration()).delete(p, True)


def zone_hour(line):
    f = line.split(",")
    return f[7] + "," + f[1][11:13]


counts = (sc.textFile(src)
          .filter(lambda line: "VendorID" not in line)   # drop headers
          .map(lambda line: (zone_hour(line), 1))                 # = Mapper
          .reduceByKey(lambda a, b: a + b))                       # = Combiner + Reducer
print(counts.toDebugString().decode())                            # lineage: one shuffle, two stages
counts.map(lambda kv: f"{kv[0]}\t{kv[1]}").saveAsTextFile(dst)
s.stop()
