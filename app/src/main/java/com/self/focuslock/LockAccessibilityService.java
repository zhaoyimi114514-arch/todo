package com.self.focuslock;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;

public class LockAccessibilityService extends AccessibilityService {
    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        if (!LockManager.isLocked()) return;

        CharSequence pkg = event.getPackageName();
        if (pkg == null) return;
        String name = pkg.toString();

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
