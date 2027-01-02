package com.self.focuslock;

import android.content.Context;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

public class AppLimitOverlay {

    public interface OnMinutesConfirmed {
        void onConfirmed(int minutes);
        void onCancelled();
    }

    private static View currentView;
    private static WindowManager wm;

    private static int dp(Context context, int v) {
        return (int) (v * context.getResources().getDisplayMetrics().density + 0.5f);
    }

    public static void dismiss() {
        if (wm != null && currentView != null) {
            try {
                wm.removeView(currentView);
            } catch (Exception ignored) {}
        }
        currentView = null;
    }

    public static void showAskDialog(Context context, String appName, int remaining,
                                     OnMinutesConfirmed callback) {
        dismiss();
        wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(context, 20), dp(context, 20), dp(context, 20), dp(context, 20));
        root.setGravity(Gravity.CENTER);

        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0xEE101A2E, 0xEE070B14});
        bg.setCornerRadius(dp(context, 24));
        bg.setStroke(dp(context, 1), 0x66FFFFFF);
        root.setBackground(bg);

        TextView title = new TextView(context);
        title.setText(appName);
        title.setTextColor(UiHelper.COLOR_TEXT_MAIN);
        title.setTextSize(20);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView sub = new TextView(context);
        sub.setText("今日剩余 " + remaining + " 次");
        sub.setTextColor(UiHelper.COLOR_TEXT_SUB);
        sub.setTextSize(13);
        sub.setPadding(0, dp(context, 6), 0, dp(context, 16));
        root.addView(sub);

        EditText input = new EditText(context);
        input.setHint("本次使用分钟数");
        input.setHintTextColor(0x88FFFFFF);
        input.setTextColor(UiHelper.COLOR_TEXT_MAIN);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setGravity(Gravity.CENTER);
        input.setTextSize(20);
        input.setBackground(UiHelper.makeInputBackground(context));
        root.addView(input, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(context, 56)));

        LinearLayout btnRow = new LinearLayout(context);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);

        Button cancel = UiHelper.makeGlassButton(context, "取消", false);
        Button ok = UiHelper.makeGlassButton(context, "开始", true);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, dp(context, 48), 1);
        blp.setMargins(dp(context, 6), dp(context, 12), dp(context, 6), 0);
        btnRow.addView(cancel, blp);
        btnRow.addView(ok, blp);
        root.addView(btnRow);

        int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                dp(context, 300),
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.CENTER;

        cancel.setOnClickListener(v -> {
            dismiss();
            if (callback != null) callback.onCancelled();
        });

        ok.setOnClickListener(v -> {
            int mins;
            try {
                mins = Integer.parseInt(input.getText().toString());
            } catch (Exception e) {
                mins = 5;
            }
            if (mins <= 0) mins = 1;
            if (mins > 240) mins = 240;
            dismiss();
            if (callback != null) callback.onConfirmed(mins);
        });

        try {
            wm.addView(root, lp);
            currentView = root;
        } catch (Exception ignored) {}
    }

    public static void showBlocked(Context context, String appName, String reason) {
        dismiss();
        wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(context, 24), dp(context, 24), dp(context, 24), dp(context, 24));
        root.setGravity(Gravity.CENTER);
        root.setBackground(UiHelper.makeLiquidBackground());

        TextView title = new TextView(context);
        title.setText(appName);
        title.setTextColor(UiHelper.COLOR_TEXT_MAIN);
        title.setTextSize(22);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView sub = new TextView(context);
        sub.setText(reason);
        sub.setTextColor(UiHelper.COLOR_TEXT_SUB);
        sub.setTextSize(14);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dp(context, 10), 0, dp(context, 20));
        root.addView(sub);

        Button ok = UiHelper.makeGlassButton(context, "返回桌面", true);
        root.addView(ok, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(context, 52)));

        ok.setOnClickListener(v -> {
            dismiss();
            try {
                android.accessibilityservice.AccessibilityService svc =
                        AppLimitEngine.getService();
                if (svc != null) {
                    svc.performGlobalAction(
                            android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME);
                }
            } catch (Exception ignored) {}
        });

        int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                dp(context, 300),
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.CENTER;

        try {
            wm.addView(root, lp);
            currentView = root;
        } catch (Exception ignored) {}
    }
}
