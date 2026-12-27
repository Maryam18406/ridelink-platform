"""Step 4. Same cleaned rows stored as CSV and as Parquet: size, then Spark SQL query time on both."""
import statistics
import matplotlib.pyplot as plt, numpy as np
from common import *

s = spark("SQL and Parquet")
pq = s.read.parquet(CLEAN_PQ)
pq.write.mode("overwrite").option("header", True).csv(CLEAN_CSV)
csv = s.read.csv(CLEAN_CSV, header=True, schema=pq.schema)     # schema given, so CSV loses no time guessing types
sizes = {"csv_mb": size_mb(s, CLEAN_CSV), "parquet_mb": size_mb(s, CLEAN_PQ)}

QUERIES = {
 "avg_fare_duration": """SELECT PULocationID, pu_zone, COUNT(*) trips, ROUND(AVG(fare_amount),2) avg_fare,
      ROUND(AVG(duration_min),1) avg_min FROM {t} GROUP BY PULocationID, pu_zone ORDER BY trips DESC LIMIT 10""",
 "peak_hours": """SELECT pickup_hour, COUNT(*) trips FROM {t} GROUP BY pickup_hour ORDER BY trips DESC LIMIT 5""",
 "peak_hour_per_zone": """SELECT * FROM (SELECT pu_zone, pickup_hour, COUNT(*) trips,
      RANK() OVER (PARTITION BY pu_zone ORDER BY COUNT(*) DESC) r FROM {t} GROUP BY pu_zone, pickup_hour)
      WHERE r = 1 ORDER BY trips DESC LIMIT 10""",
 "airport_filter": """SELECT COUNT(*) trips, ROUND(AVG(total_amount),2) avg_total FROM {t} WHERE PULocationID = 132 AND trip_distance > 10""",
}
csv.createOrReplaceTempView("trips_csv"); pq.createOrReplaceTempView("trips_pq")
times, answers = {}, {}
for name, q in QUERIES.items():
    times[name] = {}
    for fmt in ("csv", "pq"):
        t = {}
        for i in range(4):                                     # the first run is a warm-up and is dropped
            with timer(i, t): rows = s.sql(q.format(t="trips_" + fmt)).collect()
        times[name][fmt] = statistics.median([t[1], t[2], t[3]])
    answers[name] = [r.asDict() for r in rows]
    print(f"\n{name}: csv {times[name]['csv']}s, parquet {times[name]['pq']}s"); s.sql(q.format(t="trips_pq")).show(truncate=False)
s.sql(QUERIES["airport_filter"].format(t="trips_pq")).explain()   # see PushedFilters and the short ReadSchema
save("sql", times=times, answers=answers, **sizes); print(sizes)

fig, axs = plt.subplots(1, 2, figsize=(10, 3), width_ratios=[1, 2.4]); x = np.arange(len(times))
b = axs[0].bar(["CSV", "Parquet"], list(sizes.values()), color=["#8a8f98", "#2a78d6"]); axs[0].bar_label(b, fmt="%.0f"); axs[0].set_title("Size on disk (MB)", loc="left")
for k, fmt, c, l in ((-.2, "csv", "#8a8f98", "CSV"), (.2, "pq", "#2a78d6", "Parquet")):
    b = axs[1].bar(x + k, [v[fmt] for v in times.values()], .38, color=c, label=l); axs[1].bar_label(b, fmt="%.2f", fontsize=8)
axs[1].set_xticks(x, [k.replace("_", " ") for k in times], fontsize=8); axs[1].set_title("Query time (s), median of 3", loc="left"); axs[1].legend(frameon=False)
for a in axs: a.spines[["top", "right"]].set_visible(False)
fig.tight_layout(); chart(fig, "04_csv_vs_parquet.png"); s.stop()
