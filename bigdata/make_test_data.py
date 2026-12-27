"""OPTIONAL: small SYNTHETIC data set with the TLC schema, only to check that the code runs.
Do not report numbers from it. 00_get_data.sh replaces it with the real data."""
import os, sys
import numpy as np, pandas as pd, shapefile
from pyproj import Transformer
from common import DATA
if os.path.exists(f"{DATA}/raw/taxi_zones.zip") and not os.path.exists(f"{DATA}/SYNTHETIC"):
    sys.exit("Real data found in data/raw, not overwriting it.")
os.makedirs(f"{DATA}/raw", exist_ok=True); open(f"{DATA}/SYNTHETIC", "w").write("synthetic test data\n")
rng = np.random.default_rng(7); N = 263
lon = -73.98 + rng.normal(0, .05, N); lat = 40.74 + rng.normal(0, .05, N)
lon[0], lat[0] = -73.985, 40.758
to_ft = Transformer.from_crs(4326, 2263, always_xy=True)
with shapefile.Writer(f"{DATA}/raw/taxi_zones", shapeType=5) as w:
    w.field("LocationID", "N"); w.field("zone", "C"); w.field("borough", "C")
    for i in range(N):
        x, y = to_ft.transform(lon[i], lat[i]); d = 800
        w.poly([[[x-d, y-d], [x-d, y+d], [x+d, y+d], [x+d, y-d], [x-d, y-d]]])
        w.record(i + 1, f"Test zone {i+1}", ["Manhattan", "Queens", "Brooklyn", "Bronx"][i % 4])
import zipfile
with zipfile.ZipFile(f"{DATA}/raw/taxi_zones.zip", "w") as z:
    for e in ("shp", "shx", "dbf"):
        z.write(f"{DATA}/raw/taxi_zones.{e}", f"taxi_zones.{e}"); os.remove(f"{DATA}/raw/taxi_zones.{e}")

hours = pd.date_range("2024-01-01", "2024-04-01", freq="h", inclusive="left")
h, wk = hours.hour.values[:, None], (hours.dayofweek.values >= 5)[:, None]
base = 1500 * rng.pareto(1.3, N) + 5; base = base / base.sum() * 700
phase = rng.uniform(-2, 2, N)
prof = 1 + .8 * np.sin((h - 12 + phase) / 24 * 2 * np.pi) + .35 * (h == 18)
ar = np.zeros((len(hours), 1)); e = rng.normal(0, .08, len(hours))
for t in range(1, len(hours)): ar[t] = .85 * ar[t-1] + e[t]
cnt = rng.poisson(np.clip(base * prof * np.where(wk, .8, 1.05) * np.exp(ar), .001, None))
ti, zi = np.nonzero(cnt); rep = cnt[ti, zi]; ti, zi = np.repeat(ti, rep), np.repeat(zi, rep); n = len(ti)
do = rng.choice(N, n, p=base / base.sum())
km = np.hypot((lon[zi]-lon[do]) * 84, (lat[zi]-lat[do]) * 111)
dist = np.maximum(.4, km * .621 * 1.3 * rng.normal(1, .1, n) + .4)
hr = hours.hour.values[ti]; speed = np.where((hr > 7) & (hr < 20), 9, 15) * rng.normal(1, .15, n).clip(.5)
dur = dist / speed * 60 + rng.exponential(2, n)
pu = hours.values[ti] + (rng.integers(0, 3600, n) * 1_000_000_000).astype("timedelta64[ns]")
fare = (3 + 2.6 * dist + .45 * dur).round(2)
bad = rng.random(n); fare[bad < .01] *= -1; dist[(bad > .01) & (bad < .02)] = 0
card = rng.random(n) < .8; tip = np.where(card, (fare.clip(0) * .2).round(2), 0)
pc = rng.integers(1, 5, n).astype(float); pc[rng.random(n) < .05] = np.nan
df = pd.DataFrame(dict(VendorID=rng.integers(1, 3, n), tpep_pickup_datetime=pu,
    tpep_dropoff_datetime=pu + (dur * 60).astype(int).astype("timedelta64[s]"), passenger_count=pc,
    trip_distance=dist.round(2), RatecodeID=1.0, store_and_fwd_flag="N", PULocationID=zi+1, DOLocationID=do+1,
    payment_type=np.where(card, 1, 2), fare_amount=fare, extra=1.0, mta_tax=.5, tip_amount=tip, tolls_amount=0.0,
    improvement_surcharge=1.0, total_amount=(fare+tip+2.5).round(2), congestion_surcharge=2.5, Airport_fee=0.0))
for m in (1, 2, 3):
    df[df.tpep_pickup_datetime.dt.month == m].astype({"tpep_pickup_datetime": "datetime64[us]",
        "tpep_dropoff_datetime": "datetime64[us]"}).to_parquet(f"{DATA}/raw/yellow_tripdata_2024-{m:02d}.parquet", index=False)
print(f"{n:,} synthetic trips written")
