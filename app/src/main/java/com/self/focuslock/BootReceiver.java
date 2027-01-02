package com.self.focuslock;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.List;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();
        if (action == null) return;

        if (!Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            return;
        }

        // 1. 恢复所有定时闹钟
        try {
            List<ScheduleManager.ScheduleItem> list = ScheduleManager.getList(context);
            ScheduleManager.rescheduleAll(context, list);
        } catch (Exception ignored) {}

        // 2. 如果当前还在锁机状态，重新拉起前台服务和悬浮窗
        try {
            if (LockManager.isLocked()) {
                Intent svc = new Intent(context, LockService.class);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(svc);
                } else {
                    context.startService(svc);
                }
                LockManager.startOverlay(context);
            }
        } catch (Exception ignored) {}
    }
}
