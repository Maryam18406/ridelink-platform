"""Step 1a. TLC Parquet -> CSV (the raw format we ingest), and zone shapes -> zones.csv with lon/lat."""
import csv, glob, os
import pyarrow as pa, pyarrow.parquet as pq, pyarrow.csv as pc
import shapefile                       # pyshp
from pyproj import Transformer
from common import DATA, COLUMNS, save

INTS = {"VendorID", "passenger_count", "RatecodeID", "PULocationID", "DOLocationID", "payment_type"}
os.makedirs(f"{DATA}/trips_csv", exist_ok=True)
rows = 0
for f in sorted(glob.glob(f"{DATA}/raw/yellow_tripdata_*.parquet")):
    src = pq.ParquetFile(f)
    real = {n.lower(): n for n in src.schema_arrow.names}   # e.g. airport_fee / Airport_fee
    out = f"{DATA}/trips_csv/{os.path.basename(f)[:-8]}.csv"
    schema = pa.schema([(c, pa.timestamp("s") if "datetime" in c else pa.int64() if c in INTS
                         else pa.string() if c == "store_and_fwd_flag" else pa.float64()) for c in COLUMNS])
    with pc.CSVWriter(out, schema, write_options=pc.WriteOptions(quoting_style="none")) as w:
        for b in src.iter_batches(500_000, columns=[real[c.lower()] for c in COLUMNS]):
            t = pa.Table.from_batches([b])
            t = t.select([real[c.lower()] for c in COLUMNS]).rename_columns(COLUMNS)
            w.write_table(t.cast(schema, safe=False)); rows += t.num_rows
    print(f"{out}: {os.path.getsize(out)/1048576:.0f} MB")


def centroid(shape):
    """Area-weighted centroid of all rings (shoelace formula)."""
    pts, parts = shape.points, list(shape.parts) + [len(shape.points)]
    A = X = Y = 0
    for a, b in zip(parts, parts[1:]):
        ring = pts[a:b]
        for (x0, y0), (x1, y1) in zip(ring, ring[1:] + ring[:1]):
            k = x0 * y1 - x1 * y0
            A += k; X += (x0 + x1) * k; Y += (y0 + y1) * k
    return X / (3 * A), Y / (3 * A)


to_wgs = Transformer.from_crs(2263, 4326, always_xy=True)   # NY State Plane (feet) -> lon/lat
sf_path = f"{DATA}/raw/taxi_zones.zip"
seen = set()
with open(f"{DATA}/zones.csv", "w", newline="") as fh:
    w = csv.writer(fh); w.writerow(["LocationID", "Borough", "Zone", "lon", "lat"])
    for r in shapefile.Reader(sf_path).iterShapeRecords():
        d = r.record.as_dict()
        if d["LocationID"] in seen:      # the TLC file repeats a couple of IDs
            continue
        seen.add(d["LocationID"])
        lon, lat = to_wgs.transform(*centroid(r.shape))
        w.writerow([d["LocationID"], d["borough"], d["zone"], round(lon, 6), round(lat, 6)])
csv_mb = sum(os.path.getsize(p) for p in glob.glob(f"{DATA}/trips_csv/*.csv")) / 1048576
save("data", raw_rows=rows, raw_csv_mb=round(csv_mb, 1), zones=len(seen))
print(f"{rows:,} trips, {csv_mb:.0f} MB of CSV, {len(seen)} zones")
