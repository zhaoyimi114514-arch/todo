package com.self.focuslock;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class UiHelper {

    public static final int COLOR_BG_DARK = 0xFF070B14;
    public static final int COLOR_BG_MID = 0xFF101A2E;
    public static final int COLOR_GLASS_STROKE = 0x55FFFFFF;
    public static final int COLOR_TEXT_MAIN = 0xFFFFFFFF;
    public static final int COLOR_TEXT_SUB = 0xB3FFFFFF;
    public static final int COLOR_ACCENT = 0xFF5AC8FA;
    public static final int COLOR_ACCENT_DARK = 0xFF2F7FD8;

    public static int dp(Context context, int v) {
        return (int) (v * context.getResources().getDisplayMetrics().density + 0.5f);
    }

    public static GradientDrawable makeLiquidBackground() {
        GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{COLOR_BG_DARK, COLOR_BG_MID, 0xFF0B1322});
        gd.setCornerRadius(0);
        return gd;
    }

    public static LinearLayout makeGlassCard(Context context) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(context, 20), dp(context, 18), dp(context, 20), dp(context, 20));

        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{0x33FFFFFF, 0x14FFFFFF});
        bg.setCornerRadius(dp(context, 24));
        bg.setStroke(dp(context, 1), COLOR_GLASS_STROKE);
        card.setBackground(bg);
        card.setElevation(dp(context, 4));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(context, 18));
        card.setLayoutParams(lp);
        return card;
    }

    public static TextView makeCardTitle(Context context, String text) {
        TextView tv = new TextView(context);
        tv.setText(text);
        tv.setTextColor(COLOR_TEXT_MAIN);
        tv.setTextSize(16);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(0, 0, 0, dp(context, 12));
        return tv;
    }

    public static GradientDrawable makeInputBackground(Context context) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(0x22000000);
        gd.setCornerRadius(dp(context, 16));
        gd.setStroke(dp(context, 1), 0x44FFFFFF);
        return gd;
    }

    public static Button makeGlassButton(Context context, String text, boolean primary) {
        Button b = new Button(context);
        b.setText(text);
        b.setTextSize(15);
        b.setAllCaps(false);
        b.setTextColor(COLOR_TEXT_MAIN);
        b.setTypeface(Typeface.DEFAULT_BOLD);

        GradientDrawable gd;
        if (primary) {
            gd = new GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[]{COLOR_ACCENT, COLOR_ACCENT_DARK});
            gd.setCornerRadius(dp(context, 28));
            gd.setStroke(dp(context, 1), 0x66FFFFFF);
        } else {
            gd = new GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    new int[]{0x30FFFFFF, 0x18FFFFFF});
            gd.setCornerRadius(dp(context, 28));
            gd.setStroke(dp(context, 1), 0x44FFFFFF);
        }
        b.setBackground(gd);
        b.setElevation(dp(context, 2));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(context, 52));
        lp.setMargins(0, dp(context, 10), 0, 0);
        b.setLayoutParams(lp);
        return b;
    }
}
