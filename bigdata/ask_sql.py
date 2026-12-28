"""Live Spark SQL on the cleaned taxi trips. Reads only: nothing is saved or changed."""
import os, re, time
try: import readline            # arrow keys bring back the last query
except ImportError: pass
from common import *

s = spark("Live SQL")
s.read.parquet(CLEAN_PQ).createOrReplaceTempView("trips")
s.read.csv(ZONES, header=True, schema=ZONE_SCHEMA).createOrReplaceTempView("zones")
try: s.read.csv(CLEAN_CSV, header=True, schema=s.table("trips").schema).createOrReplaceTempView("trips_csv")
except Exception: print("(CSV copy not found, so only the Parquet table is available)")
EX = {
 "1": ("Ten busiest zones, average fare and duration", "SELECT pu_zone, COUNT(*) trips, ROUND(AVG(fare_amount),2) avg_fare, ROUND(AVG(duration_min),1) avg_min FROM trips GROUP BY pu_zone ORDER BY trips DESC LIMIT 10"),
 "2": ("Busiest hours", "SELECT pickup_hour, COUNT(*) trips FROM trips GROUP BY pickup_hour ORDER BY trips DESC LIMIT 5"),
 "3": ("Busiest hours at JFK Airport", "SELECT pickup_hour, COUNT(*) trips FROM trips WHERE pu_zone = 'JFK Airport' GROUP BY pickup_hour ORDER BY trips DESC LIMIT 5"),
 "4": ("Join with the zones table: trips per borough", "SELECT z.Borough, COUNT(*) trips, ROUND(AVG(t.fare_amount),2) avg_fare FROM trips t JOIN zones z ON t.PULocationID = z.LocationID GROUP BY z.Borough HAVING COUNT(*) > 100 ORDER BY trips DESC"),
 "5": ("Query 2 on the CSV copy, to compare the time", "SELECT pickup_hour, COUNT(*) trips FROM trips_csv GROUP BY pickup_hour ORDER BY trips DESC LIMIT 5"),
}
HELP = "\nExamples (type the number):\n" + "\n".join(f"  {k}  {v[0]}" for k, v in EX.items()) + """
Or type your own SQL on one line. Other commands:
  cols   columns of the trips table        plan   how Spark runs the last query
  help   show this again                   q      back to the menu
"""
QUIET = os.environ.get("DEMO") == "1"
if not QUIET: print("\nLIVE SPARK SQL. Tables: trips (Parquet), trips_csv (CSV), zones.  Spark page:", s.sparkContext.uiWebUrl, HELP)
last = None
while True:
    try: x = input("sql> ").strip().rstrip(";")
    except (EOFError, KeyboardInterrupt): print(); break
    if not x: continue
    if x.lower() in ("q", "quit", "exit"): break
    if x.lower() == "help": print(HELP); continue
    if x.lower() == "cols": s.table("trips").printSchema(); continue
    if x.lower() == "plan":
        s.sql(last).explain() if last else print("Run a query first"); continue
    if x in EX: x = EX[x][1]; print(x)
    if not re.match(r"(?i)(select|with|show|describe|explain)\b", x): print("Only SELECT queries here, so the data stays safe. Type help for examples."); continue
    try:
        t = time.perf_counter(); d = s.sql(x); rows = d.take(20); dt = time.perf_counter() - t; last = x
        s.createDataFrame(rows, d.schema).show(20, False) if rows else print("No rows")
        print(f"{dt:.2f} seconds")
    except Exception as e: print("Error:", str(e).split("\n")[0][:300])
s.stop()
