package com.booster.voice;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.media.AudioTrack;
import android.media.MediaRecorder;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final int RATE = 44100;
    private volatile boolean running, robot;
    private volatile float pitch = 1f;
    private Thread worker;
    private Button button;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(48, 48, 48, 48);

        final TextView label = new TextView(this);
        label.setText("يسار: صوت خشن | يمين: صوت ناعم");
        label.setGravity(Gravity.CENTER);
        SeekBar bar = new SeekBar(this);
        bar.setMax(100);
        bar.setProgress(50);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int v, boolean fromUser) {
                // من نص الطبقة إلى ضعفها
                pitch = (float) Math.pow(2, (v - 50) / 50.0);
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        CheckBox box2 = new CheckBox(this);
        box2.setText("صوت روبوت");
        box2.setOnCheckedChangeListener((b, on) -> robot = on);
        button = new Button(this);
        button.setText("ابدأ");
        button.setOnClickListener(v -> { if (running) stop(); else start(); });
        TextView hint = new TextView(this);
        hint.setText("البس سماعة أذن حتى ما يصير صفير.");
        hint.setGravity(Gravity.CENTER);

        box.addView(label);
        box.addView(bar, new LinearLayout.LayoutParams(-1, -2));
        box.addView(box2);
        box.addView(button);
        box.addView(hint);
        setContentView(box);
    }

    private void start() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1);
            return;
        }
        running = true;
        button.setText("وقف");
        worker = new Thread(this::loop);
        worker.start();
    }

    private void stop() {
        running = false;
        button.setText("ابدأ");
        if (worker != null) {
            try { worker.join(500); } catch (InterruptedException ignored) {}
            worker = null;
        }
    }

    @Override
    protected void onStop() {
        stop();
        super.onStop();
    }

    private void loop() {
        int inSize = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
        int outSize = AudioTrack.getMinBufferSize(RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
        AudioRecord in = null;
        AudioTrack out = null;
        try {
            in = new AudioRecord(MediaRecorder.AudioSource.MIC, RATE, AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT, inSize * 2);
            out = new AudioTrack(AudioManager.STREAM_MUSIC, RATE, AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT, outSize, AudioTrack.MODE_STREAM);
            in.startRecording();
            out.play();

            short[] chunk = new short[512];
            short[] ring = new short[8192];
            int window = 2048, write = 0;
            double delay = 0, phase = 0;
            while (running) {
                int n = in.read(chunk, 0, chunk.length);
                for (int i = 0; i < n; i++) {
                    ring[write] = chunk[i];
                    // مؤشرين قراءة متداخلين يغيرون الطبقة
                    delay = (delay + 1 - pitch + window) % window;
                    double other = (delay + window / 2) % window;
                    double mix = Math.sin(Math.PI * delay / window);
                    mix *= mix;
                    double v = read(ring, write - delay) * mix + read(ring, write - other) * (1 - mix);
                    if (robot) {
                        phase += 2 * Math.PI * 60 / RATE;
                        v *= Math.sin(phase);
                    }
                    chunk[i] = (short) Math.max(-32768, Math.min(32767, v));
                    write = (write + 1) % ring.length;
                }
                if (n > 0) out.write(chunk, 0, n);
            }
        } catch (RuntimeException e) {
            runOnUiThread(() -> { running = false; button.setText("تعذر تشغيل المايك"); });
        } finally {
            if (in != null) in.release();
            if (out != null) out.release();
        }
    }

    private static double read(short[] ring, double pos) {
        int len = ring.length;
        pos = (pos + len) % len;
        int a = (int) pos;
        double f = pos - a;
        return ring[a % len] * (1 - f) + ring[(a + 1) % len] * f;
    }
}
