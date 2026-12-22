package com.moustafazaalouk.carlauncher;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Small view helpers so the screens stay readable and the styling stays in one place. */
public final class Ui {

    private Ui() {
    }

    public static int dp(Context c, float value) {
        return Math.round(value * c.getResources().getDisplayMetrics().density);
    }

    public static GradientDrawable card(Context c, int color, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(color);
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static TextView text(Context c, CharSequence value, float sp, int color, boolean light) {
        TextView t = new TextView(c);
        t.setText(value);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(Typeface.create(light ? "sans-serif-light" : "sans-serif", Typeface.NORMAL));
        t.setIncludeFontPadding(false);
        return t;
    }

    public static TextView label(Context c, CharSequence value, float sp, int color) {
        TextView t = text(c, value, sp, color, false);
        t.setLetterSpacing(0.06f);
        t.setAllCaps(true);
        return t;
    }

    public static ImageButton key(Context c, int drawableRes, CharSequence description,
                                  int tint, View.OnClickListener listener) {
        ImageButton b = new ImageButton(c);
        b.setImageResource(drawableRes);
        b.setContentDescription(description);
        b.setBackground(card(c, c.getResources().getColor(R.color.surface_pressed), 18f));
        b.setColorFilter(tint);
        b.setScaleType(android.widget.ImageView.ScaleType.CENTER);
        b.setPadding(dp(c, 14), dp(c, 14), dp(c, 14), dp(c, 14));
        b.setOnClickListener(listener);
        return b;
    }

    public static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout.LayoutParams lp(int width, int height) {
        return new LinearLayout.LayoutParams(width, height);
    }

    /** For a horizontal row: takes the leftover width. */
    public static LinearLayout.LayoutParams weighted(int height, float weight) {
        return new LinearLayout.LayoutParams(0, height, weight);
    }

    /** For a vertical column: takes the leftover height. */
    public static LinearLayout.LayoutParams fillWeighted(float weight) {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, weight);
    }

    public static View spacer(Context c, int heightDp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(c, heightDp)));
        return v;
    }
}
