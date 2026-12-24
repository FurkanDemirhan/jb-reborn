/*
 * Copyright (C) 2014 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package android.media.projection;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.hardware.display.DisplayManagerGlobal;
import android.os.IBinder;

/**
 * jbr [compat API 21]: screen capture. The app starts the consent dialog with startActivityForResult() and turns a
 * RESULT_OK answer into a MediaProjection. Every session asks the user again.
 * @hide
 */
public final class MediaProjectionManager {
    /** @hide */
    public static final String JBR_EXTRA_PROJECTION = "android.media.projection.extra.EXTRA_MEDIA_PROJECTION";

    public Intent createScreenCaptureIntent() {
        return new Intent().setComponent(new ComponentName("com.android.systemui",
                "com.android.systemui.media.MediaProjectionPermissionActivity"));
    }

    public MediaProjection getMediaProjection(int resultCode, Intent resultData) {
        if (resultCode != Activity.RESULT_OK || resultData == null) {
            return null;
        }
        IBinder token = resultData.getIBinderExtra(JBR_EXTRA_PROJECTION);
        DisplayManagerGlobal global = DisplayManagerGlobal.getInstance();
        if (token == null || global == null) {
            return null;
        }
        MediaProjection projection = new MediaProjection(global, token);
        return projection.start() ? projection : null;
    }
}
