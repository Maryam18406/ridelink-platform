# Settings for this Mac. Read by mac_step.sh; changes nothing outside this project.
export HADOOP_HOME="$HOME/BigData/hadoop-3.4.0" HADOOP_CONF_DIR="$HOME/BigData/hadoop-3.4.0/etc/hadoop"
for v in 17 11 1.8; do                       # Spark 3.5 supports Java 17, 11 and 8
  J=$(/usr/libexec/java_home -F -v $v 2>/dev/null) && case "$("$J/bin/java" -version 2>&1)" in *"\"$v"*) export JAVA_HOME="$J"; break;; esac
done
if [ -z "$JAVA_HOME" ]; then for v in 17 11; do for d in /opt/homebrew/opt/openjdk@$v; do [ -x $d/bin/javac ] && [ -z "$JAVA_HOME" ] && export JAVA_HOME=$d; done; done; fi
export PATH="$PWD/.venv/bin:$PWD/tools/mongodb/bin:$JAVA_HOME/bin:$HADOOP_HOME/bin:$PATH"
unset SPARK_HOME PYTHONPATH                  # use the PySpark 3.5.3 inside .venv
export PYSPARK_PYTHON="$PWD/.venv/bin/python" PYSPARK_DRIVER_PYTHON="$PWD/.venv/bin/python"
export SPARK_LOCAL_IP=127.0.0.1 OBJC_DISABLE_INITIALIZE_FORK_SAFETY=YES HADOOP_CLIENT_OPTS="-Xmx2g"
export RIDELINK_BASE="/user/$USER/ridelink"
[ "$(sysctl -n hw.memsize)" -ge 15000000000 ] && export DRIVER_MEM=5g || export DRIVER_MEM=3g
export TZ=UTC                                # same clock in Spark, Python and MongoDB
