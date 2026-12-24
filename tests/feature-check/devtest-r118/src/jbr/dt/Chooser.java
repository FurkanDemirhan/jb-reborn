package jbr.dt;
import android.content.*;
import android.graphics.drawable.Icon;
import android.os.Bundle;
import android.service.chooser.*;
import java.util.*;
public class Chooser extends ChooserTargetService {
  public List<ChooserTarget> onGetChooserTargets(ComponentName c, IntentFilter f) {
    L.i("chooser targets asked"); Bundle b = new Bundle(); b.putString("who", "direct");
    return Collections.singletonList(new ChooserTarget("DT direct friend", Icon.createWithResource(this, android.R.drawable.ic_dialog_email), 1f, new ComponentName(this, Recv.class), b));
  }
}
