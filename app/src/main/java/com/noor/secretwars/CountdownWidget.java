package com.noor.secretwars;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.util.Log;
import android.widget.RemoteViews;

import java.util.Calendar;

public class CountdownWidget extends AppWidgetProvider {

    static final String ACTION_TICK = "com.noor.secretwars.TICK";

    static final Class<?>[] PROVIDERS = {
            WidgetA.class, WidgetB.class, WidgetC.class, WidgetD.class};
    static final int[] LAYOUTS = {
            R.layout.widget_a, R.layout.widget_b, R.layout.widget_c, R.layout.widget_d};
    static final boolean[] CHRONO = {false, true, true, true};

    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        refreshAll(c);
    }

    @Override
    public void onReceive(Context c, Intent i) {
        super.onReceive(c, i);
        String a = i.getAction();
        if (ACTION_TICK.equals(a)
                || Intent.ACTION_TIME_CHANGED.equals(a)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(a)) {
            refreshAll(c);
        }
    }

    private static PendingIntent tickIntent(Context c) {
        Intent i = new Intent(c, WidgetA.class).setAction(ACTION_TICK);
        return PendingIntent.getBroadcast(c, 0, i,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    private static String p(long x) {
        return x < 10 ? "0" + x : String.valueOf(x);
    }

    static long[] compute() {
        Calendar t = Calendar.getInstance();
        t.set(2027, Calendar.DECEMBER, 17, 0, 0, 0);
        t.set(Calendar.MILLISECOND, 0);
        Calendar n = Calendar.getInstance();

        long mo = 0, d = 0, h = 0, r = 0;
        boolean done = !n.before(t);
        if (!done) {
            int mm = (t.get(Calendar.YEAR) - n.get(Calendar.YEAR)) * 12
                    + t.get(Calendar.MONTH) - n.get(Calendar.MONTH);
            Calendar a = (Calendar) n.clone();
            a.add(Calendar.MONTH, mm);
            if (a.after(t)) {
                mm--;
                a = (Calendar) n.clone();
                a.add(Calendar.MONTH, mm);
            }
            mo = mm;
            r = t.getTimeInMillis() - a.getTimeInMillis();
            d = r / 86400000L;
            r -= d * 86400000L;
            h = r / 3600000L;
            r -= h * 3600000L; // ms left until the next full hour
        }
        return new long[]{mo, d, h, r, done ? 1 : 0};
    }

    static RemoteViews buildViews(Context c, int i, long[] v) {
        long mo = v[0], d = v[1], h = v[2], r = v[3];
        boolean done = v[4] == 1;
        RemoteViews rv = new RemoteViews(c.getPackageName(), LAYOUTS[i]);
        rv.setTextViewText(R.id.t_mo, p(mo));
        rv.setTextViewText(R.id.t_d, p(d));
        rv.setTextViewText(R.id.t_h, p(h));
        if (CHRONO[i]) {
            rv.setChronometerCountDown(R.id.t_chrono, true);
            rv.setChronometer(R.id.t_chrono, SystemClock.elapsedRealtime() + r, null, !done);
        } else {
            rv.setTextViewText(R.id.t_ms, p(r / 60000L) + ":" + p((r % 60000L) / 1000L));
        }
        PendingIntent open = PendingIntent.getActivity(c, 1,
                new Intent(c, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        rv.setOnClickPendingIntent(R.id.root, open);
        return rv;
    }

    static void refreshAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        long[] v = compute();
        boolean done = v[4] == 1;
        long r = v[3];

        boolean any = false;
        for (int i = 0; i < PROVIDERS.length; i++) {
            try {
                int[] ids = m.getAppWidgetIds(new ComponentName(c, PROVIDERS[i]));
                if (ids == null || ids.length == 0) continue;
                any = true;
                m.updateAppWidget(ids, buildViews(c, i, v));
            } catch (Throwable e) {
                Log.e("SecretWars", "widget update failed " + i, e);
            }
        }

        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am != null) {
            if (done || !any) {
                am.cancel(tickIntent(c));
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC,
                        System.currentTimeMillis() + r + 1500, tickIntent(c));
            }
        }
    }
}
