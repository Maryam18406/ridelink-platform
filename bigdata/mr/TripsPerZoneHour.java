import java.io.IOException;
import org.apache.hadoop.conf.*;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.*;
import org.apache.hadoop.mapreduce.*;
import org.apache.hadoop.mapreduce.lib.input.FileInputFormat;
import org.apache.hadoop.mapreduce.lib.output.FileOutputFormat;
import org.apache.hadoop.util.*;

/** Counts trips per (pickup zone, hour of day). */
public class TripsPerZoneHour extends Configured implements Tool {

  /** (byte offset, CSV line) -> ("zone,hour", 1) */
  public static class TripMapper extends Mapper<LongWritable, Text, Text, IntWritable> {
    private static final IntWritable ONE = new IntWritable(1);
    private final Text key = new Text();

    @Override
    protected void map(LongWritable offset, Text line, Context ctx) throws IOException, InterruptedException {
      String[] f = line.toString().split(",", -1);
      if (f.length < 19 || f[0].contains("VendorID")) return;   // header or broken line
      key.set(f[7] + "," + f[1].substring(11, 13));               // PULocationID, hour of pickup
      ctx.write(key, ONE);
    }
  }

  /** ("zone,hour", [1,1,...]) -> ("zone,hour", total). Also used as the combiner. */
  public static class SumReducer extends Reducer<Text, IntWritable, Text, IntWritable> {
    @Override
    protected void reduce(Text key, Iterable<IntWritable> ones, Context ctx) throws IOException, InterruptedException {
      int sum = 0;
      for (IntWritable v : ones) sum += v.get();
      ctx.write(key, new IntWritable(sum));
    }
  }

  @Override
  public int run(String[] args) throws Exception {
    Job job = Job.getInstance(getConf(), "Trips per zone and hour");
    job.setJarByClass(TripsPerZoneHour.class);
    job.setMapperClass(TripMapper.class);
    job.setCombinerClass(SumReducer.class);
    job.setReducerClass(SumReducer.class);
    job.setOutputKeyClass(Text.class);
    job.setOutputValueClass(IntWritable.class);
    FileInputFormat.addInputPath(job, new Path(args[0]));
    Path out = new Path(args[1]);
    out.getFileSystem(getConf()).delete(out, true);
    FileOutputFormat.setOutputPath(job, out);
    return job.waitForCompletion(true) ? 0 : 1;
  }

  public static void main(String[] args) throws Exception {
    System.exit(ToolRunner.run(new Configuration(), new TripsPerZoneHour(), args));
  }
}
