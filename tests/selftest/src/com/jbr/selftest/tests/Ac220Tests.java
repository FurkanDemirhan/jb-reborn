package com.jbr.selftest.tests;

import android.app.Notification;
import android.app.NotificationChannel;
import android.os.Bundle;
import android.os.Message;
import android.os.Parcel;
import android.os.Process;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertTrue;

/** jbr [AC220]: the listener's side of the notification protocol and the subtitle parser. */
public class Ac220Tests {
    static final class Listener extends NotificationListenerService {
        final List<String> log = new ArrayList<String>();

        @Override
        public void onNotificationRemoved(StatusBarNotification n, RankingMap map, int reason) {
            log.add("removed " + reason);
        }
    }

    private static void send(Listener l, int what, int arg, StatusBarNotification n, NotificationChannel channel,
            boolean filtered) throws Exception {
        Message m = Message.obtain(null, what, arg, 0);
        Bundle b = new Bundle();
        b.putParcelable("n", n);
        if (channel != null) b.putParcelable("channel", channel);
        b.putBoolean("filtered", filtered);
        m.setData(b);
        Method handle = NotificationListenerService.class.getDeclaredMethod("jbrHandle", Message.class);
        handle.setAccessible(true);
        handle.invoke(l, m);
    }

    public void testListenerKeepsChannelFilterAndSnoozed() throws Exception {
        Listener l = new Listener();
        StatusBarNotification n = new StatusBarNotification("a.b", "a.b", 1, null, 10000, 1, 0, new Notification(),
                Process.myUserHandle(), 5);
        send(l, NotificationListenerService.JBR_POSTED, 0, n, new NotificationChannel("chat", "Chats", 4), true);
        NotificationListenerService.Ranking ranking = new NotificationListenerService.Ranking();
        Parcel p = Parcel.obtain();
        l.getCurrentRanking().writeToParcel(p, 0);
        p.setDataPosition(0);
        assertTrue("ranking", NotificationListenerService.RankingMap.CREATOR.createFromParcel(p).getRanking(n.getKey(), ranking));
        p.recycle();
        assertEquals("Chats", String.valueOf(ranking.getChannel().getName()));
        assertFalse("filtered", ranking.matchesInterruptionFilter());

        send(l, NotificationListenerService.JBR_REMOVED, NotificationListenerService.REASON_SNOOZED, n, null, false);
        assertEquals("removed 18", l.log.get(0));
        assertEquals(1, l.getSnoozedNotifications().length);
        send(l, NotificationListenerService.JBR_POSTED, 0, n, null, false);
        assertEquals(0, l.getSnoozedNotifications().length);
    }

    public void testSubtitleParser() throws Exception {
        Method parse = Class.forName("android.widget.JbrSubtitles").getDeclaredMethod("parse", String.class);
        parse.setAccessible(true);
        Object track = parse.invoke(null, "WEBVTT\n\n00:01.000 --> 00:02.500 line:0\n<i>one &amp; two</i>\nmore\n\n"
                + "2\r\n00:00:03,000 --> 00:00:04,000\r\nsrt\r\n\r\nbad --> 00:05.000\nx\n");
        Field times = track.getClass().getDeclaredField("times");
        Field texts = track.getClass().getDeclaredField("texts");
        times.setAccessible(true);
        texts.setAccessible(true);
        List<?> t = (List<?>) times.get(track);
        assertEquals(2, t.size());
        assertEquals(1000L, ((long[]) t.get(0))[0]);
        assertEquals(2500L, ((long[]) t.get(0))[1]);
        assertEquals("one & two\nmore", (String) ((List<?>) texts.get(track)).get(0));
        assertEquals(3000L, ((long[]) t.get(1))[0]);
    }
}
