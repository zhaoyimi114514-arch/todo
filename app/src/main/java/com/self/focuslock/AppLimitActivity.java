package com.self.focuslock;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

public class AppLimitActivity extends Activity {

    private LinearLayout listContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackground(UiHelper.makeLiquidBackground());

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(UiHelper.dp(this, 32), UiHelper.dp(this, 48),
                UiHelper.dp(this, 32), UiHelper.dp(this, 48));

        // 顶部返回栏
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);

        Button backBtn = UiHelper.makeGlassButton(this, "返回", false);
        LinearLayout.LayoutParams backLp = new LinearLayout.LayoutParams(
                UiHelper.dp(this, 88), UiHelper.dp(this, 42));
        backBtn.setLayoutParams(backLp);
        backBtn.setOnClickListener(v -> finish());
        topBar.addView(backBtn);

        TextView title = new TextView(this);
        title.setText("单应用限时");
        title.setTextColor(UiHelper.COLOR_TEXT_MAIN);
        title.setTextSize(24);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        topBar.addView(title, titleLp);

        // 右侧占位，保证标题居中
        TextView spacer = new TextView(this);
        spacer.setLayoutParams(new LinearLayout.LayoutParams(
                UiHelper.dp(this, 88), UiHelper.dp(this, 42)));
        topBar.addView(spacer);

        root.addView(topBar);

        Button addBtn = UiHelper.makeGlassButton(this, "添加受限 App", true);
        root.addView(addBtn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UiHelper.dp(this, 52)));

        listContainer = new LinearLayout(this);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(listContainer);

        scroll.addView(root);
        setContentView(scroll);

        addBtn.setOnClickListener(v -> AppLimitPicker.show(this, selected -> {
            List<AppLimitManager.LimitItem> current = AppLimitManager.getList(this);
            for (AppLimitManager.LimitItem it : current) {
                if (!selected.contains(it.pkg)) {
                    AppLimitManager.remove(this, it.pkg);
                }
            }
            for (String pkg : selected) {
                if (AppLimitManager.find(this, pkg) == null) {
                    AppLimitManager.setConfig(this, pkg, 5);
                }
            }
            refreshList();
            Toast.makeText(this, "已更新受限 App", Toast.LENGTH_SHORT).show();
        }));

        refreshList();
    }

    @Override
    public void onBackPressed() {
        finish();
    }

    private void refreshList() {
        listContainer.removeAllViews();
        List<AppLimitManager.LimitItem> list = AppLimitManager.getList(this);
        if (list.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("暂无受限应用");
            empty.setTextColor(UiHelper.COLOR_TEXT_SUB);
            empty.setTextSize(14);
            empty.setPadding(0, UiHelper.dp(this, 20), 0, UiHelper.dp(this, 20));
            listContainer.addView(empty);
            return;
        }

        for (AppLimitManager.LimitItem item : list) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(UiHelper.dp(this, 16), UiHelper.dp(this, 14),
                    UiHelper.dp(this, 16), UiHelper.dp(this, 14));

            GradientDrawable bg = new GradientDrawable();
            bg.setColor(0x18FFFFFF);
            bg.setCornerRadius(UiHelper.dp(this, 16));
            bg.setStroke(UiHelper.dp(this, 1), 0x33FFFFFF);
            row.setBackground(bg);

            TextView name = new TextView(this);
            name.setText(getAppName(item.pkg));
            name.setTextColor(UiHelper.COLOR_TEXT_MAIN);
            name.setTextSize(16);
            name.setTypeface(Typeface.DEFAULT_BOLD);
            row.addView(name);

            TextView info = new TextView(this);
            info.setText("每天上限：" + item.dailyLimit + " 次 · 今日已用：" + item.usedCount + " 次");
            info.setTextColor(UiHelper.COLOR_TEXT_SUB);
            info.setTextSize(13);
            info.setPadding(0, UiHelper.dp(this, 4), 0, UiHelper.dp(this, 10));
            row.addView(info);

            LinearLayout btnRow = new LinearLayout(this);
            btnRow.setOrientation(LinearLayout.HORIZONTAL);

            Button edit = UiHelper.makeGlassButton(this, "改次数", false);
            Button del = UiHelper.makeGlassButton(this, "移除", false);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, UiHelper.dp(this, 42), 1);
            blp.setMargins(UiHelper.dp(this, 4), 0, UiHelper.dp(this, 4), 0);
            btnRow.addView(edit, blp);
            btnRow.addView(del, blp);
            row.addView(btnRow);

            edit.setOnClickListener(v -> showEditLimit(item));
            del.setOnClickListener(v -> {
                AppLimitManager.remove(this, item.pkg);
                refreshList();
            });

            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.setMargins(0, UiHelper.dp(this, 10), 0, UiHelper.dp(this, 10));
            listContainer.addView(row, rlp);
        }
    }

    private void showEditLimit(AppLimitManager.LimitItem item) {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setText(String.valueOf(item.dailyLimit));
        input.setGravity(Gravity.CENTER);

        new AlertDialog.Builder(this)
                .setTitle("设置每天最多打开次数")
                .setView(input)
                .setPositiveButton("保存", (d, w) -> {
                    int limit = 1;
                    try {
                        limit = Integer.parseInt(input.getText().toString());
                    } catch (Exception ignored) {}
                    if (limit < 1) limit = 1;
                    AppLimitManager.setConfig(this, item.pkg, limit);
                    refreshList();
                    Toast.makeText(this, "已保存", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private String getAppName(String pkg) {
        try {
            return getPackageManager().getApplicationLabel(
                    getPackageManager().getApplicationInfo(pkg, 0)).toString();
        } catch (Exception e) {
            return pkg;
        }
    }
}
