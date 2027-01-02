package com.self.focuslock;

import android.Manifest;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.accessibility.AccessibilityManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

public class MainActivity extends Activity {

    private TextView whiteSummary;
    private TextView permStatus;
    private LinearLayout scheduleListContainer;
    private CheckBox[] dayBoxes = new CheckBox[7];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 99);
            }
        }

        ScrollView scrollRoot = new ScrollView(this);
        scrollRoot.setFillViewport(true);
        scrollRoot.setBackground(UiHelper.makeLiquidBackground());

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(UiHelper.dp(this, 48), UiHelper.dp(this, 64),
                UiHelper.dp(this, 48), UiHelper.dp(this, 64));

        TextView title = new TextView(this);
        title.setText("专注锁机");
        title.setTextColor(UiHelper.COLOR_TEXT_MAIN);
        title.setTextSize(30);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("zym制");
        subtitle.setTextColor(UiHelper.COLOR_TEXT_SUB);
        subtitle.setTextSize(13);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0, UiHelper.dp(this, 8), 0, UiHelper.dp(this, 28));
        root.addView(subtitle);

        // ================= 立即锁机 =================
        LinearLayout lockCard = UiHelper.makeGlassCard(this);
        lockCard.addView(UiHelper.makeCardTitle(this, "立即锁机"));

        EditText minsInput = new EditText(this);
        minsInput.setText("25");
        minsInput.setTextColor(UiHelper.COLOR_TEXT_MAIN);
        minsInput.setHintTextColor(0x66FFFFFF);
        minsInput.setHint("锁机时长（1-1440分钟）");
        minsInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        minsInput.setGravity(Gravity.CENTER);
        minsInput.setTextSize(24);
        minsInput.setBackground(UiHelper.makeInputBackground(this));
        lockCard.addView(minsInput, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UiHelper.dp(this, 64)));

        Button startBtn = UiHelper.makeGlassButton(this, "开始锁机", true);
        lockCard.addView(startBtn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UiHelper.dp(this, 56)));
        root.addView(lockCard);

        // ================= 白名单 =================
        LinearLayout whiteCard = UiHelper.makeGlassCard(this);
        whiteCard.addView(UiHelper.makeCardTitle(this, "白名单 App"));

        whiteSummary = new TextView(this);
        whiteSummary.setTextColor(UiHelper.COLOR_TEXT_SUB);
        whiteSummary.setTextSize(14);
        whiteSummary.setPadding(0, UiHelper.dp(this, 4), 0, UiHelper.dp(this, 16));
        updateWhiteSummary();
        whiteCard.addView(whiteSummary);

        Button chooseWhiteBtn = UiHelper.makeGlassButton(this, "选择白名单App", false);
        whiteCard.addView(chooseWhiteBtn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UiHelper.dp(this, 52)));
        root.addView(whiteCard);

        // ================= 单应用限时入口 =================
        LinearLayout appLimitCard = UiHelper.makeGlassCard(this);
        appLimitCard.addView(UiHelper.makeCardTitle(this, "单应用限时"));

        Button appLimitBtn = UiHelper.makeGlassButton(this, "管理受限 App", false);
        appLimitCard.addView(appLimitBtn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UiHelper.dp(this, 52)));
        root.addView(appLimitCard);

        // ================= 定时锁机 =================
        LinearLayout scheduleCard = UiHelper.makeGlassCard(this);
        scheduleCard.addView(UiHelper.makeCardTitle(this, "定时锁机"));

        LinearLayout timeRow = new LinearLayout(this);
        timeRow.setOrientation(LinearLayout.HORIZONTAL);
        timeRow.setGravity(Gravity.CENTER);

        EditText hourInput = new EditText(this);
        hourInput.setText("22");
        hourInput.setTextColor(UiHelper.COLOR_TEXT_MAIN);
        hourInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        hourInput.setGravity(Gravity.CENTER);
        hourInput.setTextSize(22);
        hourInput.setBackground(UiHelper.makeInputBackground(this));
        timeRow.addView(hourInput, new LinearLayout.LayoutParams(
                UiHelper.dp(this, 92), UiHelper.dp(this, 56)));

        TextView colon = new TextView(this);
        colon.setText(" : ");
        colon.setTextColor(UiHelper.COLOR_TEXT_MAIN);
        colon.setTextSize(24);
        timeRow.addView(colon);

        EditText minInput = new EditText(this);
        minInput.setText("00");
        minInput.setTextColor(UiHelper.COLOR_TEXT_MAIN);
        minInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        minInput.setGravity(Gravity.CENTER);
        minInput.setTextSize(22);
        minInput.setBackground(UiHelper.makeInputBackground(this));
        timeRow.addView(minInput, new LinearLayout.LayoutParams(
                UiHelper.dp(this, 92), UiHelper.dp(this, 56)));

        scheduleCard.addView(timeRow);

        TextView daysLabel = new TextView(this);
        daysLabel.setText("重复星期（不勾为单次）");
        daysLabel.setTextColor(UiHelper.COLOR_TEXT_SUB);
        daysLabel.setTextSize(12);
        daysLabel.setPadding(0, UiHelper.dp(this, 12), 0, UiHelper.dp(this, 6));
        scheduleCard.addView(daysLabel);

        LinearLayout dayContainer = new LinearLayout(this);
        dayContainer.setOrientation(LinearLayout.VERTICAL);
        dayContainer.setGravity(Gravity.CENTER_HORIZONTAL);

        String[] dayNames = {"一", "二", "三", "四", "五", "六", "日"};
        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.setGravity(Gravity.CENTER);
        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.setGravity(Gravity.CENTER);

        for (int i = 0; i < 7; i++) {
            CheckBox cb = new CheckBox(this);
            cb.setText(dayNames[i]);
            cb.setTextColor(UiHelper.COLOR_TEXT_MAIN);
            cb.setTextSize(13);
            cb.setPadding(0, 0, UiHelper.dp(this, 6), 0);
            cb.setMinWidth(0);
            cb.setMinimumWidth(0);
            cb.setButtonTintList(android.content.res.ColorStateList.valueOf(UiHelper.COLOR_ACCENT));
            dayBoxes[i] = cb;

            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.setMargins(UiHelper.dp(this, 6), 0, UiHelper.dp(this, 6), 0);

            if (i < 4) row1.addView(cb, clp);
            else row2.addView(cb, clp);
        }

        dayContainer.addView(row1);
        dayContainer.addView(row2);
        scheduleCard.addView(dayContainer);

        Button scheduleBtn = UiHelper.makeGlassButton(this, "添加定时锁机", false);
        scheduleCard.addView(scheduleBtn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UiHelper.dp(this, 52)));

        Button scheduleDailyBtn = UiHelper.makeGlassButton(this, "添加每天重复定时", false);
        scheduleCard.addView(scheduleDailyBtn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UiHelper.dp(this, 52)));

        Button clearBtn = UiHelper.makeGlassButton(this, "清空所有定时", false);
        scheduleCard.addView(clearBtn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UiHelper.dp(this, 52)));

        TextView listTitle = new TextView(this);
        listTitle.setText("已添加的定时");
        listTitle.setTextColor(UiHelper.COLOR_TEXT_SUB);
        listTitle.setTextSize(13);
        listTitle.setPadding(0, UiHelper.dp(this, 16), 0, UiHelper.dp(this, 8));
        scheduleCard.addView(listTitle);

        scheduleListContainer = new LinearLayout(this);
        scheduleListContainer.setOrientation(LinearLayout.VERTICAL);
        scheduleCard.addView(scheduleListContainer);

        refreshScheduleList();
        root.addView(scheduleCard);

        // ================= 权限设置 =================
        LinearLayout permCard = UiHelper.makeGlassCard(this);
        permCard.addView(UiHelper.makeCardTitle(this, "权限设置"));

        permStatus = new TextView(this);
        permStatus.setTextColor(UiHelper.COLOR_TEXT_SUB);
        permStatus.setTextSize(13);
        permStatus.setPadding(0, 0, 0, UiHelper.dp(this, 12));
        refreshPermStatus();
        permCard.addView(permStatus);

        Button overlayBtn = UiHelper.makeGlassButton(this, "申请悬浮窗权限", false);
        permCard.addView(overlayBtn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UiHelper.dp(this, 52)));

        Button accBtn = UiHelper.makeGlassButton(this, "申请无障碍权限", false);
        permCard.addView(accBtn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UiHelper.dp(this, 52)));

        Button exactBtn = UiHelper.makeGlassButton(this, "申请精确闹钟权限", false);
        permCard.addView(exactBtn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UiHelper.dp(this, 52)));

        Button batteryBtn = UiHelper.makeGlassButton(this, "申请忽略电池优化", false);
        permCard.addView(batteryBtn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UiHelper.dp(this, 52)));

        Button autoStartBtn = UiHelper.makeGlassButton(this, "去开自启动/后台白名单", false);
        permCard.addView(autoStartBtn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UiHelper.dp(this, 52)));

        Button appDetailsBtn = UiHelper.makeGlassButton(this, "打开应用详情设置", false);
        permCard.addView(appDetailsBtn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UiHelper.dp(this, 52)));

        Button bootTipBtn = UiHelper.makeGlassButton(this, "说明：杀后台保活要开哪些", false);
        permCard.addView(bootTipBtn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, UiHelper.dp(this, 52)));

        root.addView(permCard);

        scrollRoot.addView(root);
        setContentView(scrollRoot);

        chooseWhiteBtn.setOnClickListener(v -> WhitelistManager.showPicker(this, this::updateWhiteSummary));
        appLimitBtn.setOnClickListener(v -> startActivity(new Intent(this, AppLimitActivity.class)));

        overlayBtn.setOnClickListener(v -> PermissionHelper.requestOverlay(this));
        accBtn.setOnClickListener(v -> PermissionHelper.openAccessibility(this));
        exactBtn.setOnClickListener(v -> PermissionHelper.requestExactAlarm(this));
        batteryBtn.setOnClickListener(v -> PermissionHelper.requestIgnoreBattery(this));
        autoStartBtn.setOnClickListener(v -> PermissionHelper.openAutoStart(this));
        appDetailsBtn.setOnClickListener(v -> PermissionHelper.openAppDetails(this));

        bootTipBtn.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("杀后台保活说明")
                .setMessage("要让杀后台后仍有效果，请在系统里手动开启：\n\n"
                        + "1. 允许自启动 / 允许后台活动\n"
                        + "2. 电池优化设为无限制\n"
                        + "3. 最近任务里给本应用加锁\n"
                        + "4. 允许后台弹出界面 / 锁屏显示\n"
                        + "5. 无障碍服务保持开启\n\n"
                        + "不同品牌入口名字不同，可点“去开自启动/后台白名单”或“打开应用详情设置”去找。")
                .setPositiveButton("知道了", null)
                .show());

        startBtn.setOnClickListener(v -> {
            int mins = parseMins(minsInput, true);
            if (!PermissionHelper.hasOverlay(this)) {
                askPermission("需要悬浮窗权限才能锁机，是否去开启？",
                        () -> PermissionHelper.requestOverlay(this));
                return;
            }
            LockManager.startLock(this, mins);
        });

        scheduleBtn.setOnClickListener(v -> {
            if (!ensureOverlayForSchedule()) return;
            int daysMask = getSelectedDaysMask();
            addSchedule(hourInput, minInput, minsInput, daysMask);
        });

        scheduleDailyBtn.setOnClickListener(v -> {
            if (!ensureOverlayForSchedule()) return;
            addSchedule(hourInput, minInput, minsInput, 127);
        });

        clearBtn.setOnClickListener(v -> {
            ScheduleManager.clearAll(this);
            refreshScheduleList();
            Toast.makeText(this, "已清空所有定时", Toast.LENGTH_SHORT).show();
        });
    }

    private int getSelectedDaysMask() {
        int mask = 0;
        int[] bits = {
                ScheduleManager.DAY_MON,
                ScheduleManager.DAY_TUE,
                ScheduleManager.DAY_WED,
                ScheduleManager.DAY_THU,
                ScheduleManager.DAY_FRI,
                ScheduleManager.DAY_SAT,
                ScheduleManager.DAY_SUN
        };
        for (int i = 0; i < 7; i++) {
            if (dayBoxes[i] != null && dayBoxes[i].isChecked()) mask |= bits[i];
        }
        return mask;
    }

    private void refreshScheduleList() {
        scheduleListContainer.removeAllViews();
        List<ScheduleManager.ScheduleItem> list = ScheduleManager.getList(this);

        if (list.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("暂无定时");
            empty.setTextColor(UiHelper.COLOR_TEXT_SUB);
            empty.setTextSize(13);
            empty.setPadding(0, UiHelper.dp(this, 6), 0, UiHelper.dp(this, 6));
            scheduleListContainer.addView(empty);
            return;
        }

        for (int i = 0; i < list.size(); i++) {
            final int index = i;
            ScheduleManager.ScheduleItem item = list.get(i);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(UiHelper.dp(this, 12), UiHelper.dp(this, 10),
                    UiHelper.dp(this, 12), UiHelper.dp(this, 10));

            GradientDrawable rowBg = new GradientDrawable();
            rowBg.setColor(0x16FFFFFF);
            rowBg.setCornerRadius(UiHelper.dp(this, 14));
            rowBg.setStroke(UiHelper.dp(this, 1), 0x33FFFFFF);
            row.setBackground(rowBg);

            TextView info = new TextView(this);
            info.setText(String.format("%02d:%02d  ·  %d分钟  ·  %s",
                    item.hour, item.minute, item.lockMinutes, item.daysText()));
            info.setTextColor(UiHelper.COLOR_TEXT_MAIN);
            info.setTextSize(14);
            row.addView(info, new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

            Button del = new Button(this);
            del.setText("删除");
            del.setTextSize(12);
            del.setAllCaps(false);
            del.setTextColor(0xFFFF7B7B);
            GradientDrawable delBg = new GradientDrawable();
            delBg.setColor(0x22FF7B7B);
            delBg.setCornerRadius(UiHelper.dp(this, 14));
            delBg.setStroke(UiHelper.dp(this, 1), 0x55FF7B7B);
            del.setBackground(delBg);
            del.setPadding(UiHelper.dp(this, 12), 0, UiHelper.dp(this, 12), 0);
            row.addView(del, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, UiHelper.dp(this, 34)));

            del.setOnClickListener(v -> {
                ScheduleManager.remove(this, index);
                refreshScheduleList();
                Toast.makeText(this, "已删除该定时", Toast.LENGTH_SHORT).show();
            });

            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.setMargins(0, UiHelper.dp(this, 4), 0, UiHelper.dp(this, 4));
            scheduleListContainer.addView(row, rlp);
        }
    }

    private boolean ensureOverlayForSchedule() {
        if (!PermissionHelper.hasOverlay(this)) {
            askPermission("定时到点需要悬浮窗权限才能锁机，是否先去开启？",
                    () -> PermissionHelper.requestOverlay(this));
            return false;
        }
        return true;
    }

    private int parseMins(EditText minsInput, boolean notify) {
        int mins;
        try {
            mins = Integer.parseInt(minsInput.getText().toString());
        } catch (Exception e) {
            mins = 25;
        }
        if (mins <= 0) mins = 1;
        if (mins > LockManager.MAX_MINUTES) {
            mins = LockManager.MAX_MINUTES;
            if (notify) {
                Toast.makeText(this, "最长 1440 分钟（24小时），已自动限制", Toast.LENGTH_LONG).show();
            }
        }
        return mins;
    }

    private void addSchedule(EditText hourInput, EditText minInput,
                             EditText minsInput, int daysMask) {
        int hour, minute;
        try {
            hour = Integer.parseInt(hourInput.getText().toString());
            minute = Integer.parseInt(minInput.getText().toString());
        } catch (Exception e) {
            hour = 22;
            minute = 0;
        }
        if (hour < 0 || hour > 23) hour = 22;
        if (minute < 0 || minute > 59) minute = 0;

        int mins = parseMins(minsInput, false);
        ScheduleManager.add(this, hour, minute, mins, daysMask);
        refreshScheduleList();
        Toast.makeText(this, String.format("已添加定时 %02d:%02d，锁 %d 分钟",
                hour, minute, mins), Toast.LENGTH_LONG).show();
    }

    private void askPermission(String msg, Runnable onPositive) {
        new AlertDialog.Builder(this)
                .setTitle("需要权限")
                .setMessage(msg)
                .setPositiveButton("去开启", (d, w) -> onPositive.run())
                .setNegativeButton("暂不", null)
                .show();
    }

    private boolean isAccessibilityEnabled() {
        AccessibilityManager am = (AccessibilityManager) getSystemService(Context.ACCESSIBILITY_SERVICE);
        if (am == null) return false;
        List<AccessibilityServiceInfo> list = am.getEnabledAccessibilityServiceList(
                AccessibilityServiceInfo.FEEDBACK_ALL_MASK);
        for (AccessibilityServiceInfo info : list) {
            if (info.getResolveInfo() != null
                    && info.getResolveInfo().serviceInfo != null
                    && getPackageName().equals(info.getResolveInfo().serviceInfo.packageName)) {
                return true;
            }
        }
        return false;
    }

    private void refreshPermStatus() {
        StringBuilder sb = new StringBuilder();
        sb.append("悬浮窗：").append(PermissionHelper.hasOverlay(this) ? "已开" : "未开").append("\n");
        sb.append("无障碍：").append(isAccessibilityEnabled() ? "已开" : "未开").append("\n");
        sb.append("精确闹钟：").append(PermissionHelper.canScheduleExact(this) ? "已开" : "未开").append("\n");
        sb.append("电池优化白名单：").append(PermissionHelper.isIgnoringBattery(this) ? "已开" : "未开").append("\n");
        sb.append("自启动/后台：需按厂商手动确认");
        permStatus.setText(sb.toString());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshPermStatus();
        updateWhiteSummary();
        refreshScheduleList();
    }

    private void updateWhiteSummary() {
        List<String> list = WhitelistManager.getList(this);
        if (list.isEmpty()) {
            whiteSummary.setText("未选择白名单");
        } else {
            whiteSummary.setText("已选 " + list.size() + " 个白名单 App");
        }
    }
}
