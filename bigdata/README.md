# RideLink Analytics: how to run it

**On the Mac:** open this folder in VS Code, then Terminal > Run Build Task runs everything, and Terminal > Run Task runs one step. Settings are in `mac_env.sh`. The rest of this page is for Ubuntu/WSL.

Works in the Ubuntu/WSL setup from the labs (Hadoop, Spark 3.5.3, MongoDB). Do one step, check the result, then go on.

## Step 0. Setup
```bash
cd ~/BigData/workspace/ridelink
python3 -m venv .venv && source .venv/bin/activate      # if it fails: sudo apt install python3-venv
pip install -r requirements.txt
```
Check: `python3 -c "import pyspark, tensorflow; print(pyspark.__version__)"` prints 3.5.3.
Activate the venv again in every new terminal.

## Step 1. Data and HDFS
```bash
./00_get_data.sh                  # downloads the official NYC TLC files, makes the CSV files and zones.csv
hdfs namenode                     # terminal 2, keep open
hdfs datanode                     # terminal 3, keep open
export RIDELINK_BASE=/user/$USER/ridelink
./01_load_hdfs.sh
```
Check: the last lines say the filesystem is HEALTHY. Only format the NameNode if it was never set up, because formatting erases HDFS.
Without HDFS: skip the last four lines and the scripts read the local `data` folder.

## Steps 2 to 8
Start MongoDB in another terminal: `mongod --dbpath $MONGODB_HOME/data`. Then run everything with `./run_all.sh`, or go one at a time:

| Step | Command | Look at |
|---|---|---|
| 2 MapReduce vs RDD | `python3 02_compare.py` | "identical results", `02_mr_vs_rdd.png` |
| 3 Clean and explore | `spark-submit --master local[*] --driver-memory 4g 03_clean_explore.py` | rows kept, tests, `03_*.png` |
| 4 SQL and Parquet | same, `04_sql_parquet.py` | sizes, query times, PushedFilters in the plan |
| 5 MongoDB | same, `05_mongo.py` | queries, index before/after, geo results |
| 6 MLlib | same, `06_mllib.py` | RMSE, MAE, R2 |
| 7 TensorFlow | same, `07_deep.py` | LSTM score, `07_forecast.png` |
| 8 Report | `python3 08_report.py` | `report.docx` |

Results and charts go to `results/`. The report takes every number from `results/metrics.json`, so rerun step 8 after any change.
Low memory? `DRIVER_MEM=2g ./run_all.sh`. Fewer months? Delete a file in `data/trips_csv` only if you also change END and TEST_START in `common.py`.

`make_test_data.py` makes a small synthetic data set for a quick code check. A report built from it is marked TEST DATA.

## Step 9. RideLink export (seed data)
The Software Engineering project exports its six tables as CSV and JSON in `database/exports`. This step loads them into the pipeline:
```bash
spark-submit --master local[*] 09_ridelink_seed.py
```
It checks that the CSV and JSON files match and that every key is valid, joins the tables into one row per trip, saves them as Parquet, and runs the zone and hour count and the fare query on them.
Names, phone numbers and emails are left out. The output goes to `results/09_ridelink_seed.json`, and the taxi results do not change.
Check: the revenue is 540.0 and the average rating is 4.5, the same as on the RideLink dashboard.

## Team
| Member | Work | Explains in the presentation |
|---|---|---|
| Ibrahim Mohamed | Big Data pipeline, analysis, models and report | Machine learning and conclusion |
| Maryam Abd Elhady | RideLink database, and the CSV and JSON exports used as seed data | Data, storage and MongoDB |
| Lojayne Tarek | CI pipeline that tests the shared repository | MapReduce, cleaning and Spark SQL |
