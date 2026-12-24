package jbr.dt;
import android.app.job.*;
import android.net.Uri;
public class Jobs extends JobService {
  public boolean onStartJob(JobParameters p) { Uri[] u = p.getTriggeredContentUris(); L.i("job ran id=" + p.getJobId() + " uris=" + (u == null ? null : java.util.Arrays.toString(u))); return false; }
  public boolean onStopJob(JobParameters p) { return false; }
}
