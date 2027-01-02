package com.self.focuslock;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONArray;

import java.util.Calendar;

public class ScheduleManager {

    public static void add(Context context, int hour, int minute, int lockMinutes, boolean repeatDaily) {
        SharedPreferences sp = context.getSharedPreferences("schedules", Context.MODE_PRIVATE);
        JSONArray arr = new JSONArray();
        try {
            arr = new JSONArray(sp.getString("list", "[]"));
        } catch (Exception ignored) {}

        arr.put(hour + ":" + minute + ":" + lockMinutes + ":" + (repeatDaily ? 1 : 0));
        sp.edit().putString("list", arr.toString()).apply();

        scheduleAlarm(context, hour, minute, lockMinutes, repeatDaily, arr.length() + 1000);
    }

    public static void scheduleAlarm(Context context, int hour, int minute, int lockMinutes, boolean repeatDaily, int requestCode) {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, hour);
        cal.set(Calendar.MINUTE, minute);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (cal.getTimeInMillis() <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_MONTH, 1);
        }

        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.putExtra("mins", lockMinutes);
        intent.putExtra("hour", hour);
        intent.putExtra("minute", minute);
        intent.putExtra("repeat", repeatDaily);
        intent.putExtra("requestCode", requestCode);

        PendingIntent pi = PendingIntent.getBroadcast(
                context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pi);
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pi);
            }
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pi);
        }
    }

    public static void clearAll(Context context) {
        SharedPreferences sp = context.getSharedPreferences("schedules", Context.MODE_PRIVATE);
        sp.edit().putString("list", "[]").apply();

        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        for (int i = 0; i < 50; i++) {
            Intent intent = new Intent(context, AlarmReceiver.class);
            PendingIntent pi = PendingIntent.getBroadcast(
                    context, i + 1000, intent,
                    PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
            if (pi != null) am.cancel(pi);
        }
    }
}
