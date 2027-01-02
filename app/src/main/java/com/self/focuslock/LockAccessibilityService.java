package com.self.focuslock;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;

public class LockAccessibilityService extends AccessibilityService {
    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;

        CharSequence pkg = event.getPackageName();
        if (pkg == null) return;
        String name = pkg.toString();

        // 先交给单应用限时模块判断
        AppLimitEngine.onForegroundChanged(this, name);

        if (!LockManager.isLocked()) return;

        if (name.equals(getPackageName())) return;

        if (WhitelistManager.isAllowedDuringLock(this, name)) {
            LockManager.stopOverlay();
            return;
        }

        try {
            LockManager.startOverlay(this);
        } catch (Exception ignored) {}
    }

    @Override
    public void onInterrupt() {
    }
}
