package com.self.focuslock;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        int mins = intent.getIntExtra("mins", 25);
        if (mins <= 0) mins = 25;

        LockManager.startLock(context, mins);

        int days = intent.getIntExtra("days", 0);
        if (days > 0) {
            int hour = intent.getIntExtra("hour", 22);
            int minute = intent.getIntExtra("minute", 0);
            int requestCode = intent.getIntExtra("requestCode", 1001);
            ScheduleManager.scheduleAlarm(context, hour, minute, mins, days, requestCode);
        }
    }
}
