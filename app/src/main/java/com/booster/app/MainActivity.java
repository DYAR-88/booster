package com.booster.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(48, 48, 48, 48);

        final TextView label = new TextView(this);
        label.setTextSize(24);
        label.setGravity(Gravity.CENTER);
        SeekBar bar = new SeekBar(this);
        bar.setMax(500);
        bar.setProgress(BoostService.level);
        label.setText(text(BoostService.level));

        TextView warn = new TextView(this);
        warn.setText("ارفع شوي شوي. إذا الصوت خشخش نزّله، ولا تحط الموبايل على الإذن.");
        warn.setGravity(Gravity.CENTER);

        box.addView(label);
        box.addView(bar, new LinearLayout.LayoutParams(-1, -2));
        box.addView(warn);

        android.widget.Button dj = new android.widget.Button(this);
        dj.setText("وضع دي جي (تشغيل / إيقاف)");
        dj.setOnClickListener(v -> {
            android.content.SharedPreferences p = getSharedPreferences("boost", MODE_PRIVATE);
            boolean on = !p.getBoolean("dj", false);
            p.edit().putBoolean("dj", on).apply();
            if (on) p.edit().putInt("before", BoostService.level).apply();
            int level = on ? 500 : p.getInt("before", 0);
            KeyService.apply(this, level);
            bar.setProgress(level);
            android.widget.Toast.makeText(this, on ? "وضع دي جي شغال" : "وضع دي جي طافي",
                    android.widget.Toast.LENGTH_SHORT).show();
        });
        box.addView(dj);

        android.widget.Button keys = new android.widget.Button(this);
        keys.setText("فعّل أزرار الصوت (مرة وحدة)");
        keys.setOnClickListener(v -> startActivity(
                new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        box.addView(keys);

        // هواوي توقف التطبيقات بالخلفية
        if (Build.MANUFACTURER.equalsIgnoreCase("HUAWEI")) {
            TextView hint = new TextView(this);
            hint.setText("حتى تبقى التقوية شغالة: الإعدادات > البطارية > تشغيل التطبيقات > معلي الصوت > إدارة يدوية، وفعّل التشغيل بالخلفية.");
            hint.setGravity(Gravity.CENTER);
            hint.setPadding(0, 48, 0, 0);
            box.addView(hint);
        }
        setContentView(box);

        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int value, boolean fromUser) {
                label.setText(text(value));
                if (!fromUser) return;
                Intent i = new Intent(MainActivity.this, BoostService.class);
                i.putExtra("level", value);
                if (value == 0) {
                    BoostService.level = 0;
                    getSharedPreferences("boost", MODE_PRIVATE).edit().putInt("level", 0).apply();
                    stopService(i);
                } else if (Build.VERSION.SDK_INT >= 26) {
                    startForegroundService(i);
                } else {
                    startService(i);
                }
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });

        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        }
    }

    private String text(int value) {
        return "التقوية: " + value + "%";
    }
}
