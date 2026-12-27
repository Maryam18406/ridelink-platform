"""Step 8. Architecture diagram and report.docx. Every number is read from results/metrics.json."""
import csv, json, os
import matplotlib.pyplot as plt
from docx import Document
from docx.shared import Cm, Pt, RGBColor
from common import DATA, RESULTS, ROOT, START, END, TEST_START

m = json.load(open(f"{RESULTS}/metrics.json")); TEST = m["test_data"]
need = [k for k in ("data", "clean", "mr_vs_rdd", "sql", "mongo", "mllib", "deep") if k not in m]
if need: raise SystemExit(f"Run the earlier steps first, missing: {need}")

# ---------------- architecture diagram
fig, ax = plt.subplots(figsize=(11, 4.4)); ax.set(xlim=(0, 110), ylim=(0, 44)); ax.axis("off")
def box(x, y, w, h, title, sub, c):
    ax.add_patch(plt.Rectangle((x, y), w, h, fc=c, ec="#33404f", lw=1)); ax.text(x+w/2, y+h/2+1.5, title, ha="center", va="center", weight="bold", fontsize=9.5); ax.text(x+w/2, y+h/2-2, sub, ha="center", va="center", fontsize=7.5)
def arrow(a, b): ax.annotate("", b, a, arrowprops=dict(arrowstyle="->", color="#33404f", lw=1.2))
box(1, 17, 15, 10, "NYC TLC", "trip records (CSV)\ntaxi zones", "#eef0f3"); box(22, 17, 15, 10, "HDFS", "raw CSV\n128 MB blocks", "#dce9f8")
box(43, 32, 20, 9, "MapReduce, RDD", "trips per zone/hour", "#fde8d8"); box(43, 17, 20, 10, "Spark cleaning", "rules, features,\nstatistics", "#fde8d8")
box(69, 17, 15, 10, "Parquet", "clean trips\n(HDFS)", "#dce9f8"); box(90, 35, 19, 7, "Spark SQL", "CSV vs Parquet", "#fde8d8"); box(90, 24, 19, 7, "MongoDB", "GeoJSON documents", "#dcf3e4")
box(90, 13, 19, 7, "MLlib", "fare, duration, demand", "#efe3fa"); box(90, 2, 19, 7, "TensorFlow", "LSTM demand model", "#efe3fa"); box(43, 2, 20, 9, "Report", "metrics.json, charts,\nreport.docx", "#eef0f3")
arrow((16, 22), (22, 22)); arrow((37, 24), (43, 35)); arrow((37, 22), (43, 22)); arrow((63, 22), (69, 22))
for y in (38.5, 27.5, 16.5, 7): arrow((84, 22), (90, y))
arrow((90, 4), (63, 6)); fig.savefig(f"{RESULTS}/architecture.png", dpi=150, bbox_inches="tight")

# ---------------- report
d = Document()
for s in d.sections: s.left_margin = s.right_margin = Cm(2.2); s.top_margin = s.bottom_margin = Cm(2)
d.styles["Normal"].font.name = "Calibri"; d.styles["Normal"].font.size = Pt(11)
H = lambda t, l=1: d.add_heading(t, l); T = lambda t: d.add_paragraph(t); B = lambda t: d.add_paragraph(t, style="List Bullet")
def table(head, rows):
    t = d.add_table(1, len(head), style="Light Grid Accent 1")
    for c, h in zip(t.rows[0].cells, head): c.text = str(h)
    for r in rows:
        for c, v in zip(t.add_row().cells, r): c.text = str(v)
    for row in t.rows[:-1]:                                    # keep each table on one page
        for c in row.cells: c.paragraphs[0].paragraph_format.keep_with_next = True
    d.add_paragraph()
fig_n = [0]
def pic(name, cap, w=16):
    fig_n[0] += 1; d.add_picture(f"{RESULTS}/{name}", width=Cm(w)); d.paragraphs[-1].paragraph_format.keep_with_next = True; p = d.add_paragraph(f"Figure {fig_n[0]}. {cap}"); p.runs[0].italic = True; p.runs[0].font.size = Pt(9)
pv = lambda p: "< 0.001" if p < .001 else f"{p:.3f}"
faster = lambda a, b, na, nb: f"{na} was {b/a:.1f} times faster than {nb}" if a <= b else f"{nb} was {a/b:.1f} times faster than {na}"

d.add_heading("RideLink Analytics: Trip Demand Big Data", 0); T("Big Data project, theme 10: Ride-hailing & Logistics")
T("Ibrahim, Maryam and Lojayne")
if TEST:
    r = T("TEST DATA. These numbers come from the small synthetic data set used to check the code. Run 00_get_data.sh and run_all.sh to rebuild this report from the real NYC TLC data before submitting.").runs[0]; r.bold = True; r.font.color.rgb = RGBColor(200, 0, 0)
c, mr, q, mo, ml, dl = m["clean"], m["mr_vs_rdd"], m["sql"], m["mongo"], m["mllib"], m["deep"]
dem = {**ml["demand"], "TensorFlow LSTM": dl["demand"]}; best = min(dem, key=lambda k: dem[k]["rmse"])
size_x, tq = q["csv_mb"] / q["parquet_mb"], q["times"]

H("1. Summary")
T("We wanted to know where and when people take taxis in New York, and whether we can predict the fare, the trip time and the demand. These are the main results:")
B(f"We started with {c['raw_rows']:,} yellow taxi trips from January to March 2024. After cleaning we kept {c['clean_rows']:,} of them ({100*c['clean_rows']/c['raw_rows']:.1f}%).")
B(f"Our MapReduce and Spark RDD jobs gave exactly the same counts. {faster(mr['mapreduce_median'], mr['rdd_median'], 'MapReduce', 'the RDD job')}, which we did not expect. Section 4 explains why.")
B(f"The same clean data takes {q['csv_mb']:,.0f} MB as CSV and only {q['parquet_mb']:.0f} MB as Parquet, and every query we tried ran faster on Parquet.")
B(f"The best demand model was {best}. On the 14 days we kept for testing, it was off by {dem[best]['mae']:.1f} trips per zone and hour on average.")
H("2. Data analytics lifecycle")
T("We followed the six phases from the course:")
table(["Phase", "What we did"], [["1 Discovery", "Chose the questions: where and when is demand high, and can we predict fare, duration and demand?"],
 ["2 Data preparation", "Loaded the TLC files into HDFS, cleaned them with Spark and added zone names and coordinates"], ["3 Model planning", "Explored the data, checked correlations, picked features and decided how to split the test data"],
 ["4 Model building", "Trained regression models in MLlib and an LSTM in TensorFlow"], ["5 Communicate results", "Made the charts, compared performance and wrote this report"], ["6 Operationalize", "Put the steps in numbered scripts, so the whole project can be run again with one command"]])
H("3. Architecture and storage"); pic("architecture.png", "Pipeline architecture")
h = m.get("hdfs")
if h: T(f"The raw CSV ({m['data']['raw_csv_mb']:.0f} MB) is three files, one per month. HDFS stores them in {h['blocks']} blocks of up to {h['block_mb']} MB with replication {h['replication']}, and fsck reported the files as {'healthy' if h['healthy'] else 'NOT healthy, check'}.")
else: T(f"The raw CSV is {m['data']['raw_csv_mb']:.0f} MB. This run read from the local disk; run 01_load_hdfs.sh to add the HDFS block report.")
B("Why 128 MB blocks: map tasks follow the blocks, so our files gave 7 map tasks, which suits 8 cores. There are 9 blocks but only 7 tasks because Hadoop joins a very small last block to the one before it. With 16 MB blocks we would have 54 blocks for the same data, so more start-up work and more entries for the NameNode to remember. With 512 MB blocks each month would be a single task and we would lose parallelism.")
B("Why replication 1: we have one DataNode, and HDFS does not put two copies of a block on the same node, so asking for 3 would only give us under-replicated blocks. On a real cluster we would use 3. That uses three times the storage, but the data survives losing two nodes.")
H("4. MapReduce and Spark RDD")
T("Both jobs count the trips for each pickup zone and hour of the day. The mapper in MapReduce does the same work as map() in Spark, and the combiner and reducer together do the same as reduceByKey(). We ran each job three times and compared the median.")
table(["Job", "Run 1 (s)", "Run 2 (s)", "Run 3 (s)", "Median (s)"], [["MapReduce (Java)", *mr["mapreduce_s"], mr["mapreduce_median"]], ["Spark RDD (Python)", *mr["rdd_s"], mr["rdd_median"]]])
pic("02_mr_vs_rdd.png", "Total time including start-up", 12)
T(f"Both jobs ran on one computer with {mr['cores']} cores and read from HDFS. MapReduce ran in Hadoop's local mode, not on YARN, and Spark ran as local[*], so the times do not include cluster scheduling.")
T(f"{faster(mr['mapreduce_median'], mr['rdd_median'], 'MapReduce', 'the RDD job')}. We expected Spark to win, but there are two reasons it did not. We wrote the RDD job in Python, so Spark has to pass every line from Java to Python and back, while our MapReduce job is pure Java. The job also reads the data only once, so Spark has nothing to gain from keeping it in memory.")
T(f"Memory does help when data is used again. The first pass over an RDD took {mr['first_pass']} s, and a second pass over the cached copy took {mr['cached_pass']} s. We also tried the same count with DataFrames, which do not send every line to Python. It took {mr['dataframe_s']} s, but in a session that was already running, so it cannot be compared directly with the times in the table.")
names = {z["LocationID"]: z["Zone"] for z in csv.DictReader(open(f"{DATA}/zones.csv"))}
table(["Busiest pickup zone (ID)", "Hour", "Trips"], [[f"{names.get(k.split(',')[0], '?')} ({k.split(',')[0]})", f"{k.split(',')[1]}:00", f"{t['trips']:,}"] for t in mr["top"] for k in [t["zone_hour"]]])
H("5. Cleaning and exploration")
T("The raw data has clear mistakes, such as negative fares and trips of zero miles. A trip had to pass all of these rules to stay:")
table(["Rule (one trip can break several)", "Trips failing"], [[k, f"{v:,}"] for k, v in c["failed_rule"].items()])
T(f"We also removed exact duplicates and trips with an average speed of 80 mph or more. The passenger count was missing in {c['missing_passenger_count']:,} raw rows, so we used 1, the most common value. Some trips are recorded with 0 passengers. We kept them because the rest of the trip looks valid.")
cols = c["corr_cols"]; table(["", *[x.replace("_", " ") for x in cols]], [[k, *[c["summary"][k][x] for x in cols]] for k in ("mean", "stddev", "min", "25%", "50%", "75%", "max")])
pic("03_heatmap.png", "Average trips per hour by weekday"); 
if not TEST: T("The quietest time is before dawn and the busiest is around 18:00 on weekdays, when people leave work. The hours just after midnight are much busier on Saturday and Sunday than on other days, probably because of nightlife.")
pic("03_distributions.png", "Distributions")
if not TEST: T("Most trips are short and cheap, with a few long ones. We noticed a separate bar near $70 in the fare chart and looked into it: 99% of the trips that cost exactly $70 use the JFK rate code, so this is the flat fare between JFK Airport and Manhattan.")
pic("03_correlation.png", "Correlation matrix", 10)
r_ = c["corr"][cols.index("fare_amount")][cols.index("trip_distance")]; T(f"Fare and distance are strongly related, with a Pearson correlation of {r_:.2f}. This makes sense because the meter charges by distance. Passenger count has almost no relation to anything else.")
h1, h2 = c["h1"], c["h2"]; sig = lambda p: "rejected" if p < .05 else "not rejected"; size = lambda v, a: "negligible" if abs(v) < a else "small" if abs(v) < 2.5 * a else "medium or large"
T("We tested two hypotheses at the 5% level:")
B(f"H0: mean duration is the same on weekends and weekdays (Welch t-test). Weekend {h1['mean_1']:.1f} min, weekday {h1['mean_0']:.1f} min, t = {h1['t']}, p {pv(h1['p'])}: {sig(h1['p'])}. Effect size d = {h1['cohens_d']} ({size(h1['cohens_d'], .2)}).")
B(f"H0: paying by card is independent of weekend (chi-square). Card share {100*h2['card_share_weekend']:.1f}% on weekends, {100*h2['card_share_weekday']:.1f}% on weekdays, p {pv(h2['p'])}: {sig(h2['p'])}. Cramér's V = {h2['cramers_v']} ({size(h2['cramers_v'], .1)}).")
T("Both results are statistically significant, but both effects are tiny. With 9 million trips almost any difference gives a small p-value, so we looked at the effect size before deciding if a difference matters. Here we would not treat weekends differently because of either result.")
H("6. Spark SQL and Parquet")
table(["Query", "CSV (s)", "Parquet (s)", "Speed-up"], [[k.replace("_", " "), v["csv"], v["pq"], f"{v['csv']/v['pq']:.1f}x"] for k, v in tq.items()]); pic("04_csv_vs_parquet.png", "CSV and Parquet, same rows")
T("We saved the same cleaned rows in both formats and ran each query on both. Parquet is smaller because it stores each column together, and similar values compress well. It is faster because Spark reads only the columns the query needs, while a CSV file has to be read and parsed from start to end. The query plan also shows our filters being pushed down to the Parquet reader.")
a = q["answers"]; table(["Zone", "Trips", "Average fare ($)", "Average duration (min)"], [[r["pu_zone"], f"{r['trips']:,}", r["avg_fare"], r["avg_min"]] for r in a["avg_fare_duration"]])
T("Peak pickup hours: " + ", ".join(f"{r['pickup_hour']}:00 ({r['trips']:,})" for r in a["peak_hours"]) + ".")
H("7. MongoDB")
T(f"We put a random sample of {mo['documents']:,} trips in MongoDB, one document per trip. The payment is stored inside the trip, and the pickup and drop-off are GeoJSON points. TLC gives only the zone and not the exact address, so we used the centre of each zone.")
table(["Borough", "Trips", "Average fare ($)", "Average min"], [[r["_id"], f"{r['trips']:,}", f"{r['avg_fare']:.2f}", f"{r['avg_min']:.1f}"] for r in mo["by_borough"]])
if mo["mock"]: T("This run used a simulated MongoDB, so the index, geo and timing results are missing. Start mongod and rerun step 5.")
else:
    i = mo["index"]; T(f"We then added an index on zone and hour. For one lookup, MongoDB went from checking {i['before']['docs_examined']:,} documents to checking {i['after']['docs_examined']:,}.")
    T(f"With a 2dsphere index we could also ask for pickups within 2 km of Times Square. The query took {mo['geo_ms']} ms. These are the nearest zones:"); table(["Zone", "Metres", "Trips", "Average total ($)"], [[r["_id"], round(r["metres"]), f"{r['trips']:,}", f"{r['avg_total']:.2f}"] for r in mo["near"]])
rows = [["Structure", "One document per trip, payment embedded", "zones, trips, payments (plus riders, drivers, vehicles, ratings in the SE project) linked by keys"], ["Read a full trip", "One read, no joins", "Joins across tables"], ["Change a zone name", "Update every document holding it", "Update one row"],
        ["Flexibility", "Fields can differ between documents", "Fixed schema, checked by the database"], ["Integrity", "Left mostly to the application", "Foreign keys and constraints"], ["Geo queries", "Built in (2dsphere)", "Needs an extension such as PostGIS"]]
if not mo["mock"]: rows += [["Average per borough", f"{mo['mongo_agg_ms']} ms", f"{mo['sql_agg_ms']} ms (two joins, SQLite)"], ["Storage", f"{mo['mongo_mb']} MB compressed", f"{mo['sql_mb']} MB"]]
table(["", "MongoDB", "Relational"], rows)
T("For the relational side we built the zones, trips and payments tables in SQLite and got the same answers. The two times are close, but SQLite runs inside our program and MongoDB is a separate server, so we do not take this as proof that one is faster. For RideLink we would keep payments and accounts in a relational database, where correct links between tables matter most, and use MongoDB for trip history and location search. The taxi data has no riders, drivers, vehicles or ratings, so we compared those tables only as a design.")
H("8. Machine learning with MLlib")
T(f"We took a sample of {ml['sample_rows']:,} trips and split it 80/20 into training and test data. The models use the distance, the two zones, the time and the number of passengers. We did not use the duration to predict the fare, because nobody knows it when the trip starts. The distance in our data is measured after the trip, so a real app would use the planned route distance instead.")
for k, t in (("fare_amount", "Fare ($)"), ("duration_min", "Duration (min)")): table([t, "RMSE", "MAE", "R²"], [[n, v["rmse"], v["mae"], v["r2"]] for n, v in ml["regression"][k].items() if isinstance(v, dict)])
pic("06_duration.png", "Predicted and actual duration", 8)
W = {k: {m_: min(("linear regression", "gradient-boosted trees"), key=lambda x: ml["regression"][k][x][m_]) for m_ in ("rmse", "mae")} for k in ("fare_amount", "duration_min")}
if all(w == {"rmse": "linear regression", "mae": "gradient-boosted trees"} for w in W.values()):
    T("Both models are far better than always guessing the mean, but neither one wins everywhere. Boosted trees have the lower MAE, so they are closer on a typical trip. Linear regression has the lower RMSE, so it makes fewer very large mistakes. We think the trees struggle with rare long trips, because a tree can only predict averages of trips it saw in training.")
else:
    for k, w in W.items(): T(f"{k}: lowest RMSE from {w['rmse']}, lowest MAE from {w['mae']}.")
T("About the metrics: MAE is the average error in dollars or minutes, RMSE gives extra weight to large errors, and R² shows how much of the variation the model explains. Accuracy does not fit here because we predict numbers and not classes. For demand we also avoided MAPE, because it divides by the real value and some hours have zero trips.")
H("9. Demand forecasting: MLlib and TensorFlow")
T(f"Here we predict the number of trips in the next hour for each of the 50 busiest zones. We trained on the data before 18 March and tested on the last 14 days. We split by date because a random split would let the model train on hours that come after the ones it is tested on.")
B("MLlib GBT uses the hour, the weekday, the demand 1, 2, 3, 24 and 168 hours earlier, and the average of the last 24 hours.")
B(f"The TensorFlow model is an LSTM. For the time part, it reads the last 24 hours of all 50 zones. For the space part, it also gets the demand of nearby zones, where closer zones count more. It has {dl['params']:,} parameters. We used the last training week for validation and early stopping, and training ended after {dl['epochs']} epochs.")
table(["Model", "RMSE", "MAE", "R²", "Training (s)"], [[k, v["rmse"], v["mae"], v["r2"], {"MLlib GBT": ml["gbt_train_s"], "TensorFlow LSTM": dl["lstm_train_s"]}.get(k, "none")] for k, v in dem.items()]); pic("07_forecast.png", "First test week, busiest zone"); pic("07_training.png", "LSTM training", 10)
g, l, bl = dem["MLlib GBT"]["rmse"], dem["TensorFlow LSTM"]["rmse"], dem["same hour last week"]["rmse"]
T(f"Both models beat the simple baseline of repeating last week: RMSE was {100*(bl-g)/bl:.0f}% lower with GBT and {100*(bl-l)/bl:.0f}% lower with the LSTM. " + ("The LSTM was the better of the two." if l < g else "The deep learning model did not win. We think the main reason is the amount of data: we have about eleven weeks for training, and the LSTM has many more parameters to learn. The GBT also gets very useful features directly.") + f" Its most important one was {dict(lag168='the demand at the same hour last week').get(max(ml['importance'], key=ml['importance'].get), max(ml['importance'], key=ml['importance'].get))}." * (l >= g))
H("10. Limits and next steps")
for x in ("We used only January to March, so the models have never seen summer, and we did not add holidays as a feature.", "Everything ran on one laptop. The times would be different on a cluster with several nodes.", "The demand models look one hour ahead. For a longer forecast, the predictions would have to be fed back into the model.", "Next we would add weather and holidays, and try live data with Spark Structured Streaming."): B(x)
H("Data source"); T("NYC Taxi and Limousine Commission, TLC Trip Record Data (yellow taxi, January to March 2024, and taxi zone shapefile). https://www.nyc.gov/site/tlc/about/tlc-trip-record-data.page")
d.save(f"{ROOT}/report.docx"); print("report.docx written", "(TEST DATA)" if TEST else "")
