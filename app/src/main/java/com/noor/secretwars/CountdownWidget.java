package com.noor.secretwars;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;
import android.widget.RemoteViews;

import java.util.Calendar;

public class CountdownWidget extends AppWidgetProvider {

    static final String ACTION_TICK = "com.noor.secretwars.TICK";

    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        refresh(c);
    }

    @Override
    public void onReceive(Context c, Intent i) {
        super.onReceive(c, i);
        String a = i.getAction();
        if (ACTION_TICK.equals(a)
                || Intent.ACTION_TIME_CHANGED.equals(a)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(a)) {
            refresh(c);
        }
    }

    @Override
    public void onDisabled(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.cancel(tickIntent(c));
    }

    private static PendingIntent tickIntent(Context c) {
        Intent i = new Intent(c, CountdownWidget.class).setAction(ACTION_TICK);
        return PendingIntent.getBroadcast(c, 0, i,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    private static String p(long x) {
        return x < 10 ? "0" + x : String.valueOf(x);
    }

    static void refresh(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, CountdownWidget.class));
        if (ids == null || ids.length == 0) return;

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

        RemoteViews rv = new RemoteViews(c.getPackageName(), R.layout.widget_countdown);
        rv.setTextViewText(R.id.t_mo, p(mo));
        rv.setTextViewText(R.id.t_d, p(d));
        rv.setTextViewText(R.id.t_h, p(h));
        rv.setChronometerCountDown(R.id.t_chrono, true);
        rv.setChronometer(R.id.t_chrono, SystemClock.elapsedRealtime() + r, null, !done);

        PendingIntent open = PendingIntent.getActivity(c, 1,
                new Intent(c, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        rv.setOnClickPendingIntent(R.id.root, open);

        m.updateAppWidget(ids, rv);

        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am != null) {
            if (done) {
                am.cancel(tickIntent(c));
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC,
                        System.currentTimeMillis() + r + 1500, tickIntent(c));
            }
        }
    }
}
