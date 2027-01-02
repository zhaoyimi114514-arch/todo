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

    public static final int DAY_MON = 1;
    public static final int DAY_TUE = 2;
    public static final int DAY_WED = 4;
    public static final int DAY_THU = 8;
    public static final int DAY_FRI = 16;
    public static final int DAY_SAT = 32;
    public static final int DAY_SUN = 64;

    public static class ScheduleItem {
        public int hour;
        public int minute;
        public int lockMinutes;
        public int days; // 0=单次, 1..127=星期掩码

        public ScheduleItem(int hour, int minute, int lockMinutes, int days) {
            this.hour = hour;
            this.minute = minute;
            this.lockMinutes = lockMinutes;
            this.days = days;
        }

        public String toStorage() {
            return hour + ":" + minute + ":" + lockMinutes + ":" + days;
        }

        public static ScheduleItem fromStorage(String s) {
            String[] parts = s.split(":");
            if (parts.length < 4) return null;
            try {
                return new ScheduleItem(
                        Integer.parseInt(parts[0]),
                        Integer.parseInt(parts[1]),
                        Integer.parseInt(parts[2]),
                        Integer.parseInt(parts[3])
                );
            } catch (Exception e) {
                return null;
            }
        }

        public String daysText() {
            if (days == 0) return "单次";
            if (days == 127) return "每天";
            StringBuilder sb = new StringBuilder();
            if ((days & DAY_MON) != 0) sb.append("一");
            if ((days & DAY_TUE) != 0) sb.append("二");
            if ((days & DAY_WED) != 0) sb.append("三");
            if ((days & DAY_THU) != 0) sb.append("四");
            if ((days & DAY_FRI) != 0) sb.append("五");
            if ((days & DAY_SAT) != 0) sb.append("六");
            if ((days & DAY_SUN) != 0) sb.append("日");
            return sb.toString();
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

    public static void add(Context context, int hour, int minute, int lockMinutes, int days) {
        List<ScheduleItem> list = getList(context);
        list.add(new ScheduleItem(hour, minute, lockMinutes, days));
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
                    item.days, i + 1000);
        }
    }

    public static void scheduleAlarm(Context context, int hour, int minute,
                                     int lockMinutes, int days, int requestCode) {
        long triggerAt = computeNextTrigger(hour, minute, days);

        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.putExtra("mins", lockMinutes);
        intent.putExtra("hour", hour);
        intent.putExtra("minute", minute);
        intent.putExtra("days", days);
        intent.putExtra("requestCode", requestCode);

        PendingIntent pi = PendingIntent.getBroadcast(
                context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
            }
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi);
        }
    }

    public static long computeNextTrigger(int hour, int minute, int days) {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, hour);
        cal.set(Calendar.MINUTE, minute);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);

        long now = System.currentTimeMillis();

        if (days <= 0) {
            if (cal.getTimeInMillis() <= now) {
                cal.add(Calendar.DAY_OF_MONTH, 1);
            }
            return cal.getTimeInMillis();
        }

        for (int offset = 0; offset < 8; offset++) {
            Calendar test = (Calendar) cal.clone();
            test.add(Calendar.DAY_OF_MONTH, offset);
            int dow = test.get(Calendar.DAY_OF_WEEK);
            int bit = dayOfWeekToBit(dow);
            if ((days & bit) != 0 && test.getTimeInMillis() > now) {
                return test.getTimeInMillis();
            }
        }
        return cal.getTimeInMillis() + 24 * 60 * 60 * 1000L;
    }

    private static int dayOfWeekToBit(int dow) {
        switch (dow) {
            case Calendar.MONDAY: return DAY_MON;
            case Calendar.TUESDAY: return DAY_TUE;
            case Calendar.WEDNESDAY: return DAY_WED;
            case Calendar.THURSDAY: return DAY_THU;
            case Calendar.FRIDAY: return DAY_FRI;
            case Calendar.SATURDAY: return DAY_SAT;
            case Calendar.SUNDAY: return DAY_SUN;
        }
        return 0;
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
