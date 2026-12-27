#!/usr/bin/env bash
# Download the official NYC TLC files (~150 MB) and prepare them.
set -e
cd "$(dirname "$0")"; mkdir -p data/raw
B=https://d37ci6vzurychx.cloudfront.net
rm -f data/SYNTHETIC data/raw/*
for m in 01 02 03; do wget -O data/raw/yellow_tripdata_2024-$m.parquet $B/trip-data/yellow_tripdata_2024-$m.parquet; done
wget -O data/raw/taxi_zones.zip $B/misc/taxi_zones.zip
python3 01_prepare.py
