package jbr.dt;
import android.accessibilityservice.*;
import android.app.*;
import android.app.job.*;
import android.content.*;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.*;
import android.service.chooser.*;
import android.service.notification.*;
import android.service.quicksettings.*;
import android.util.Log;
import android.view.*;
import android.view.accessibility.*;
import java.util.*;

final class L { static void i(String s) { Log.i("JbrDT", s); }
    static void e(String s, Throwable t) { Log.i("JbrDT", s + " THREW " + t); Log.e("JbrDTx", s, t); } }
