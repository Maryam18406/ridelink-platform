"""Looks up the saved GBT demand predictions for the 14 test days (step 6). It does not train a model."""
import os
import pandas as pd
from common import DATA, RESULTS
p = pd.read_csv(os.path.join(RESULTS, "demand_gbt.csv"), parse_dates=["ts"]).merge(pd.read_csv(os.path.join(DATA, "zones.csv")).rename(columns={"LocationID": "PULocationID"}), on="PULocationID")
print(f"\nDEMAND PREDICTIONS for {p.PULocationID.nunique()} zones, {p.ts.min():%d %B} to {p.ts.max():%d %B %Y} (test data the model did not see)")
print(f"Average error over all zones and hours: {(p.y - p.prediction).abs().mean():.1f} trips")
while True:
    try: z = input("\nPart of a zone name, for example Midtown or JFK (q = menu): ").strip()
    except (EOFError, KeyboardInterrupt): print(); break
    if z.lower() in ("q", "quit", "exit"): break
    m = p[p.Zone.str.contains(z, case=False, regex=False)]
    if not z or m.empty: print("Not one of the 50 busiest zones. Try Midtown, JFK, Penn or Upper East."); continue
    names = sorted(m.Zone.unique()); name = names[0]
    if len(names) > 1:
        for i, n in enumerate(names, 1): print(f"  {i}  {n}")
        try: name = names[int(input("Which one? ")) - 1]
        except (ValueError, IndexError, EOFError): print("Type one of the numbers"); continue
    d = m[m.Zone == name]
    try: day = input("Day in March 2024, from 18 to 31 [21]: ").strip() or "21"
    except EOFError: break
    d = d[d.ts.dt.day.astype(str) == day.lstrip("0")]
    if d.empty: print("Type a day from 18 to 31"); continue
    print(f"\n{name}, {d.ts.iloc[0]:%A %d %B}\n  Hour   Predicted   Real")
    for r in d.sort_values("ts").itertuples(): print(f"  {r.ts:%H:%M}  {r.prediction:9.0f} {r.y:6.0f}  {'#' * int(r.y // 12)}")
    print(f"  Average error this day: {(d.y - d.prediction).abs().mean():.1f} trips")
