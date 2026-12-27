"""Step 6. MLlib: (a) fare and duration regression, (b) hourly demand forecasting per zone."""
import matplotlib.pyplot as plt
from pyspark.ml import Pipeline
from pyspark.ml.evaluation import RegressionEvaluator
from pyspark.ml.feature import OneHotEncoder, StringIndexer, VectorAssembler
from pyspark.ml.regression import GBTRegressor, LinearRegression
from pyspark.ml.tuning import ParamGridBuilder, TrainValidationSplit
from pyspark.sql import functions as F, Window
from common import *

s = spark("MLlib"); df = s.read.parquet(CLEAN_PQ); n = df.count()


def score(pred, label):
    return {m: round(RegressionEvaluator(labelCol=label, predictionCol="prediction", metricName=m).evaluate(pred), 3) for m in ("rmse", "mae", "r2")}


# ================= (a) fare and duration, using only what is known when the trip starts
d = df.select("fare_amount", "duration_min", "trip_distance", "passenger_count", "pickup_hour", "dow", "is_weekend", "PULocationID", "DOLocationID")
d = d.sample(min(1.0, 300_000 / n), seed=1).cache()
train, test = d.randomSplit([.8, .2], seed=42)
idx = StringIndexer(inputCols=["PULocationID", "DOLocationID"], outputCols=["pu", "do"], handleInvalid="keep")
reg = {}
for label in ("fare_amount", "duration_min"):
    mean = train.agg(F.avg(label)).first()[0]
    reg[label] = {"baseline (mean)": score(test.withColumn("prediction", F.lit(mean)), label)}

    ohe = OneHotEncoder(inputCols=["pu", "do", "pickup_hour", "dow"], outputCols=["pu_v", "do_v", "hour_v", "dow_v"], handleInvalid="keep")
    va = VectorAssembler(inputCols=["trip_distance", "passenger_count", "is_weekend", "pu_v", "do_v", "hour_v", "dow_v"], outputCol="features")
    lr = LinearRegression(labelCol=label)
    tvs = TrainValidationSplit(estimator=Pipeline(stages=[idx, ohe, va, lr]), evaluator=RegressionEvaluator(labelCol=label),
                               estimatorParamMaps=ParamGridBuilder().addGrid(lr.regParam, [0.001, 0.01, 0.1]).build(), trainRatio=.8, parallelism=2, seed=42)
    m = tvs.fit(train); reg[label]["linear regression"] = score(m.transform(test), label)
    reg[label]["best_regParam"] = m.bestModel.stages[-1].getRegParam()

    va = VectorAssembler(inputCols=["trip_distance", "passenger_count", "is_weekend", "pu", "do", "pickup_hour", "dow"], outputCol="features")
    gbt = GBTRegressor(labelCol=label, maxBins=300, maxDepth=6, maxIter=40, stepSize=.15, seed=42)   # maxBins >= number of zones
    pred = Pipeline(stages=[idx, va, gbt]).fit(train).transform(test).cache()
    reg[label]["gradient-boosted trees"] = score(pred, label); print(label, reg[label])
    if label == "duration_min": p = pred.sample(min(1.0, 3000 / pred.count()), seed=1).select(label, "prediction").toPandas()
fig, ax = plt.subplots(figsize=(4, 3.6)); ax.scatter(p.duration_min, p.prediction, s=5, alpha=.35, color="#2a78d6"); ax.plot([0, 80], [0, 80], color="black", lw=1)
ax.set(xlim=(0, 80), ylim=(0, 80), xlabel="Actual duration (min)", ylabel="Predicted (min)"); ax.set_title("GBT, test trips", loc="left"); chart(fig, "06_duration.png")

# ================= (b) demand: trips per hour in the 50 busiest zones
cnt = df.groupBy("PULocationID", F.date_trunc("hour", "tpep_pickup_datetime").alias("ts")).agg(F.count("*").alias("y"))
top = cnt.filter(F.col("ts") < TEST_START).groupBy("PULocationID").sum("y").orderBy(F.desc("sum(y)")).limit(50).select("PULocationID")
hours = s.sql(f"SELECT explode(sequence(timestamp'{START} 00:00:00', timestamp'{END} 00:00:00' - interval 1 hour, interval 1 hour)) ts")
w = Window.partitionBy("PULocationID").orderBy("ts")
feat = (hours.crossJoin(top).join(cnt, ["PULocationID", "ts"], "left").fillna(0, ["y"])          # hours with no trips count as 0
        .withColumn("hour", F.hour("ts")).withColumn("dow", F.dayofweek("ts")).withColumn("is_weekend", F.col("dow").isin(1, 7).cast("int")))
for k in (1, 2, 3, 24, 168): feat = feat.withColumn(f"lag{k}", F.lag("y", k).over(w))
feat = feat.withColumn("mean24", F.avg("y").over(w.rowsBetween(-24, -1)))                         # past only, no leakage
feat.write.mode("overwrite").parquet(DEMAND)
feat = s.read.parquet(DEMAND).dropna().cache()
tr, te = feat.filter(F.col("ts") < TEST_START), feat.filter(F.col("ts") >= TEST_START)           # split by time, never randomly
va = VectorAssembler(inputCols=["hour", "dow", "is_weekend", "lag1", "lag2", "lag3", "lag24", "lag168", "mean24"], outputCol="features")
dem = {"same hour last week": score(te.withColumn("prediction", F.col("lag168").cast("double")), "y")}
t = {}
with timer("gbt_train_s", t): model = Pipeline(stages=[va, GBTRegressor(labelCol="y", maxDepth=5, maxIter=60, seed=42)]).fit(tr)
pred = model.transform(te); dem["MLlib GBT"] = score(pred, "y")
imp = dict(zip(va.getInputCols(), [round(float(x), 3) for x in model.stages[-1].featureImportances.toArray()]))
pred.select("PULocationID", "ts", "y", "prediction").toPandas().to_csv(f"{RESULTS}/demand_gbt.csv", index=False)
print("demand", dem); print("importance", imp)
save("mllib", regression=reg, sample_rows=d.count(), demand=dem, importance=imp, train_rows=tr.count(), test_rows=te.count(), **t); s.stop()
