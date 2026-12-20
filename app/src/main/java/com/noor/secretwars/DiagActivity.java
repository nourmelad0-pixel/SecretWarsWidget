package com.noor.secretwars;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.ComponentName;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RemoteViews;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

public class DiagActivity extends Activity {

    private static String trace(Throwable e) {
        String s = Log.getStackTraceString(e);
        String[] lines = s.split("\n");
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < Math.min(lines.length, 7); i++) b.append(lines[i]).append("\n");
        return b.toString();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 60, 24, 24);

        StringBuilder sb = new StringBuilder();
        sb.append(Build.MANUFACTURER).append(" ").append(Build.MODEL)
                .append(" / Android ").append(Build.VERSION.SDK_INT).append("\n\n");

        FrameLayout holder = new FrameLayout(this);
        String[] names = {"A", "B", "C", "D"};
        long[] v = CountdownWidget.compute();
        for (int i = 0; i < names.length; i++) {
            try {
                new RemoteViews(getPackageName(), CountdownWidget.LAYOUTS[i]).apply(this, holder);
                sb.append(names[i]).append(" initial layout: OK\n");
            } catch (Throwable e) {
                sb.append(names[i]).append(" initial layout: FAIL\n").append(trace(e));
            }
            try {
                CountdownWidget.buildViews(this, i, v).apply(this, holder);
                sb.append(names[i]).append(" update views: OK\n");
            } catch (Throwable e) {
                sb.append(names[i]).append(" update views: FAIL\n").append(trace(e));
            }
        }

        final AppWidgetManager m = AppWidgetManager.getInstance(this);
        try {
            List<AppWidgetProviderInfo> l = m.getInstalledProvidersForPackage(getPackageName(), null);
            sb.append("\nproviders found: ").append(l.size()).append("\n");
            for (AppWidgetProviderInfo p : l) {
                sb.append(p.provider.getShortClassName())
                        .append(" min=").append(p.minWidth).append("x").append(p.minHeight)
                        .append(" layout=").append(p.initialLayout).append("\n");
            }
        } catch (Throwable e) {
            sb.append("providers: FAIL\n").append(trace(e));
        }
        sb.append("pin supported: ").append(m.isRequestPinAppWidgetSupported()).append("\n");

        TextView tv = new TextView(this);
        tv.setText(sb.toString());
        tv.setTextSize(11);
        tv.setTextIsSelectable(true);

        for (int i = 0; i < names.length; i++) {
            final int k = i;
            Button b = new Button(this);
            b.setText("Pin widget " + names[i]);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    try {
                        boolean ok = m.requestPinAppWidget(
                                new ComponentName(DiagActivity.this, CountdownWidget.PROVIDERS[k]),
                                null, null);
                        Toast.makeText(DiagActivity.this, "pin request: " + ok, Toast.LENGTH_LONG).show();
                    } catch (Throwable e) {
                        Toast.makeText(DiagActivity.this, "pin FAIL " + e, Toast.LENGTH_LONG).show();
                    }
                }
            });
            root.addView(b);
        }
        root.addView(tv);
        ScrollView sv = new ScrollView(this);
        sv.addView(root);
        setContentView(sv);
    }
}
