"""Live MongoDB queries on the 200,000 trip documents. Reads only."""
import json, os, sys, time
try: import readline
except ImportError: pass
if os.environ.get("MONGO_MOCK") == "1":
    import mongomock; db = mongomock.MongoClient().ridelink
    db.trips.insert_many(json.load(open(sys.argv[1])))
else:
    from pymongo import MongoClient
    db = MongoClient("mongodb://localhost:27017", serverSelectionTimeoutMS=4000).ridelink
c = db.trips; n = c.count_documents({})
if n == 0: sys.exit("The trips collection is empty. Run option 5 once, then try again.")

def agg(p, fmt):
    print("db.trips.aggregate(" + json.dumps(p) + ")\n")
    t = time.perf_counter(); r = list(c.aggregate(p)); dt = (time.perf_counter() - t) * 1000
    for x in r: print("  " + fmt(x))
    print(f"\n{dt:.0f} ms" if r else "No results")
def one(): print(json.dumps(c.find_one({}, {"_id": 0}), indent=2, default=str))
def borough(): agg([{"$group": {"_id": "$pickup.borough", "trips": {"$sum": 1}, "avg_fare": {"$avg": "$payment.fare"}}}, {"$sort": {"trips": -1}}], lambda x: f"{x['_id']:<16}{x['trips']:>9,}   ${x['avg_fare']:.2f}")
def busy(): agg([{"$group": {"_id": {"zone": "$pickup.zone", "hour": "$pickup.hour"}, "trips": {"$sum": 1}}}, {"$sort": {"trips": -1}}, {"$limit": 5}], lambda x: f"{x['_id']['zone']:<30}{x['_id']['hour']:02d}:00 {x['trips']:>8,}")
def index():
    f = {"pickup.zone_id": 132, "pickup.hour": 17}; print("db.trips.find(" + json.dumps(f) + ")   JFK Airport at 17:00\n")
    for name, h in (("Without the index", {"$natural": 1}), ("With the index", None)):
        q = {"find": "trips", "filter": f}
        if h: q["hint"] = h
        e = db.command("explain", q, verbosity="executionStats")["executionStats"]
        print(f"  {name:<20}{e['totalDocsExamined']:>9,} documents checked   {e['executionTimeMillis']} ms")
def near():
    try: m = float(input("Distance from Times Square in meters [2000]: ") or 2000)
    except ValueError: return print("Type a number")
    agg([{"$geoNear": {"near": {"type": "Point", "coordinates": [-73.9855, 40.7580]}, "distanceField": "m", "maxDistance": m, "key": "pickup.location", "spherical": True}},
         {"$group": {"_id": "$pickup.zone", "meters": {"$first": "$m"}, "trips": {"$sum": 1}}}, {"$sort": {"meters": 1}}, {"$limit": 8}], lambda x: f"{x['_id']:<30}{x['meters']:>6.0f} m {x['trips']:>8,} trips")
def zone():
    z = input("Part of a zone name, for example JFK or Harlem: ").strip()
    if z:
        import re
        agg([{"$match": {"pickup.zone": {"$regex": re.escape(z), "$options": "i"}}}, {"$group": {"_id": "$pickup.zone", "trips": {"$sum": 1}, "avg_fare": {"$avg": "$payment.fare"}, "avg_min": {"$avg": "$duration_min"}}}, {"$sort": {"trips": -1}}, {"$limit": 10}],
            lambda x: f"{x['_id']:<34}{x['trips']:>8,} trips   ${x['avg_fare']:.2f}   {x['avg_min']:.1f} min")
M = {"1": ("Show one trip document", one), "2": ("Aggregation: trips and average fare per borough", borough), "3": ("Aggregation: busiest zones and hours", busy),
     "4": ("Index: documents checked with and without it", index), "5": ("Location search near Times Square", near), "6": ("Search any zone", zone)}
while True:
    if os.environ.get("DEMO") == "1": print()
    else: print(f"\nLIVE MONGODB: {n:,} trip documents\n" + "\n".join(f"  {k}  {v[0]}" for k, v in M.items()) + "\n  q  back to the menu")
    try: x = input("mongo> ").strip().lower()
    except (EOFError, KeyboardInterrupt): print(); break
    if x in ("q", "quit", "exit"): break
    if x not in M: print("Type a number from 1 to 6, or q"); continue
    print()
    try: M[x][1]()
    except Exception as e: print("Error:", str(e)[:300])
