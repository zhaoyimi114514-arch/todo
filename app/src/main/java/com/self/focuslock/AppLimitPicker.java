package com.self.focuslock;

import android.app.Activity;
import android.app.AlertDialog;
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

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AppLimitPicker {

    public interface Callback {
        void onPicked(List<String> selectedPkgs);
    }

    public static void show(Activity activity, Callback callback) {
        PackageManager pm = activity.getPackageManager();
        String selfPkg = activity.getPackageName();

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
        List<Item> all = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        for (ApplicationInfo ai : apps) {
            if (ai.packageName.equals(selfPkg)) continue;
            if (seen.contains(ai.packageName)) continue;

            boolean isLauncher = launcherPkgs.contains(ai.packageName);
            boolean isThirdParty = (ai.flags & ApplicationInfo.FLAG_SYSTEM) == 0;
            if (!isLauncher && !isThirdParty) continue;

            String label;
            try {
                label = pm.getApplicationLabel(ai).toString();
            } catch (Exception e) {
                label = ai.packageName;
            }
            if (label == null || label.trim().isEmpty()) label = ai.packageName;

            seen.add(ai.packageName);
            all.add(new Item(label, ai.packageName));
        }

        Collections.sort(all, Comparator.comparing(a -> a.label.toLowerCase()));

        Set<String> selected = new HashSet<>();
        for (AppLimitManager.LimitItem it : AppLimitManager.getList(activity)) {
            selected.add(it.pkg);
        }

        final List<Item> filtered = new ArrayList<>(all);
        int dp = UiHelper.dp(activity, 1);

        LinearLayout panel = new LinearLayout(activity);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp * 16, dp * 16, dp * 16, dp * 16);
        panel.setBackground(UiHelper.makeLiquidBackground());

        TextView title = new TextView(activity);
        title.setText("选择受限 App");
        title.setTextColor(UiHelper.COLOR_TEXT_MAIN);
        title.setTextSize(20);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(0, 0, 0, dp * 10);
        panel.addView(title);

        EditText search = new EditText(activity);
        search.setHint("搜索应用名");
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
                LinearLayout.LayoutParams.MATCH_PARENT, dp * 400));

        TextView countText = new TextView(activity);
        countText.setTextColor(UiHelper.COLOR_TEXT_SUB);
        countText.setTextSize(12);
        countText.setPadding(0, dp * 6, 0, dp * 6);
        panel.addView(countText);

        LinearLayout btnRow = new LinearLayout(activity);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        Button cancelBtn = UiHelper.makeGlassButton(activity, "取消", false);
        Button okBtn = UiHelper.makeGlassButton(activity, "确定", true);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, dp * 48, 1);
        blp.setMargins(dp * 4, dp * 8, dp * 4, 0);
        btnRow.addView(cancelBtn, blp);
        btnRow.addView(okBtn, blp);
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
                for (Item item : all) {
                    if (q.isEmpty() || item.label.toLowerCase().contains(q)) {
                        filtered.add(item);
                    }
                }

                for (Item item : filtered) {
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

                    TextView name = new TextView(activity);
                    name.setText(item.label);
                    name.setTextColor(UiHelper.COLOR_TEXT_MAIN);
                    name.setTextSize(15);
                    name.setPadding(dp * 4, 0, 0, 0);
                    row.addView(name, new LinearLayout.LayoutParams(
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
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { rebuild.run(); }
        });

        cancelBtn.setOnClickListener(v -> dialog.dismiss());
        okBtn.setOnClickListener(v -> {
            callback.onPicked(new ArrayList<>(selected));
            dialog.dismiss();
        });

        dialog.setOnShowListener(d -> rebuild.run());
        dialog.show();
    }

    private static class Item {
        final String label;
        final String pkg;
        Item(String label, String pkg) {
            this.label = label;
            this.pkg = pkg;
        }
    }
}
