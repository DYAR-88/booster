package com.booster.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.media.audiofx.BassBoost;
import android.media.audiofx.LoudnessEnhancer;
import android.os.Build;
import android.os.IBinder;
import android.widget.Toast;

public class BoostService extends Service {
    static int level = 0;
    // أقصى تقوية 50 ديسيبل (بوحدة millibel)
    private static final int MAX_GAIN = 5000;
    private LoudnessEnhancer enhancer;
    private BassBoost bass;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        level = intent == null
                ? getSharedPreferences("boost", MODE_PRIVATE).getInt("level", 0)
                : intent.getIntExtra("level", 0);
        getSharedPreferences("boost", MODE_PRIVATE).edit().putInt("level", level).apply();
        startForeground(1, notification());
        if (level == 0) {
            stopSelf();
            return START_NOT_STICKY;
        }
        try {
            // الجلسة 0 تعني صوت الجهاز كله
            if (enhancer == null) enhancer = new LoudnessEnhancer(0);
            enhancer.setTargetGain(level * MAX_GAIN / 500);
            enhancer.setEnabled(true);
            applyBass();
        } catch (RuntimeException e) {
            Toast.makeText(this, "هذا الجهاز ما يدعم التقوية", Toast.LENGTH_LONG).show();
            level = 0;
            stopSelf();
        }
        return level == 0 ? START_NOT_STICKY : START_STICKY;
    }

    // وضع دي جي: تقوية البيس، وبعض الأجهزة ما تدعمها
    private void applyBass() {
        boolean dj = getSharedPreferences("boost", MODE_PRIVATE).getBoolean("dj", false);
        try {
            if (dj) {
                if (bass == null) bass = new BassBoost(0, 0);
                bass.setStrength((short) 1000);
                bass.setEnabled(true);
            } else if (bass != null) {
                bass.release();
                bass = null;
            }
        } catch (RuntimeException e) {
            bass = null;
            Toast.makeText(this, "البيس غير مدعوم بهذا الجهاز", Toast.LENGTH_LONG).show();
        }
    }

    private Notification notification() {
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager m = getSystemService(NotificationManager.class);
            m.createNotificationChannel(new NotificationChannel("boost", "التقوية", NotificationManager.IMPORTANCE_LOW));
            b = new Notification.Builder(this, "boost");
        } else {
            b = new Notification.Builder(this);
        }
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class),
                Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        return b.setContentTitle("معلي الصوت شغال")
                .setContentText("التقوية " + level + "%")
                .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
                .setContentIntent(open)
                .build();
    }

    @Override
    public void onDestroy() {
        if (enhancer != null) enhancer.release();
        enhancer = null;
        if (bass != null) bass.release();
        bass = null;
        getSharedPreferences("boost", MODE_PRIVATE).edit().putBoolean("dj", false).apply();
        level = 0;
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
