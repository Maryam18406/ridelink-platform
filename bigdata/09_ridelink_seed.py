"""Step 9. Loads the tables exported from the RideLink platform (Software Engineering project) into the pipeline.
Reads the CSV and JSON exports only. It does not connect to the platform or change it, or the taxi results.
usage: spark-submit 09_ridelink_seed.py [folder with the exports]"""
import json, os, sys
from pyspark.sql import functions as F
from common import *

# the exports are in database/exports of the repository; a copy can also be in data/ridelink_export
places = sys.argv[1:] or [os.path.join(ROOT, "..", "database", "exports"), os.path.join(DATA, "ridelink_export")]
SRC = next((os.path.abspath(p) for p in places if os.path.exists(os.path.join(p, "trip.csv"))), None)
if SRC is None: sys.exit("Exports not found. Pass their folder: spark-submit 09_ridelink_seed.py <folder>")
print("Exports:", SRC)

SCHEMAS = {
    "rider": "RiderID INT, FirstName STRING, LastName STRING, PhoneNo STRING, Email STRING",
    "driver": "DriverID INT, FirstName STRING, LastName STRING, PhoneNo STRING, Email STRING, Availability STRING, LicenseNo STRING",
    "vehicle": "VehicleID INT, DriverID INT, PlateNo STRING, Color STRING, Model STRING, VehicleType STRING",
    "trip": "TripID INT, RiderID INT, DriverID INT, PickupLocation STRING, Destination STRING, TripDate TIMESTAMP, TripType STRING, Fare DOUBLE, TripStatus STRING",
    "payment": "PaymentID INT, TripID INT, Amount DOUBLE, Method STRING, PaymentDate TIMESTAMP, PaymentStatus STRING",
    "rating": "RatingID INT, TripID INT, Score INT, Comment STRING, RatingDate DATE",
}
s = spark("RideLink export as seed data")
t = {n: s.read.csv(f"file://{SRC}/{n}.csv", header=True, schema=c, nullValue="NULL", mode="FAILFAST").cache() for n, c in SCHEMAS.items()}

# ---- 1. check the exports: same rows in CSV and JSON, and every key points to a real row
js = json.load(open(os.path.join(SRC, "ridelink_data.json"), encoding="utf-8-sig"))
rows = {}
for n, d in t.items():
    key = d.columns[0]
    ids = sorted(r[0] for r in d.select(key).collect())
    assert ids == sorted(r[key] for r in js[n.upper()]), f"{n}: CSV and JSON do not match"
    rows[n] = len(ids)
for child, key, parent in (("trip", "RiderID", "rider"), ("trip", "DriverID", "driver"), ("vehicle", "DriverID", "driver"),
                           ("payment", "TripID", "trip"), ("rating", "TripID", "trip")):
    lost = t[child].filter(F.col(key).isNotNull()).join(t[parent], key, "left_anti").count()
    assert lost == 0, f"{child}.{key}: {lost} rows without a {parent}"
print("Rows:", rows, "\nCSV and JSON match, and all foreign keys are valid")

# ---- 2. one row per trip, with the column names of the taxi pipeline. Names, phones, emails and plates are left out
trips = (t["trip"].join(t["payment"].drop("PaymentID"), "TripID", "left").join(t["rating"].select("TripID", "Score"), "TripID", "left")
         .join(t["vehicle"].select("DriverID", "VehicleType"), "DriverID", "left")
         .select(F.col("TripID").alias("trip_id"), F.col("PickupLocation").alias("pu_zone"), F.col("Destination").alias("do_zone"),
                 F.col("TripDate").alias("pickup_datetime"), F.hour("TripDate").alias("pickup_hour"), F.dayofweek("TripDate").alias("dow"),
                 F.col("TripType").alias("trip_type"), F.col("TripStatus").alias("status"), F.col("VehicleType").alias("vehicle_type"),
                 F.col("Fare").alias("fare_amount"), F.lower("Method").alias("payment_type"), F.col("PaymentStatus").alias("payment_status"),
                 F.col("Amount").alias("total_amount"), F.col("Score").alias("rating")).orderBy("trip_id"))
SEED = BASE + "/ridelink_seed"
trips.coalesce(1).write.mode("overwrite").parquet(SEED)
trips = s.read.parquet(SEED).cache(); trips.createOrReplaceTempView("ridelink"); trips.show(truncate=False)
print("Saved as Parquet:", SEED)

# ---- 3. the same analysis as the taxi data
print("Trips per pickup place and hour (Spark RDD, as in step 2)")
pairs = trips.rdd.map(lambda r: ((r.pu_zone, r.pickup_hour), 1)).reduceByKey(lambda a, b: a + b).sortByKey().collect()
for (zone, hour), n in pairs: print(f"  {zone}, {hour:02d}:00  {n}")
print("Average fare per pickup place (Spark SQL, as in step 4)")
fares = s.sql("SELECT pu_zone, COUNT(*) trips, ROUND(AVG(fare_amount),2) avg_fare FROM ridelink GROUP BY pu_zone ORDER BY trips DESC, pu_zone"); fares.show()
tot = s.sql("SELECT COUNT(*) trips, ROUND(AVG(fare_amount),2) avg_fare, SUM(IF(payment_status = 'Paid', total_amount, 0)) revenue, AVG(rating) avg_rating FROM ridelink").first().asDict()
print("Totals:", tot, "(revenue and rating should equal the RideLink dashboard)")
json.dump({"rows": rows, "totals": tot, "zone_hour": [[z, h, n] for (z, h), n in pairs], "avg_fare": [r.asDict() for r in fares.collect()]},
          open(os.path.join(RESULTS, "09_ridelink_seed.json"), "w"), indent=1)
s.stop()
