"""Step 3. Cleaning, summary statistics, charts, correlation and hypothesis tests."""
import matplotlib.pyplot as plt, numpy as np
from pyspark.sql import functions as F
from pyspark.ml.feature import VectorAssembler
from pyspark.ml.stat import Correlation
from scipy import stats
from common import *

s = spark("clean and explore")
raw = s.read.csv(RAW_CSV, header=True, schema=RAW_SCHEMA).withColumn(
    "duration_min", (F.unix_timestamp("tpep_dropoff_datetime") - F.unix_timestamp("tpep_pickup_datetime")) / 60)

# ---- cleaning: each rule is a condition a valid trip must satisfy
rules = {
    "pickup inside study period": (F.col("tpep_pickup_datetime") >= START) & (F.col("tpep_pickup_datetime") < END),
    "duration 1 to 180 min": F.col("duration_min").between(1, 180),
    "distance 0.1 to 100 miles": F.col("trip_distance").between(0.1, 100),
    "fare $2.50 to $500": F.col("fare_amount").between(2.5, 500),
    "known zones (1 to 263)": F.col("PULocationID").between(1, 263) & F.col("DOLocationID").between(1, 263),
}
ok = {k: F.coalesce(c, F.lit(False)) for k, c in rules.items()}
row = raw.agg(F.count("*").alias("n"), F.sum(F.col("passenger_count").isNull().cast("int")).alias("no_pc"),
              *[F.sum((~c).cast("int")).alias(k) for k, c in ok.items()]).first().asDict()
n_raw, no_pc = row.pop("n"), row.pop("no_pc")
keep = F.lit(True)
for c in ok.values(): keep = keep & c
zones = s.read.csv(ZONES, header=True, schema=ZONE_SCHEMA)
z = F.broadcast(zones.select(F.col("LocationID").alias("PULocationID"), F.col("Borough").alias("pu_borough"), F.col("Zone").alias("pu_zone")))
clean = (raw.filter(keep).dropDuplicates(COLUMNS)
         .fillna({"passenger_count": 1})                        # missing count -> most common value
         .withColumn("pickup_hour", F.hour("tpep_pickup_datetime"))
         .withColumn("dow", F.dayofweek("tpep_pickup_datetime")) # 1 = Sunday ... 7 = Saturday
         .withColumn("is_weekend", F.col("dow").isin(1, 7).cast("int"))
         .withColumn("speed_mph", F.col("trip_distance") / (F.col("duration_min") / 60))
         .filter("speed_mph < 80").join(z, "PULocationID"))
clean.write.mode("overwrite").parquet(CLEAN_PQ)
df = s.read.parquet(CLEAN_PQ).cache()
n = df.count()
print(f"raw {n_raw:,} -> clean {n:,}  ({100*n/n_raw:.1f}% kept)"); print(row)

# ---- summary statistics
num = ["fare_amount", "trip_distance", "duration_min", "tip_amount", "speed_mph", "passenger_count"]
df.select(num).summary("mean", "stddev", "min", "25%", "50%", "75%", "max").show()
summ = {r["summary"]: {c: round(float(r[c]), 2) for c in num}
        for r in df.select(num).summary("mean", "stddev", "min", "25%", "50%", "75%", "max").collect()}

# ---- correlation matrix (Pearson)
vec = VectorAssembler(inputCols=num, outputCol="v").transform(df).select("v")
corr = Correlation.corr(vec, "v").first()[0].toArray()

# ---- hypothesis tests. With millions of rows p is almost always ~0, so we also report the effect size
def welch(col, by):
    g = {r[by]: r for r in df.groupBy(by).agg(F.avg(col).alias("m"), F.stddev(col).alias("sd"), F.count("*").alias("n")).collect()}
    a, b = g[1], g[0]
    t = stats.ttest_ind_from_stats(a.m, a.sd, a.n, b.m, b.sd, b.n, equal_var=False)
    d = (a.m - b.m) / np.sqrt((a.sd**2 + b.sd**2) / 2)
    return dict(mean_1=round(a.m, 3), mean_0=round(b.m, 3), t=round(float(t.statistic), 2), p=float(t.pvalue), cohens_d=round(float(d), 3))

h1 = welch("duration_min", "is_weekend")
tab = df.filter("payment_type in (1,2)").crosstab("is_weekend", "payment_type").orderBy("is_weekend_payment_type").toPandas().set_index("is_weekend_payment_type").astype(float)
chi2, p, dof, _ = stats.chi2_contingency(tab.values)
h2 = dict(chi2=round(float(chi2), 1), p=float(p), cramers_v=round(float(np.sqrt(chi2 / tab.values.sum())), 4),
          card_share_weekday=round(tab.loc["0", "1"] / tab.loc["0"].sum(), 4), card_share_weekend=round(tab.loc["1", "1"] / tab.loc["1"].sum(), 4))
print("H1 duration weekend vs weekday", h1); print("H2 card use weekend vs weekday", h2)
save("clean", raw_rows=n_raw, clean_rows=n, failed_rule=row, missing_passenger_count=no_pc, summary=summ,
     corr_cols=num, corr=np.round(corr, 3).tolist(), h1=h1, h2=h2)

# ---- charts
heat = df.groupBy("dow", "pickup_hour").count().toPandas().pivot(index="dow", columns="pickup_hour", values="count").fillna(0)
fig, ax = plt.subplots(figsize=(8, 2.8))
im = ax.imshow(heat.values / 13, aspect="auto", cmap="Blues")     # 13 weeks in the period
ax.set_yticks(range(7), ["Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"]); ax.set_xticks(range(0, 24, 2), range(0, 24, 2)); ax.set_xlabel("Pickup hour")
fig.colorbar(im, label="Trips per hour"); ax.set_title("Average demand by day and hour", loc="left"); chart(fig, "03_heatmap.png")

fig, axs = plt.subplots(1, 3, figsize=(10, 2.8))
for ax, c, hi, lab in zip(axs, ["fare_amount", "trip_distance", "duration_min"], [80, 20, 80], ["Fare ($)", "Distance (miles)", "Duration (min)"]):
    edges, cnt = df.filter(F.col(c) < hi).select(c).rdd.flatMap(lambda r: r).histogram(40)
    ax.stairs(cnt, edges, fill=True, color="#2a78d6"); ax.set_xlabel(lab); ax.spines[["top", "right"]].set_visible(False)
axs[0].set_ylabel("Trips"); fig.suptitle("Distributions after cleaning (long tails cut off)", x=.02, ha="left"); fig.tight_layout(); chart(fig, "03_distributions.png")

fig, ax = plt.subplots(figsize=(5, 4.2))
ax.imshow(corr, cmap="RdBu_r", vmin=-1, vmax=1)
for i in range(len(num)):
    for j in range(len(num)): ax.text(j, i, f"{corr[i,j]:.2f}", ha="center", va="center", fontsize=8, color="white" if abs(corr[i, j]) > .6 else "black")
ax.set_xticks(range(len(num)), num, rotation=40, ha="right"); ax.set_yticks(range(len(num)), num); ax.set_title("Pearson correlation", loc="left"); chart(fig, "03_correlation.png")
s.stop()
