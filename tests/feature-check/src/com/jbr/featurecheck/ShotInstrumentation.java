package com.jbr.featurecheck;

import android.app.Activity;
import android.app.Instrumentation;
import android.graphics.Bitmap;
import android.os.Bundle;

public class ShotInstrumentation extends Instrumentation {
    @Override
    public void onCreate(Bundle args) {
        super.onCreate(args);
        start();
    }

    @Override
    public void onStart() {
        Bundle result = new Bundle();
        try {
            Bitmap shot = getUiAutomation().takeScreenshot();
            result.putString("shot", shot == null ? "null" : shot.getWidth() + "x" + shot.getHeight());
            result.putString("root", String.valueOf(getUiAutomation().getRootInActiveWindow() != null));
        } catch (Throwable t) {
            result.putString("failed", t.toString());
        }
        finish(Activity.RESULT_OK, result);
    }
}
