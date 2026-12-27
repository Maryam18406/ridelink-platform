"""Step 5. Trip documents with GeoJSON points in MongoDB, compared with a relational design (SQLite)."""
import os, sqlite3, time
from pyspark.sql import functions as F
from common import *

MOCK = os.environ.get("MONGO_MOCK") == "1"     # code check without a server; geo queries are skipped
if MOCK:
    import mongomock; db = mongomock.MongoClient().ridelink
else:
    from pymongo import MongoClient
    db = MongoClient("mongodb://localhost:27017", serverSelectionTimeoutMS=4000).ridelink
    db.command("ping")
N = 20_000 if MOCK else 200_000

s = spark("export trips for MongoDB")
clean = s.read.parquet(CLEAN_PQ)
rows = clean.sample(min(1.0, 1.1 * N / clean.count()), seed=1).limit(N).toPandas()
zones = {r.LocationID: r for r in s.read.csv(ZONES, header=True, schema=ZONE_SCHEMA).collect()}
s.stop()


def place(zid):
    z = zones[zid]
    return {"zone_id": int(zid), "zone": z.Zone, "borough": z.Borough,
            "location": {"type": "Point", "coordinates": [z.lon, z.lat]}}       # GeoJSON order: lon, lat


docs = [{"pickup": {**place(r.PULocationID), "time": r.tpep_pickup_datetime.to_pydatetime(), "hour": int(r.pickup_hour)},
         "dropoff": {**place(r.DOLocationID), "time": r.tpep_dropoff_datetime.to_pydatetime()},
         "distance_mi": float(r.trip_distance), "duration_min": round(float(r.duration_min), 1), "passengers": int(r.passenger_count),
         "payment": {"type": {1: "card", 2: "cash"}.get(r.payment_type, "other"), "fare": float(r.fare_amount),
                     "tip": float(r.tip_amount), "total": float(r.total_amount)}}
        for r in rows.itertuples() if r.PULocationID in zones and r.DOLocationID in zones]
db.trips.drop(); t = {}
with timer("mongo_insert_s", t): db.trips.insert_many(docs)
out = {"documents": db.trips.count_documents({})}


def ms(f, k=5):
    """Median time in ms of f() over k runs, plus its result."""
    ts = []
    for _ in range(k):
        a = time.perf_counter(); r = f(); ts.append(time.perf_counter() - a)
    return round(sorted(ts)[k // 2] * 1000, 1), r


print("\nQ1 long card trips, projection and sort")
q1 = {"payment.type": "card", "distance_mi": {"$gt": 15}}
for d in db.trips.find(q1, {"_id": 0, "pickup.zone": 1, "distance_mi": 1, "payment.total": 1}).sort("distance_mi", -1).limit(3): print(d)

print("\nQ2 average fare and duration per borough")
by_borough = [{"$group": {"_id": "$pickup.borough", "trips": {"$sum": 1}, "avg_fare": {"$avg": "$payment.fare"}, "avg_min": {"$avg": "$duration_min"}}},
              {"$sort": {"trips": -1}}]
out["mongo_agg_ms"], res = ms(lambda: list(db.trips.aggregate(by_borough)))
out["by_borough"] = res; [print(r) for r in res]

print("\nQ3 busiest zone-hours")
busy = [{"$group": {"_id": {"zone": "$pickup.zone", "hour": "$pickup.hour"}, "trips": {"$sum": 1}}}, {"$sort": {"trips": -1}}, {"$limit": 5}]
out["busy"] = [{**r["_id"], "trips": r["trips"]} for r in db.trips.aggregate(busy)]; [print(r) for r in out["busy"]]

if not MOCK:
    print("\nQ4 index effect on a zone + hour lookup")
    q = {"pickup.zone_id": 132, "pickup.hour": 17}
    look = lambda: db.command("explain", {"find": "trips", "filter": q}, verbosity="executionStats")["executionStats"]
    before = look(); db.trips.create_index([("pickup.zone_id", 1), ("pickup.hour", 1)]); after = look()
    out["index"] = {k: {"docs_examined": e["totalDocsExamined"], "ms": e["executionTimeMillis"]} for k, e in (("before", before), ("after", after))}; print(out["index"])

    print("\nQ5 geo: zones with pickups within 2 km of Times Square, nearest first")
    db.trips.create_index([("pickup.location", "2dsphere")])
    times_sq = {"type": "Point", "coordinates": [-73.9855, 40.7580]}
    near = [{"$geoNear": {"near": times_sq, "distanceField": "m", "maxDistance": 2000, "key": "pickup.location", "spherical": True}},
            {"$group": {"_id": "$pickup.zone", "metres": {"$first": "$m"}, "trips": {"$sum": 1}, "avg_total": {"$avg": "$payment.total"}}},
            {"$sort": {"metres": 1}}, {"$limit": 8}]
    out["geo_ms"], res = ms(lambda: list(db.trips.aggregate(near))); out["near"] = res; [print(r) for r in res]

    box = {"type": "Polygon", "coordinates": [[[-74.02, 40.70], [-73.97, 40.70], [-73.97, 40.735], [-74.02, 40.735], [-74.02, 40.70]]]}
    out["in_lower_manhattan"] = db.trips.count_documents({"pickup.location": {"$geoWithin": {"$geometry": box}}}); print("Q6 geoWithin lower Manhattan box:", out["in_lower_manhattan"])
    st = db.command("collstats", "trips"); out["mongo_mb"] = round(st["storageSize"] / 1048576, 1)

# ---- the same data in the relational (3NF) design of the SE project: zones / trips / payments and joins
sq_path = f"{RESULTS}/relational.db"
if os.path.exists(sq_path): os.remove(sq_path)
sq = sqlite3.connect(sq_path)
sq.executescript("""CREATE TABLE zones(zone_id INTEGER PRIMARY KEY, zone TEXT, borough TEXT, lon REAL, lat REAL);
CREATE TABLE trips(trip_id INTEGER PRIMARY KEY, pu_zone INTEGER REFERENCES zones, do_zone INTEGER REFERENCES zones,
  pickup TEXT, dropoff TEXT, distance_mi REAL, duration_min REAL, passengers INTEGER);
CREATE TABLE payments(payment_id INTEGER PRIMARY KEY, trip_id INTEGER UNIQUE REFERENCES trips, type TEXT, fare REAL, tip REAL, total REAL);""")
with timer("sql_insert_s", t):
    sq.executemany("INSERT INTO zones VALUES(?,?,?,?,?)", [(z.LocationID, z.Zone, z.Borough, z.lon, z.lat) for z in zones.values()])
    sq.executemany("INSERT INTO trips VALUES(?,?,?,?,?,?,?,?)", [(i, d["pickup"]["zone_id"], d["dropoff"]["zone_id"], str(d["pickup"]["time"]), str(d["dropoff"]["time"]),
                    d["distance_mi"], d["duration_min"], d["passengers"]) for i, d in enumerate(docs)])
    sq.executemany("INSERT INTO payments VALUES(?,?,?,?,?,?)", [(i, i, *(d["payment"][k] for k in ("type", "fare", "tip", "total"))) for i, d in enumerate(docs)])
    sq.commit()
SQL = """SELECT z.borough, COUNT(*), AVG(p.fare), AVG(t.duration_min) FROM trips t JOIN zones z ON z.zone_id = t.pu_zone
         JOIN payments p ON p.trip_id = t.trip_id GROUP BY z.borough ORDER BY 2 DESC"""
out["sql_agg_ms"], rel = ms(lambda: sq.execute(SQL).fetchall()); sq.close()
assert [r[1] for r in rel] == [r["trips"] for r in out["by_borough"]], "MongoDB and SQL disagree"
out["sql_mb"] = round(os.path.getsize(sq_path) / 1048576, 1); os.remove(sq_path)
save("mongo", mock=MOCK, **out, **t); print("\nSame answer from both. Mongo", out["mongo_agg_ms"], "ms, SQL joins", out["sql_agg_ms"], "ms")
