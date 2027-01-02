package com.self.focuslock;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

public class LockOverlay {

    private static Holder holder;

    public static Holder getHolder() {
        return holder;
    }

    public static void show(Context context) {
        if (holder != null) {
            holder.updateTime();
            return;
        }
        holder = new Holder(context.getApplicationContext());
        holder.show();
    }

    public static void hide() {
        if (holder != null) {
            holder.hide();
            holder = null;
        }
    }

    public static class Holder {
        private Context context;
        private WindowManager wm;
        private View view;
        private TextView timeText;
        private Handler handler = new Handler(Looper.getMainLooper());
        private Runnable run;
        private View currentPanel;
        private Runnable countdownRunnable;
        private Handler pressHandler = new Handler(Looper.getMainLooper());

        public Holder(Context context) {
            this.context = context;
        }

        private int dp(int v) {
            return (int) (v * context.getResources().getDisplayMetrics().density + 0.5f);
        }

        public void show() {
            wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);

            LinearLayout root = new LinearLayout(context);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setGravity(Gravity.CENTER);
            root.setBackground(UiHelper.makeLiquidBackground());
            root.setFocusable(true);
            root.setFocusableInTouchMode(true);
            root.setPadding(dp(48), dp(48), dp(48), dp(48));

            timeText = new TextView(context);
            timeText.setTextColor(UiHelper.COLOR_TEXT_MAIN);
            timeText.setTextSize(80);
            timeText.setTypeface(Typeface.DEFAULT_BOLD);
            timeText.setGravity(Gravity.CENTER);
            root.addView(timeText);

            TextView status = new TextView(context);
            status.setText("专注中，别碰手机");
            status.setTextColor(UiHelper.COLOR_TEXT_SUB);
            status.setTextSize(16);
            status.setGravity(Gravity.CENTER);
            status.setPadding(0, dp(12), 0, dp(32));
            root.addView(status);

            Button whiteBtn = new Button(context);
            whiteBtn.setText("使用白名单App");
            whiteBtn.setTextColor(UiHelper.COLOR_TEXT_MAIN);
            whiteBtn.setAllCaps(false);
            whiteBtn.setTextSize(15);
            GradientDrawable wbBg = new GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[]{UiHelper.COLOR_ACCENT, UiHelper.COLOR_ACCENT_DARK});
            wbBg.setCornerRadius(dp(28));
            whiteBtn.setBackground(wbBg);
            root.addView(whiteBtn, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, dp(52)));

            Button exitBtn = new Button(context);
            exitBtn.setText("长按 8 秒放弃");
            exitBtn.setTextColor(UiHelper.COLOR_TEXT_SUB);
            exitBtn.setAllCaps(false);
            exitBtn.setTextSize(14);
            GradientDrawable ebBg = new GradientDrawable();
            ebBg.setColor(0x22FFFFFF);
            ebBg.setCornerRadius(dp(28));
            ebBg.setStroke(dp(1), 0x44FFFFFF);
            exitBtn.setBackground(ebBg);
            LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, dp(48));
            elp.setMargins(0, dp(20), 0, 0);
            root.addView(exitBtn, elp);

            whiteBtn.setOnClickListener(v -> showWhitelistPanel());

            exitBtn.setOnTouchListener(new View.OnTouchListener() {
                private long downTime = 0;
                private boolean triggered = false;

                @Override
                public boolean onTouch(View v, MotionEvent event) {
                    int action = event.getAction();
                    if (action == MotionEvent.ACTION_DOWN) {
                        downTime = System.currentTimeMillis();
                        triggered = false;
                        cancelCountdown();
                        exitBtn.setText("按住 8 秒放弃...");
                        countdownRunnable = new Runnable() {
                            @Override
                            public void run() {
                                long elapsed = System.currentTimeMillis() - downTime;
                                long left = 8000 - elapsed;
                                if (left <= 0) {
                                    if (!triggered) {
                                        triggered = true;
                                        cancelCountdown();
                                        LockManager.stopLock();
                                        try {
                                            context.stopService(new Intent(context, LockService.class));
                                        } catch (Exception ignored) {}
                                    }
                                    return;
                                }
                                exitBtn.setText("松开会取消，还剩 " + ((left + 999) / 1000) + " 秒");
                                pressHandler.postDelayed(this, 100);
                            }
                        };
                        pressHandler.post(countdownRunnable);
                        return true;
                    } else if (action == MotionEvent.ACTION_UP
                            || action == MotionEvent.ACTION_CANCEL) {
                        cancelCountdown();
                        if (!triggered) {
                            exitBtn.setText("长按 8 秒放弃");
                            Toast.makeText(context, "需要按住 8 秒才能放弃", Toast.LENGTH_SHORT).show();
                        }
                        return true;
                    }
                    return false;
                }
            });

            root.setOnKeyListener((v, keyCode, event) -> {
                if (keyCode == KeyEvent.KEYCODE_BACK) {
                    if (currentPanel != null) {
                        removePanel();
                    }
                    return true;
                }
                return false;
            });

            int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                    : WindowManager.LayoutParams.TYPE_PHONE;

            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                    type,
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                            | WindowManager.LayoutParams.FLAG_FULLSCREEN
                            | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
                    PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.CENTER;

            wm.addView(root, lp);
            view = root;

            run = new Runnable() {
                @Override
                public void run() {
                    long remain = LockManager.getRemain();
                    if (remain <= 0) {
                        LockManager.stopLock();
                        try {
                            context.stopService(new Intent(context, LockService.class));
                        } catch (Exception ignored) {}
                        return;
                    }
                    long sec = remain / 1000;
                    timeText.setText(String.format("%02d:%02d", sec / 60, sec % 60));
                    handler.postDelayed(this, 200);
                }
            };
            handler.post(run);
        }

        private void cancelCountdown() {
            if (countdownRunnable != null) {
                pressHandler.removeCallbacks(countdownRunnable);
                countdownRunnable = null;
            }
        }

        private void removePanel() {
            if (currentPanel != null && wm != null) {
                try {
                    wm.removeView(currentPanel);
                } catch (Exception ignored) {}
            }
            currentPanel = null;
        }

        private void showWhitelistPanel() {
            List<String> list = WhitelistManager.getList(context);
            if (list.isEmpty()) {
                Toast.makeText(context, "白名单为空，先去首页选择", Toast.LENGTH_LONG).show();
                return;
            }

            removePanel();

            LinearLayout panel = new LinearLayout(context);
            panel.setOrientation(LinearLayout.VERTICAL);
            panel.setPadding(dp(40), dp(40), dp(40), dp(40));
            panel.setFocusable(true);
            panel.setFocusableInTouchMode(true);

            GradientDrawable pbg = new GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    new int[]{0xE6101A2E, 0xE6070B14});
            pbg.setCornerRadius(dp(28));
            pbg.setStroke(dp(1), 0x55FFFFFF);
            panel.setBackground(pbg);

            panel.setOnKeyListener((v, keyCode, event) -> {
                if (keyCode == KeyEvent.KEYCODE_BACK) {
                    removePanel();
                    return true;
                }
                return false;
            });

            TextView title = new TextView(context);
            title.setText("选择要跳转的白名单App");
            title.setTextColor(UiHelper.COLOR_TEXT_MAIN);
            title.setTextSize(20);
            panel.addView(title);

            ScrollView scroll = new ScrollView(context);
            LinearLayout items = new LinearLayout(context);
            items.setOrientation(LinearLayout.VERTICAL);

            PackageManager pm = context.getPackageManager();
            for (String pkg : list) {
                Button b = new Button(context);
                String label = pkg;
                try {
                    label = pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
                } catch (Exception ignored) {}
                b.setText(label);
                b.setTextColor(UiHelper.COLOR_TEXT_MAIN);
                b.setAllCaps(false);
                GradientDrawable bbg = new GradientDrawable(
                        GradientDrawable.Orientation.TL_BR,
                        new int[]{0x30FFFFFF, 0x18FFFFFF});
                bbg.setCornerRadius(dp(20));
                bbg.setStroke(dp(1), 0x44FFFFFF);
                b.setBackground(bbg);
                b.setOnClickListener(v -> {
                    Intent launch = pm.getLaunchIntentForPackage(pkg);
                    if (launch != null) {
                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        try {
                            removePanel();
                            context.startActivity(launch);
                        } catch (Exception e) {
                            Toast.makeText(context, "跳转失败", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Toast.makeText(context, "未找到该App", Toast.LENGTH_SHORT).show();
                    }
                });
                items.addView(b, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, dp(52)));
            }

            scroll.addView(items);
            panel.addView(scroll);

            Button close = new Button(context);
            close.setText("关闭");
            close.setTextColor(UiHelper.COLOR_TEXT_MAIN);
            close.setAllCaps(false);
            GradientDrawable cbg = new GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    new int[]{0x30FFFFFF, 0x18FFFFFF});
            cbg.setCornerRadius(dp(20));
            cbg.setStroke(dp(1), 0x44FFFFFF);
            close.setBackground(cbg);
            close.setOnClickListener(v -> removePanel());
            panel.addView(close);

            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                            : WindowManager.LayoutParams.TYPE_PHONE,
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.CENTER;

            wm.addView(panel, lp);
            currentPanel = panel;
        }

        public void updateTime() {
            if (timeText != null) {
                long remain = LockManager.getRemain();
                long sec = Math.max(0, remain / 1000);
                timeText.setText(String.format("%02d:%02d", sec / 60, sec % 60));
            }
        }

        public void hide() {
            cancelCountdown();
            removePanel();
            handler.removeCallbacksAndMessages(null);
            if (wm != null && view != null) {
                try {
                    wm.removeView(view);
                } catch (Exception ignored) {}
            }
            view = null;
        }
    }
}
