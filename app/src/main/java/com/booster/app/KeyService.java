package com.booster.app;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.os.Build;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;

// تلتقط أزرار الصوت: بعد آخر درجة بالموبايل تبدي التقوية
public class KeyService extends AccessibilityService {
    private static final int STEP = 50;
    private boolean upTaken, downTaken;
    private Toast toast;

    @Override
    protected void onServiceConnected() {
        int saved = getSharedPreferences("boost", MODE_PRIVATE).getInt("level", 0);
        if (saved > 0) apply(this, saved);
    }

    static void apply(Context c, int level) {
        BoostService.level = level;
        c.getSharedPreferences("boost", MODE_PRIVATE).edit().putInt("level", level).apply();
        Intent i = new Intent(c, BoostService.class).putExtra("level", level);
        if (level == 0) c.stopService(i);
        else if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i);
        else c.startService(i);
    }

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        int code = event.getKeyCode();
        boolean up = code == KeyEvent.KEYCODE_VOLUME_UP;
        if (!up && code != KeyEvent.KEYCODE_VOLUME_DOWN) return false;

        if (event.getAction() != KeyEvent.ACTION_DOWN) {
            boolean taken = up ? upTaken : downTaken;
            if (up) upTaken = false; else downTaken = false;
            return taken;
        }

        AudioManager audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        // المكالمة والرنين تبقى على حالها
        if (audio.getMode() != AudioManager.MODE_NORMAL) return false;

        int level = getSharedPreferences("boost", MODE_PRIVATE).getInt("level", 0);
        boolean atMax = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
                >= audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        if (up ? !atMax : level == 0) return false;

        level = up ? Math.min(500, level + STEP) : Math.max(0, level - STEP);
        apply(this, level);
        if (toast != null) toast.cancel();
        toast = Toast.makeText(this, "التقوية: " + level + "%", Toast.LENGTH_SHORT);
        toast.show();
        if (up) upTaken = true; else downTaken = true;
        return true;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {}

    @Override
    public void onInterrupt() {}
}
