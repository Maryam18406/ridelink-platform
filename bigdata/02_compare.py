"""Step 2. Run the MapReduce job and the RDD job three times each, check they agree, compare times."""
import glob, os, shutil, statistics, subprocess, time
import matplotlib.pyplot as plt
from common import BASE, RAW_CSV, RAW_SCHEMA, ROOT, RESULTS, chart, save, spark, timer

RUNS, CORES = 3, os.cpu_count()
MEM = os.environ.get("DRIVER_MEM", "4g")
build = f"{ROOT}/mr/build"; os.makedirs(build, exist_ok=True)
if shutil.which("hadoop"):
    cp = subprocess.check_output(["hadoop", "classpath"], text=True).strip()
    mr = ["hadoop", "jar", f"{ROOT}/mr/trips.jar", "TripsPerZoneHour"]
else:                                   # no Hadoop installed: use the Hadoop client that ships with PySpark
    import pyspark
    cp = f"{os.path.dirname(pyspark.__file__)}/jars/*"
    mr = ["java", "-Xmx2g", "-cp", f"{ROOT}/mr/trips.jar:{cp}", "TripsPerZoneHour"]
subprocess.check_call(["javac", "-nowarn", "-cp", cp, "-d", build, f"{ROOT}/mr/TripsPerZoneHour.java"])
subprocess.check_call(["jar", "cf", f"{ROOT}/mr/trips.jar", "-C", build, "."])

# both jobs run on this computer without YARN. Hadoop then runs one map task at a time; allow one per core so the comparison is fair
mr += ["-Dmapreduce.framework.name=local", f"-Dmapreduce.local.map.tasks.maximum={CORES}", RAW_CSV, BASE + "/out_mapreduce"]
rdd = ["spark-submit", "--master", f"local[{CORES}]", "--driver-memory", MEM,
       f"{ROOT}/02_rdd_job.py", RAW_CSV, BASE + "/out_rdd"]


def run(cmd, name):
    times = []
    for i in range(RUNS):
        t = time.perf_counter()
        with open(f"{RESULTS}/{name}.log", "w") as log:
            subprocess.check_call(cmd, stdout=log, stderr=subprocess.STDOUT)
        times.append(round(time.perf_counter() - t, 1)); print(name, "run", i + 1, times[-1], "s")
    return times


mr_t, rdd_t = run(mr, "mapreduce"), run(rdd, "spark_rdd")

os.environ.setdefault("PYSPARK_SUBMIT_ARGS", f"--master local[{CORES}] --driver-memory {MEM} pyspark-shell")
s = spark("compare outputs")
load = lambda p: dict(l.split("\t") for l in s.sparkContext.textFile(p).collect())
a, b = load(BASE + "/out_mapreduce"), load(BASE + "/out_rdd")
assert a == b, "MapReduce and RDD results differ"
top = sorted(((int(v), k) for k, v in a.items()), reverse=True)[:5]
print("identical results:", len(a), "keys, top:", top)

# the benefit of memory: a second pass over the same cached RDD
r = s.sparkContext.textFile(RAW_CSV).map(lambda l: l.split(",")[7]).cache(); c = {}
with timer("first_pass", c): r.count()
with timer("cached_pass", c): r.count()
# same count with the DataFrame API: runs in the JVM, no Python per line
df = s.read.csv(RAW_CSV, header=True, schema=RAW_SCHEMA)
with timer("dataframe_s", c): k = df.selectExpr("PULocationID z", "hour(tpep_pickup_datetime) h").groupBy("z", "h").count().collect()
assert {f"{x.z},{x.h:02d}": str(x["count"]) for x in k} == a
s.stop()

save("mr_vs_rdd", mapreduce_s=mr_t, rdd_s=rdd_t, mapreduce_median=statistics.median(mr_t),
     rdd_median=statistics.median(rdd_t), keys=len(a), top=[{"zone_hour": k, "trips": v} for v, k in top],
     cores=CORES, **c)
fig, ax = plt.subplots(figsize=(6, 2.4))
bars = ax.barh(["Spark RDD (Python)", "MapReduce (Java)"], [statistics.median(rdd_t), statistics.median(mr_t)], color=["#2a78d6", "#8a8f98"])
ax.bar_label(bars, fmt="%.1f s", padding=3); ax.margins(x=.15); ax.spines[["top", "right"]].set_visible(False)
ax.set_title("Trips per zone and hour: median of 3 runs", loc="left"); chart(fig, "02_mr_vs_rdd.png")
