package com.hadi.usagetracker;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;
import java.util.List;

public class MainActivity extends Activity {

    private LinearLayout root;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ExportJobService.schedule(this);
        ScrollView scroll = new ScrollView(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(20);
        root.setPadding(pad, pad, pad, pad);
        scroll.addView(root);
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private TextView text(String s, float size, boolean bold, int color) {
        TextView tv = new TextView(this);
        tv.setText(s);
        tv.setTextSize(size);
        tv.setTextColor(color);
        if (bold) tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(0, dp(4), 0, dp(4));
        return tv;
    }

    private void render() {
        root.removeAllViews();
        root.addView(text("Usage Tracker", 26, true, Color.BLACK));
        root.addView(text("Exact internet হিসাব — WiFi + Mobile", 14, false, Color.DKGRAY));

        if (!UsageData.hasUsageAccess(this)) {
            root.addView(text(
                    "\nUsage access দেওয়া নেই, তাই Android হিসাব দিচ্ছে না।\n"
                            + "নিচের button-এ tap করে Usage Tracker-কে allow করো, "
                            + "তারপর back আসলেই হিসাব দেখাবে।",
                    16, false, Color.BLACK));
            Button btn = new Button(this);
            btn.setText("Usage access দাও");
            btn.setOnClickListener(v -> {
                try {
                    startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));
                } catch (Exception e) {
                    startActivity(new Intent(Settings.ACTION_SETTINGS));
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(56));
            lp.topMargin = dp(16);
            root.addView(btn, lp);
            return;
        }

        long now = System.currentTimeMillis();
        addPeriod("আজ (Today)", "today", now);
        addPeriod("এই মাস (This month)", "this_month", now);
        addPeriod("আগের মাস (Previous month)", "previous_month", now);
        addPeriod("শেষ ৭ দিন (Last 7 days)", "last_7_days", now);

        long[] month = UsageData.period("this_month", now);
        List<UsageData.AppUsage> apps = UsageData.topApps(this, month[0], month[1], 15);
        root.addView(text("\nএই মাসে সবচেয়ে বেশি খরচ করা app", 18, true, Color.BLACK));
        if (apps.isEmpty()) {
            root.addView(text("কোনো app-এর হিসাব পাওয়া যায়নি।", 14, false, Color.DKGRAY));
        } else {
            int i = 1;
            for (UsageData.AppUsage a : apps) {
                root.addView(text(i + ". " + a.name + " — " + UsageData.fmt(a.total())
                        + "  (↓" + UsageData.fmt(a.rx) + " ↑" + UsageData.fmt(a.tx) + ")",
                        15, false, Color.BLACK));
                i++;
            }
        }

        File exported = UsageData.exportJson(this);
        root.addView(text("\n" + (exported != null
                        ? "হিসাব save হয়েছে: " + exported.getAbsolutePath()
                        : "Export file save করা যায়নি।"),
                12, false, Color.GRAY));

        Button refresh = new Button(this);
        refresh.setText("Refresh");
        refresh.setOnClickListener(v -> render());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52));
        lp.topMargin = dp(12);
        root.addView(refresh, lp);
    }

    private void addPeriod(String title, String name, long now) {
        long[] p = UsageData.period(name, now);
        UsageData.Totals t = UsageData.queryTotals(this, p[0], p[1]);
        root.addView(text("\n" + title, 18, true, Color.BLACK));
        if (t.error != null) {
            root.addView(text("সমস্যা: " + t.error, 14, false, Color.RED));
        }
        root.addView(text("WiFi:   ↓ " + UsageData.fmt(t.wifiRx)
                + "   ↑ " + UsageData.fmt(t.wifiTx)
                + "   মোট " + UsageData.fmt(t.wifiTotal()), 15, false, Color.BLACK));
        root.addView(text("Mobile: ↓ " + UsageData.fmt(t.mobileRx)
                + "   ↑ " + UsageData.fmt(t.mobileTx)
                + "   মোট " + UsageData.fmt(t.mobileTotal()), 15, false, Color.BLACK));
        TextView total = text("সব মিলিয়ে: " + UsageData.fmt(t.grandTotal()), 16, true,
                Color.rgb(20, 120, 40));
        total.setGravity(Gravity.START);
        root.addView(total);
    }
}
