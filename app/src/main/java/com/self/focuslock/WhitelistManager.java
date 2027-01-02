package com.self.focuslock;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.widget.Toast;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class WhitelistManager {

    private static final String KEY = "whitelist";

    public static void save(Context context, List<String> list) {
        JSONArray arr = new JSONArray();
        for (String s : list) arr.put(s);
        context.getSharedPreferences("settings", Context.MODE_PRIVATE)
                .edit()
                .putString(KEY, arr.toString())
                .apply();
    }

    public static List<String> getList(Context context) {
        List<String> list = new ArrayList<>();
        String raw = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
                .getString(KEY, "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) list.add(arr.getString(i));
        } catch (Exception ignored) {}
        return list;
    }

    public static boolean isWhitelisted(Context context, String pkg) {
        if (pkg == null) return false;
        for (String p : getList(context)) {
            if (p.equals(pkg)) return true;
        }
        return false;
    }

    public static boolean isAllowedDuringLock(Context context, String pkg) {
        if (pkg == null) return false;
        if (isWhitelisted(context, pkg)) return true;

        if (pkg.equals("com.android.systemui")) return true;

        String lower = pkg.toLowerCase();
        if (lower.contains("dialer")
                || lower.contains("incallui")
                || lower.contains("contacts")
                || lower.contains("phone")
                || lower.contains("telephony")
                || lower.contains("calllog")) {
            return true;
        }

        return pkg.equals("com.android.dialer")
                || pkg.equals("com.google.android.dialer")
                || pkg.equals("com.android.contacts")
                || pkg.equals("com.android.incallui")
                || pkg.equals("com.android.phone")
                || pkg.equals("com.hihonor.contacts")
                || pkg.equals("com.coloros.contacts")
                || pkg.equals("com.samsung.android.dialer")
                || pkg.equals("com.samsung.android.contacts")
                || pkg.equals("com.miui.securitycenter");
    }

    public static void showPicker(Activity activity, Runnable onSaved) {
        PackageManager pm = activity.getPackageManager();
        List<ApplicationInfo> apps = pm.getInstalledApplications(PackageManager.GET_META_DATA);
        List<ApplicationInfo> visible = new ArrayList<>();
        String selfPkg = activity.getPackageName();

        for (ApplicationInfo ai : apps) {
            if (ai.packageName.equals(selfPkg)) continue;
            visible.add(ai);
        }

        final List<String> labels = new ArrayList<>();
        final List<String> pkgs = new ArrayList<>();

        for (ApplicationInfo ai : visible) {
            String label;
            try {
                label = pm.getApplicationLabel(ai).toString();
            } catch (Exception e) {
                label = ai.packageName;
            }
            if (label == null || label.trim().isEmpty()) label = ai.packageName;
            labels.add(label);
            pkgs.add(ai.packageName);
        }

        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < visible.size(); i++) order.add(i);
        Collections.sort(order, Comparator.comparing(i -> labels.get(i).toLowerCase()));

        List<String> sortedPkgs = new ArrayList<>();
        CharSequence[] items = new CharSequence[visible.size()];
        for (int i = 0; i < order.size(); i++) {
            int idx = order.get(i);
            String pkg = pkgs.get(idx);
            sortedPkgs.add(pkg);
            items[i] = labels.get(idx) + "\n" + pkg;
        }

        List<String> saved = getList(activity);
        boolean[] checked = new boolean[sortedPkgs.size()];
        for (int i = 0; i < sortedPkgs.size(); i++) {
            checked[i] = saved.contains(sortedPkgs.get(i));
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(activity);
        builder.setTitle("选择白名单App");
        builder.setMultiChoiceItems(items, checked, (dialog, which, isChecked) -> checked[which] = isChecked);
        builder.setPositiveButton("保存", (dialog, which) -> {
            List<String> selected = new ArrayList<>();
            for (int i = 0; i < sortedPkgs.size(); i++) {
                if (checked[i]) selected.add(sortedPkgs.get(i));
            }
            save(activity, selected);
            if (onSaved != null) onSaved.run();
            Toast.makeText(activity, "已保存 " + selected.size() + " 个白名单App", Toast.LENGTH_SHORT).show();
        });
        builder.setNegativeButton("取消", null);
        builder.show();
    }
}
