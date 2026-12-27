RideLink Analytics: data

sample_5000_trips_2024-01, 02, 03.csv   first 5,000 trips of each month, to look at in Excel
zones.csv                               zone names with centre longitude and latitude, made by 01_prepare.py

The results in the report use the full data: 9,554,778 trips (161 MB as Parquet, 840 MB as CSV).
It is too large to include here. "./00_get_data.sh" downloads it and makes the CSV files, or use these links:

https://d37ci6vzurychx.cloudfront.net/trip-data/yellow_tripdata_2024-01.parquet
https://d37ci6vzurychx.cloudfront.net/trip-data/yellow_tripdata_2024-02.parquet
https://d37ci6vzurychx.cloudfront.net/trip-data/yellow_tripdata_2024-03.parquet
https://d37ci6vzurychx.cloudfront.net/misc/taxi_zones.zip

Source: https://www.nyc.gov/site/tlc/about/tlc-trip-record-data.page
