"""Step 7. Spatio-temporal demand model in TensorFlow. Same 50 zones, same test hours, same metrics as the MLlib model.
Time:  an LSTM reads the last 24 hours. Space: besides each zone's own demand it sees the demand of nearby zones,
weighted by distance (one graph-convolution step, A @ x)."""
import os
os.environ["TF_CPP_MIN_LOG_LEVEL"] = "3"
import numpy as np, pandas as pd, matplotlib.pyplot as plt
from common import *

s = spark("demand to TensorFlow")
d = s.read.parquet(DEMAND).select("PULocationID", "ts", "y").toPandas()
z = s.read.csv(ZONES, header=True, schema=ZONE_SCHEMA).toPandas().set_index("LocationID"); s.stop()
import tensorflow as tf
tf.keras.utils.set_random_seed(42)

Y = d.pivot(index="ts", columns="PULocationID", values="y").sort_index()
zones, ts = Y.columns, Y.index; Y = Y.values.astype("float32")
first_test = int(np.searchsorted(ts, pd.Timestamp(TEST_START)))
mu, sd = np.log1p(Y[:first_test]).mean(0), np.log1p(Y[:first_test]).std(0) + 1e-6     # scaled with training hours only
X = (np.log1p(Y) - mu) / sd

# distance matrix (km) -> row-normalised weights, without the zone itself
la, lo = z.loc[zones, "lat"].values, z.loc[zones, "lon"].values
km = np.hypot((la[:, None] - la) * 111, (lo[:, None] - lo) * 84)
A = np.exp(-(km / 1.5) ** 2); np.fill_diagonal(A, 0); A = A / (A.sum(1, keepdims=True) + 1e-9)
XA = X @ A.T.astype("float32")

h, dow = ts.hour.values, ts.dayofweek.values
cal = np.stack([np.sin(2*np.pi*h/24), np.cos(2*np.pi*h/24), np.sin(2*np.pi*dow/7), np.cos(2*np.pi*dow/7), dow >= 5], 1).astype("float32")
i = np.arange(168, len(ts))
seq = np.stack([np.concatenate([X[k-24:k], XA[k-24:k]], 1) for k in i]).astype("float32")      # (hours, 24, 100)
extra = np.concatenate([X[i-24], X[i-168], cal[i]], 1).astype("float32")                       # yesterday, last week, calendar
last = X[i-1]; target = X[i]
cut = first_test - 168; val = cut - 7 * 24                                                     # last training week = validation

a = tf.keras.Input((24, seq.shape[2])); b = tf.keras.Input((extra.shape[1],)); l = tf.keras.Input((last.shape[1],))
x = tf.keras.layers.Concatenate()([tf.keras.layers.LSTM(96)(a), b, l]); x = tf.keras.layers.Dropout(.2)(x)
x = tf.keras.layers.Dense(128, activation="relu")(x)
net = tf.keras.Model([a, b, l], tf.keras.layers.Add()([tf.keras.layers.Dense(len(zones))(x), l]))   # learn the change from the last hour
net.compile(tf.keras.optimizers.Adam(1e-3), "mse"); net.summary()
stop = tf.keras.callbacks.EarlyStopping(patience=12, restore_best_weights=True); t = {}
part = lambda m, n: [seq[m:n], extra[m:n], last[m:n]]
with timer("lstm_train_s", t): hist = net.fit(part(0, val), target[:val], validation_data=(part(val, cut), target[val:cut]), epochs=150, batch_size=64, callbacks=[stop], verbose=2)
P = np.clip(np.expm1(net.predict(part(cut, None), verbose=0) * sd + mu), 0, None); T = Y[first_test:]


def score(p, y):
    return dict(rmse=round(float(np.sqrt(((p-y)**2).mean())), 3), mae=round(float(abs(p-y).mean()), 3), r2=round(float(1-((p-y)**2).sum()/((y-y.mean())**2).sum()), 3))


res = score(P, T); print("LSTM", res)
save("deep", demand=res, epochs=len(hist.history["loss"]), params=int(net.count_params()), zones=len(zones), **t)

g = pd.read_csv(f"{RESULTS}/demand_gbt.csv", parse_dates=["ts"]).pivot(index="ts", columns="PULocationID", values="prediction")[zones]
assert len(g) == len(T)
b = int(Y.sum(0).argmax()); k = 24 * 7
fig, ax = plt.subplots(figsize=(9, 3)); ax.plot(ts[first_test:][:k], T[:k, b], color="black", lw=1.6, label="Actual")
ax.plot(ts[first_test:][:k], g.values[:k, b], color="#eb6834", lw=1.2, label="MLlib GBT"); ax.plot(ts[first_test:][:k], P[:k, b], color="#2a78d6", lw=1.2, label="TensorFlow LSTM")
ax.set_ylabel("Trips per hour"); ax.legend(frameon=False, ncol=3, loc="upper left", bbox_to_anchor=(0, -.15)); ax.spines[["top", "right"]].set_visible(False)
ax.set_title(f"First test week, busiest zone: {z.loc[zones[b], 'Zone']}", loc="left"); chart(fig, "07_forecast.png")
fig, ax = plt.subplots(figsize=(5, 2.8)); ax.plot(hist.history["loss"], label="Training"); ax.plot(hist.history["val_loss"], label="Validation"); ax.set(xlabel="Epoch", ylabel="MSE (scaled)"); ax.legend(frameon=False); chart(fig, "07_training.png")
