"""Shared settings and helpers used by every step."""
import json, os, time
from contextlib import contextmanager
import matplotlib
matplotlib.use("Agg")

ROOT = os.path.dirname(os.path.abspath(__file__))
DATA = os.path.join(ROOT, "data")          # local files
RESULTS = os.path.join(ROOT, "results")    # metrics.json and the charts
os.makedirs(RESULTS, exist_ok=True)

# Where Spark reads and writes. HDFS: export RIDELINK_BASE=/user/$USER/ridelink
BASE = os.environ.get("RIDELINK_BASE") or "file://" + DATA
RAW_CSV, ZONES = BASE + "/trips_csv", BASE + "/zones.csv"
CLEAN_CSV, CLEAN_PQ = BASE + "/clean_csv", BASE + "/clean_parquet"
DEMAND = BASE + "/demand_features"

START, END = "2024-01-01", "2024-04-01"    # study period (END is exclusive)
TEST_START = "2024-03-18"                  # last 14 days are kept for testing

COLUMNS = ["VendorID", "tpep_pickup_datetime", "tpep_dropoff_datetime", "passenger_count",
           "trip_distance", "RatecodeID", "store_and_fwd_flag", "PULocationID", "DOLocationID",
           "payment_type", "fare_amount", "extra", "mta_tax", "tip_amount", "tolls_amount",
           "improvement_surcharge", "total_amount", "congestion_surcharge", "Airport_fee"]
RAW_SCHEMA = """VendorID INT, tpep_pickup_datetime TIMESTAMP, tpep_dropoff_datetime TIMESTAMP,
  passenger_count INT, trip_distance DOUBLE, RatecodeID INT, store_and_fwd_flag STRING,
  PULocationID INT, DOLocationID INT, payment_type INT, fare_amount DOUBLE, extra DOUBLE,
  mta_tax DOUBLE, tip_amount DOUBLE, tolls_amount DOUBLE, improvement_surcharge DOUBLE,
  total_amount DOUBLE, congestion_surcharge DOUBLE, Airport_fee DOUBLE"""
ZONE_SCHEMA = "LocationID INT, Borough STRING, Zone STRING, lon DOUBLE, lat DOUBLE"


def is_test_data():
    return os.path.exists(os.path.join(DATA, "SYNTHETIC"))


def spark(name):
    from pyspark.sql import SparkSession
    s = (SparkSession.builder.appName(name)
         .config("spark.sql.session.timeZone", "UTC")   # no daylight-saving jumps
         .config("spark.sql.shuffle.partitions", "16").getOrCreate())
    s.sparkContext.setLogLevel("ERROR")
    return s


def size_mb(s, path):
    """Size of a file or folder, on HDFS or on the local disk."""
    p = s._jvm.org.apache.hadoop.fs.Path(path)
    fs = p.getFileSystem(s._jsc.hadoopConfiguration())
    return round(fs.getContentSummary(p).getLength() / 1048576, 1)


def save(section, **values):
    """Merge values into results/metrics.json. The report is built from this file."""
    f = os.path.join(RESULTS, "metrics.json")
    m = json.load(open(f)) if os.path.exists(f) else {}
    m.setdefault(section, {}).update(values)
    m["test_data"] = is_test_data()
    json.dump(m, open(f, "w"), indent=1, default=float)


@contextmanager
def timer(label, out=None):
    t = time.perf_counter()
    yield
    dt = round(time.perf_counter() - t, 2)
    print(f"[time] {label}: {dt}s")
    if out is not None:
        out[label] = dt


def chart(fig, name):
    if is_test_data():
        fig.text(.995, .005, "TEST DATA", ha="right", color="crimson", fontsize=8)
    fig.savefig(os.path.join(RESULTS, name), dpi=140, bbox_inches="tight")
    print("chart:", name)
