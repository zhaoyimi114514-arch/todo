package com.self.focuslock;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AppLimitManager {

    public static class LimitItem {
        public String pkg;
        public int dailyLimit;
        public int usedCount;
        public String date;

        public LimitItem(String pkg, int dailyLimit, int usedCount, String date) {
            this.pkg = pkg;
            this.dailyLimit = dailyLimit;
            this.usedCount = usedCount;
            this.date = date;
        }
    }

    private static final String PREF = "app_limit";
    private static final String KEY_LIST = "list";

    private static String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
    }

    public static List<LimitItem> getList(Context context) {
        List<LimitItem> list = new ArrayList<>();
        SharedPreferences sp = context.getSharedPreferences(PREF, Context.MODE_PRIVATE);
        String raw = sp.getString(KEY_LIST, "[]");
        String today = today();
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                String pkg = o.optString("pkg");
                int daily = o.optInt("daily", 5);
                int used = o.optInt("used", 0);
                String date = o.optString("date", today);
                if (!today.equals(date)) {
                    used = 0;
                    date = today;
                }
                if (pkg != null && !pkg.isEmpty()) {
                    list.add(new LimitItem(pkg, daily, used, date));
                }
            }
        } catch (Exception ignored) {}
        return list;
    }

    public static void saveList(Context context, List<LimitItem> list) {
        JSONArray arr = new JSONArray();
        String today = today();
        for (LimitItem item : list) {
            try {
                JSONObject o = new JSONObject();
                o.put("pkg", item.pkg);
                o.put("daily", item.dailyLimit);
                o.put("used", item.usedCount);
                o.put("date", today);
                arr.put(o);
            } catch (Exception ignored) {}
        }
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LIST, arr.toString())
                .apply();
    }

    public static LimitItem find(Context context, String pkg) {
        if (pkg == null) return null;
        for (LimitItem item : getList(context)) {
            if (pkg.equals(item.pkg)) return item;
        }
        return null;
    }

    public static void setConfig(Context context, String pkg, int dailyLimit) {
        List<LimitItem> list = getList(context);
        boolean found = false;
        for (LimitItem item : list) {
            if (pkg.equals(item.pkg)) {
                item.dailyLimit = Math.max(1, dailyLimit);
                found = true;
                break;
            }
        }
        if (!found) {
            list.add(new LimitItem(pkg, Math.max(1, dailyLimit), 0, today()));
        }
        saveList(context, list);
    }

    public static void remove(Context context, String pkg) {
        List<LimitItem> list = getList(context);
        List<LimitItem> out = new ArrayList<>();
        for (LimitItem item : list) {
            if (!pkg.equals(item.pkg)) out.add(item);
        }
        saveList(context, out);
    }

    public static void incrementUsed(Context context, String pkg) {
        List<LimitItem> list = getList(context);
        String today = today();
        for (LimitItem item : list) {
            if (pkg.equals(item.pkg)) {
                if (!today.equals(item.date)) {
                    item.usedCount = 0;
                    item.date = today;
                }
                item.usedCount++;
                break;
            }
        }
        saveList(context, list);
    }

    public static int getRemaining(Context context, String pkg) {
        LimitItem item = find(context, pkg);
        if (item == null) return -1;
        return Math.max(0, item.dailyLimit - item.usedCount);
    }
}
