package com.self.focuslock;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.widget.Toast;

public class LockManager {

    public static final int MAX_MINUTES = 1440; // 24小时上限

    private static long endTime = 0;
    private static boolean locked = false;

    public static void startLock(Context context, int mins) {
        if (mins <= 0) mins = 1;
        if (mins > MAX_MINUTES) mins = MAX_MINUTES;
        endTime = System.currentTimeMillis() + mins * 60_000L;
        locked = true;

        try {
            Intent svc = new Intent(context, LockService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(svc);
            } else {
                context.startService(svc);
            }
        } catch (Exception ignored) {}

        startOverlay(context);
    }

    public static void startOverlay(Context context) {
        if (LockOverlay.getHolder() != null) {
            LockOverlay.getHolder().updateTime();
            return;
        }
        if (!PermissionHelper.hasOverlay(context)) {
            Toast.makeText(context, "需要悬浮窗权限才能锁屏", Toast.LENGTH_LONG).show();
            return;
        }
        try {
            LockOverlay.show(context);
        } catch (Exception ignored) {}
    }

    public static void stopOverlay() {
        LockOverlay.hide();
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
        stopOverlay();
    }
}
