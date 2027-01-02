package com.self.focuslock;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class ScheduleManager {

    public static class ScheduleItem {
        public int hour;
        public int minute;
        public int lockMinutes;
        public boolean repeatDaily;

        public ScheduleItem(int hour, int minute, int lockMinutes, boolean repeatDaily) {
            this.hour = hour;
            this.minute = minute;
            this.lockMinutes = lockMinutes;
            this.repeatDaily = repeatDaily;
        }

        public String toStorage() {
            return hour + ":" + minute + ":" + lockMinutes + ":" + (repeatDaily ? 1 : 0);
        }

        public static ScheduleItem fromStorage(String s) {
            String[] parts = s.split(":");
            if (parts.length < 4) return null;
            try {
                return new ScheduleItem(
                        Integer.parseInt(parts[0]),
                        Integer.parseInt(parts[1]),
                        Integer.parseInt(parts[2]),
                        "1".equals(parts[3])
                );
            } catch (Exception e) {
                return null;
            }
        }
    }

    public static List<ScheduleItem> getList(Context context) {
        List<ScheduleItem> list = new ArrayList<>();
        SharedPreferences sp = context.getSharedPreferences("schedules", Context.MODE_PRIVATE);
        String raw = sp.getString("list", "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                ScheduleItem item = ScheduleItem.fromStorage(arr.getString(i));
                if (item != null) list.add(item);
            }
        } catch (Exception ignored) {}
        return list;
    }

    private static void saveList(Context context, List<ScheduleItem> list) {
        JSONArray arr = new JSONArray();
        for (ScheduleItem item : list) arr.put(item.toStorage());
        context.getSharedPreferences("schedules", Context.MODE_PRIVATE)
                .edit()
                .putString("list", arr.toString())
                .apply();
    }

    public static void add(Context context, int hour, int minute, int lockMinutes, boolean repeatDaily) {
        List<ScheduleItem> list = getList(context);
        list.add(new ScheduleItem(hour, minute, lockMinutes, repeatDaily));
        saveList(context, list);
        rescheduleAll(context, list);
    }

    public static void remove(Context context, int index) {
        List<ScheduleItem> list = getList(context);
        if (index < 0 || index >= list.size()) return;
        list.remove(index);
        saveList(context, list);
        rescheduleAll(context, list);
    }

    public static void clearAll(Context context) {
        saveList(context, new ArrayList<>());
        cancelAllAlarms(context);
    }

    public static void rescheduleAll(Context context, List<ScheduleItem> list) {
        cancelAllAlarms(context);
        for (int i = 0; i < list.size(); i++) {
            ScheduleItem item = list.get(i);
            scheduleAlarm(context, item.hour, item.minute, item.lockMinutes,
                    item.repeatDaily, i + 1000);
        }
    }

    public static void scheduleAlarm(Context context, int hour, int minute,
                                     int lockMinutes, boolean repeatDaily, int requestCode) {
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

    private static void cancelAllAlarms(Context context) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        for (int i = 0; i < 100; i++) {
            Intent intent = new Intent(context, AlarmReceiver.class);
            PendingIntent pi = PendingIntent.getBroadcast(
                    context, i + 1000, intent,
                    PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
            if (pi != null) am.cancel(pi);
        }
    }
}
