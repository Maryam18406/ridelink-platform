# RideLink Analytics — live demo

These optional macOS tools complement the original Big Data pipeline. See README.md for installation, dataset download and the analysis steps.

## Setup and launch

Use the Hadoop, Java and Python environment described in the main README. The Mac launcher uses mac_env.sh (check that the Hadoop installation path matches your machine). Full TLC data, prepared Spark tables and a populated MongoDB collection are needed for the live SQL and MongoDB tools. The forecast tool reads the saved predictions and zone CSV; it does not retrain the model.

From the bigdata directory:

```bash
chmod +x mac_step.sh "Start Big Data Demo.command" "RideLink Demo.command"
bash mac_step.sh 0
bash mac_step.sh 1
# Run steps 2 through 7 as needed using mac_step.sh.
bash mac_step.sh 9
./"Start Big Data Demo.command"
```

The start script starts the local servers and checks the full-data outputs. The guided demo uses the original saved results for steps that are not run live. The menu also supports direct SQL, MongoDB queries, HDFS inspection and charts. The setup expects the full January–March 2024 data, not just the three small samples in the repository. Stop the demo services using menu option s.

## Added evidence

- `results/demand_gbt.csv`: 16,800 saved hourly predictions for 50 zones, March 18–31, 2024. Mean absolute error: approximately 13.8 trips.
- `results/live_check_sql.log`, `results/live_check_mongo.log`, `results/live_check_forecast.log`: saved output from live demo checks. Timing can vary between runs.
- `results/step9.log`: seed export check; local machine paths have been redacted. The CSV and JSON exports matched, with revenue 540 and average rating 4.5.

The new evidence supplements the original report and metrics; it does not replace the recorded experimental timings in that report. The saved results are from earlier actual runs, not new runs on this machine.
