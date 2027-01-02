package com.self.focuslock;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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
        String selfPkg = activity.getPackageName();

        // 先通过 LAUNCHER Intent 拿到桌面上真正能启动的包名
        Set<String> launcherPkgs = new HashSet<>();
        try {
            Intent mainIntent = new Intent(Intent.ACTION_MAIN, null);
            mainIntent.addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> ris = pm.queryIntentActivities(mainIntent, 0);
            for (ResolveInfo ri : ris) {
                if (ri.activityInfo != null && ri.activityInfo.packageName != null) {
                    launcherPkgs.add(ri.activityInfo.packageName);
                }
            }
        } catch (Exception ignored) {}

        List<ApplicationInfo> apps = pm.getInstalledApplications(PackageManager.GET_META_DATA);
        List<AppItem> all = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        for (ApplicationInfo ai : apps) {
            if (ai.packageName.equals(selfPkg)) continue;
            if (seen.contains(ai.packageName)) continue;

            boolean isLauncher = launcherPkgs.contains(ai.packageName);
            boolean isThirdParty = (ai.flags & ApplicationInfo.FLAG_SYSTEM) == 0;

            // 保留：桌面能启动的 App，或第三方应用
            if (!isLauncher && !isThirdParty) continue;

            String label;
            try {
                label = pm.getApplicationLabel(ai).toString();
            } catch (Exception e) {
                label = ai.packageName;
            }
            if (label == null || label.trim().isEmpty()) label = ai.packageName;

            seen.add(ai.packageName);
            all.add(new AppItem(label, ai.packageName));
        }

        Collections.sort(all, Comparator.comparing(a -> a.label.toLowerCase()));

        Set<String> selected = new HashSet<>(getList(activity));
        final List<AppItem> filtered = new ArrayList<>(all);

        int dp = UiHelper.dp(activity, 1);

        LinearLayout panel = new LinearLayout(activity);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp * 16, dp * 16, dp * 16, dp * 16);
        panel.setBackground(UiHelper.makeLiquidBackground());

        TextView title = new TextView(activity);
        title.setText("选择白名单App");
        title.setTextColor(UiHelper.COLOR_TEXT_MAIN);
        title.setTextSize(20);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(0, 0, 0, dp * 10);
        panel.addView(title);

        EditText search = new EditText(activity);
        search.setHint("搜索应用名或包名");
        search.setHintTextColor(0x88FFFFFF);
        search.setTextColor(UiHelper.COLOR_TEXT_MAIN);
        search.setSingleLine(true);
        search.setInputType(InputType.TYPE_CLASS_TEXT);
        search.setTextSize(15);
        search.setBackground(UiHelper.makeInputBackground(activity));
        search.setPadding(dp * 12, dp * 10, dp * 12, dp * 10);
        panel.addView(search, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp * 52));

        ScrollView scroll = new ScrollView(activity);
        LinearLayout itemsContainer = new LinearLayout(activity);
        itemsContainer.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(itemsContainer);
        panel.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp * 420));

        TextView countText = new TextView(activity);
        countText.setTextColor(UiHelper.COLOR_TEXT_SUB);
        countText.setTextSize(12);
        countText.setPadding(0, dp * 6, 0, dp * 6);
        panel.addView(countText);

        LinearLayout btnRow = new LinearLayout(activity);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);

        Button cancelBtn = UiHelper.makeGlassButton(activity, "取消", false);
        Button saveBtn = UiHelper.makeGlassButton(activity, "保存", true);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, dp * 48, 1);
        blp.setMargins(dp * 4, dp * 8, dp * 4, 0);
        btnRow.addView(cancelBtn, blp);
        btnRow.addView(saveBtn, blp);
        panel.addView(btnRow);

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setView(panel)
                .setCancelable(true)
                .create();

        Runnable rebuild = new Runnable() {
            @Override
            public void run() {
                itemsContainer.removeAllViews();
                filtered.clear();
                String q = search.getText().toString().trim().toLowerCase();
                for (AppItem item : all) {
                    if (q.isEmpty()
                            || item.label.toLowerCase().contains(q)
                            || item.pkg.toLowerCase().contains(q)) {
                        filtered.add(item);
                    }
                }

                for (AppItem item : filtered) {
                    LinearLayout row = new LinearLayout(activity);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setPadding(dp * 8, dp * 6, dp * 8, dp * 6);

                    GradientDrawable rowBg = new GradientDrawable();
                    rowBg.setColor(0x14FFFFFF);
                    rowBg.setCornerRadius(dp * 12);
                    rowBg.setStroke(dp, 0x33FFFFFF);
                    row.setBackground(rowBg);

                    CheckBox cb = new CheckBox(activity);
                    cb.setChecked(selected.contains(item.pkg));
                    cb.setOnCheckedChangeListener((buttonView, isChecked) -> {
                        if (isChecked) selected.add(item.pkg);
                        else selected.remove(item.pkg);
                        updateCount();
                    });
                    row.addView(cb);

                    LinearLayout textBox = new LinearLayout(activity);
                    textBox.setOrientation(LinearLayout.VERTICAL);
                    textBox.setPadding(dp * 4, 0, 0, 0);

                    TextView name = new TextView(activity);
                    name.setText(item.label);
                    name.setTextColor(UiHelper.COLOR_TEXT_MAIN);
                    name.setTextSize(15);

                    textBox.addView(name);
                    row.addView(textBox, new LinearLayout.LayoutParams(
                            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

                    row.setOnClickListener(v -> cb.toggle());

                    LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT);
                    rlp.setMargins(0, dp * 4, 0, dp * 4);
                    itemsContainer.addView(row, rlp);
                }

                updateCount();
            }

            private void updateCount() {
                countText.setText("显示 " + filtered.size() + " / 共 " + all.size()
                        + " 个，已选 " + selected.size() + " 个");
            }
        };

        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                rebuild.run();
            }
        });

        cancelBtn.setOnClickListener(v -> dialog.dismiss());

        saveBtn.setOnClickListener(v -> {
            List<String> result = new ArrayList<>(selected);
            save(activity, result);
            if (onSaved != null) onSaved.run();
            Toast.makeText(activity, "已保存 " + result.size() + " 个白名单App", Toast.LENGTH_SHORT).show();
            dialog.dismiss();
        });

        dialog.setOnShowListener(d -> rebuild.run());
        dialog.show();
    }

    private static class AppItem {
        final String label;
        final String pkg;

        AppItem(String label, String pkg) {
            this.label = label;
            this.pkg = pkg;
        }
    }
}
