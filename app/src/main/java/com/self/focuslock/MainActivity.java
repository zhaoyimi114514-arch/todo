package com.self.focuslock;

import android.accessibilityservice.AccessibilityService;
import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    private static long endTime = 0;
    private static boolean locked = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Color.BLACK);
        root.setPadding(48, 48, 48, 48);

        TextView title = new TextView(this);
        title.setText("专注锁机");
        title.setTextColor(Color.WHITE);
        title.setTextSize(28);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        EditText minsInput = new EditText(this);
        minsInput.setText("25");
        minsInput.setTextColor(Color.WHITE);
        minsInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        minsInput.setGravity(Gravity.CENTER);
        minsInput.setTextSize(24);
        root.addView(minsInput);

        Button startBtn = new Button(this);
        startBtn.setText("开始锁机");
        root.addView(startBtn);

        Button permBtn = new Button(this);
        permBtn.setText("去开无障碍/悬浮窗权限");
        root.addView(permBtn);

        setContentView(root);

        permBtn.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));
            }
            Toast.makeText(this, "请去系统设置→无障碍→开启“专注锁机”", Toast.LENGTH_LONG).show();
        });

        startBtn.setOnClickListener(v -> {
            int mins;
            try {
                mins = Integer.parseInt(minsInput.getText().toString());
            } catch (Exception e) {
                mins = 25;
            }
            if (mins <= 0) mins = 25;
            endTime = System.currentTimeMillis() + mins * 60_000L;
            locked = true;

            Intent svc = new Intent(this, LockService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(svc);
            } else {
                startService(svc);
            }
            startActivity(new Intent(this, LockActivity.class));
            finish();
        });
    }

    public static long getRemain() {
        return Math.max(0, endTime - System.currentTimeMillis());
    }

    public static boolean isLocked() {
        return locked && getRemain() > 0;
    }

    public static void stopLock() {
        locked = false;
        endTime = 0;
    }

    public static class LockActivity extends Activity {
        private TextView timeText;
        private TextView statusText;
        private Handler h = new Handler(Looper.getMainLooper());
        private Runnable run;

        @Override
        protected void onCreate(Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);

            LinearLayout root = new LinearLayout(this);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setGravity(Gravity.CENTER);
            root.setBackgroundColor(Color.BLACK);

            timeText = new TextView(this);
            timeText.setTextColor(Color.WHITE);
            timeText.setTextSize(72);
            timeText.setGravity(Gravity.CENTER);
            root.addView(timeText);

            statusText = new TextView(this);
            statusText.setText("专注中，别碰手机");
            statusText.setTextColor(Color.GRAY);
            statusText.setTextSize(16);
            statusText.setGravity(Gravity.CENTER);
            root.addView(statusText);

            Button exitBtn = new Button(this);
            exitBtn.setText("长按 3 秒放弃");
            root.addView(exitBtn);

            setContentView(root);

            run = new Runnable() {
                @Override
                public void run() {
                    long remain = MainActivity.getRemain();
                    if (remain <= 0) {
                        MainActivity.stopLock();
                        stopService(new Intent(LockActivity.this, LockService.class));
                        finish();
                        return;
                    }
                    long sec = remain / 1000;
                    timeText.setText(String.format("%02d:%02d", sec / 60, sec % 60));
                    h.postDelayed(this, 200);
                }
            };
            h.post(run);

            exitBtn.setOnLongClickListener(v -> {
                MainActivity.stopLock();
                stopService(new Intent(LockActivity.this, LockService.class));
                finish();
                return true;
            });
            exitBtn.setOnClickListener(v -> statusText.setText("长按 3 秒才能放弃"));
        }

        @Override
        public void onBackPressed() {
        }

        @Override
        protected void onDestroy() {
            h.removeCallbacks(run);
            super.onDestroy();
        }
    }

    public static class LockService extends Service {
        private static final String CHANNEL = "focus_lock";
        private PowerManager.WakeLock wakeLock;

        @Override
        public void onCreate() {
            super.onCreate();
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationChannel ch = new NotificationChannel(
                        CHANNEL, "专注锁机", NotificationManager.IMPORTANCE_LOW);
                getSystemService(NotificationManager.class).createNotificationChannel(ch);
            }
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "FocusLock::Timer");
            wakeLock.acquire(12 * 60 * 60 * 1000L);
        }

        @Override
        public int onStartCommand(Intent intent, int flags, int startId) {
            Notification n = new Notification.Builder(this, CHANNEL)
                    .setContentTitle("专注锁机中")
                    .setContentText("正在锁定，请专注")
                    .setSmallIcon(android.R.drawable.ic_lock_lock)
                    .setOngoing(true)
                    .build();
            startForeground(1001, n);
            return START_STICKY;
}

        @Override
        public void onDestroy() {
            if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
            super.onDestroy();
        }

        @Override
        public IBinder onBind(Intent intent) {
            return null;
        }
    }

    public static class LockAccessibilityService extends AccessibilityService {
        @Override
        public void onAccessibilityEvent(AccessibilityEvent event) {
            if (event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
            if (!MainActivity.isLocked()) return;

            CharSequence pkg = event.getPackageName();
            if (pkg == null) return;
            String name = pkg.toString();

            if (name.equals(getPackageName())) return;
            if (name.equals("com.android.systemui")) return;

            Intent lock = new Intent(this, LockActivity.class);
            lock.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(lock);
        }

        @Override
        public void onInterrupt() {
        }
    }
}
