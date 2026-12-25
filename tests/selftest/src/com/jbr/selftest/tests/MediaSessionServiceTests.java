package com.jbr.selftest.tests;

import android.content.Context;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSession;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Parcel;

import com.jbr.selftest.JbrCheck;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertNotNull;
import static com.jbr.selftest.JbrCheck.assertTrue;

/**
 * jbr [AC208]: the session service (list, listener, commands). One process only: the cross-process path is checked with the
 * demo apps (stage-sFEA3-tests/demo). Needs an app Context whose package owns the test's uid; otherwise it is skipped.
 */
public class MediaSessionServiceTests {

    private static Context context() throws Exception {
        Object app = Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null);
        if (app == null) JbrCheck.skip("no app context");
        return (Context) app;
    }

    public void testListedOnlyWhileActive() throws Exception {
        Context c = context();
        MediaSessionManager m = (MediaSessionManager) c.getSystemService("media_session");
        final HandlerThread t = new HandlerThread("media-test");
        t.start();
        final CountDownLatch changed = new CountDownLatch(1);
        final CountDownLatch played = new CountDownLatch(1);
        MediaSessionManager.OnActiveSessionsChangedListener l = controllers -> changed.countDown();
        m.addOnActiveSessionsChangedListener(l, null, new Handler(t.getLooper()));
        MediaSession s = new MediaSession(c, "jbr-test");
        try {
            s.setCallback(new MediaSession.Callback() {
                @Override public void onPlay() { played.countDown(); }
            }, new Handler(t.getLooper()));
            assertTrue("not listed while inactive", find(m, s) == null);
            s.setMetadata(new MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE, "t").build());
            s.setActive(true);
            MediaController ctl = find(m, s);
            assertNotNull("listed", ctl);
            assertEquals("package", c.getPackageName(), ctl.getPackageName());
            assertEquals("title", "t", ctl.getMetadata().getString(MediaMetadata.METADATA_KEY_TITLE));
            assertTrue("listener", changed.await(3, TimeUnit.SECONDS));
            ctl.getTransportControls().play();
            assertTrue("play reached the session", played.await(3, TimeUnit.SECONDS));
            s.setActive(false);
            assertTrue("removed", find(m, s) == null);
        } finally {
            m.removeOnActiveSessionsChangedListener(l);
            s.release();
            t.quit();
        }
    }

    public void testTokenSurvivesParcel() throws Exception {
        MediaSession s = new MediaSession(context(), "jbr-token");
        Parcel p = Parcel.obtain();
        try {
            s.setPlaybackState(new PlaybackState.Builder().setState(PlaybackState.STATE_PAUSED, 5, 1f).build());
            p.writeParcelable(s.getSessionToken(), 0);
            p.setDataPosition(0);
            MediaSession.Token token = p.readParcelable(MediaSession.class.getClassLoader());
            assertEquals("same token", s.getSessionToken(), token);
            assertEquals("position", 5L, new MediaController(context(), token).getPlaybackState().getPosition());
        } finally {
            p.recycle();
            s.release();
        }
    }

    private static MediaController find(MediaSessionManager m, MediaSession s) {
        for (MediaController c : m.getActiveSessions(null)) {
            if (c.getSessionToken().equals(s.getSessionToken())) return c;
        }
        return null;
    }
}
