package com.self.focuslock;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.util.HashMap;
import java.util.Map;

public class AppLimitEngine {

    private static AccessibilityService service;
    private static Context appContext;
    private static Handler handler = new Handler(Looper.getMainLooper());

    private static String currentPkg = null;
    private static boolean dialogShowing = false;
    private static String lastPromptPkg = null;
    private static long lastPromptTime = 0;

    private static Map<String, Long> activeEndTimes = new HashMap<>();

    private static Runnable timer = new Runnable() {
        @Override
        public void run() {
            checkTimeout();
            handler.postDelayed(this, 500);
        }
    };

    public static void init(AccessibilityService svc) {
        service = svc;
        appContext = svc.getApplicationContext();
        handler.removeCallbacks(timer);
        handler.post(timer);
    }

    public static AccessibilityService getService() {
        return service;
    }

    public static void onForegroundChanged(AccessibilityService svc, String pkg) {
        init(svc);
        if (pkg == null) return;

        if (LockManager.isLocked()) return;
        if (pkg.equals(svc.getPackageName())) return;
        if (pkg.equals("com.android.systemui")) return;
        if (WhitelistManager.isAllowedDuringLock(svc, pkg)) return;

        AppLimitManager.LimitItem item = AppLimitManager.find(svc, pkg);
        if (item == null) return;

        if (pkg.equals(currentPkg) && activeEndTimes.containsKey(pkg)
                && activeEndTimes.get(pkg) > System.currentTimeMillis()) {
            return;
        }

        // 同一包名 2 秒内不重复弹窗
        if (pkg.equals(lastPromptPkg) && System.currentTimeMillis() - lastPromptTime < 2000) {
            return;
        }

        int remaining = AppLimitManager.getRemaining(svc, pkg);
        if (remaining <= 0) {
            currentPkg = pkg;
            AppLimitOverlay.showBlocked(svc, getAppName(svc, pkg), "今日次数已用完");
            goHome();
            return;
        }

        if (dialogShowing) return;
        dialogShowing = true;
        lastPromptPkg = pkg;
        lastPromptTime = System.currentTimeMillis();

        final String targetPkg = pkg;
        AppLimitOverlay.showAskDialog(svc, getAppName(svc, pkg), remaining,
                new AppLimitOverlay.OnMinutesConfirmed() {
                    @Override
                    public void onConfirmed(int minutes) {
                        dialogShowing = false;
                        AppLimitManager.incrementUsed(svc, targetPkg);
                        currentPkg = targetPkg;
                        activeEndTimes.put(targetPkg,
                                System.currentTimeMillis() + minutes * 60_000L);
                    }

                    @Override
                    public void onCancelled() {
                        dialogShowing = false;
                        goHome();
                    }
                });
    }

    private static void checkTimeout() {
        if (appContext == null) return;
        if (currentPkg == null) return;
        Long end = activeEndTimes.get(currentPkg);
        if (end != null && System.currentTimeMillis() >= end) {
            String pkg = currentPkg;
            activeEndTimes.remove(pkg);
            AppLimitOverlay.showBlocked(appContext, getAppName(appContext, pkg), "本次时间已到");
            goHome();
        }
    }

    private static void goHome() {
        try {
            if (service != null) {
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME);
            }
        } catch (Exception ignored) {}
    }

    private static String getAppName(Context context, String pkg) {
        try {
            return context.getPackageManager().getApplicationLabel(
                    context.getPackageManager().getApplicationInfo(pkg, 0)).toString();
        } catch (Exception e) {
            return pkg;
        }
    }
}
