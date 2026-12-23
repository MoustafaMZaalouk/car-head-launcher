package com.moustafazaalouk.carlauncher;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** View helpers. Every colour, size and radius comes from {@link Theme} and {@link Tokens}. */
public final class Ui {

    private static Theme theme;

    private Ui() {
    }

    /** Each screen calls this once before building, so cards get the right hairline colour. */
    public static void theme(Theme value) {
        theme = value;
    }

    public static int dp(Context c, float value) {
        return Math.round(value * c.getResources().getDisplayMetrics().density);
    }

    public static GradientDrawable card(Context c, int fill, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(fill);
        d.setCornerRadius(dp(c, radiusDp));
        if (theme != null) {
            d.setStroke(Math.max(1, dp(c, Tokens.HAIRLINE_DP)), theme.hairline);
        }
        return d;
    }

    public static GradientDrawable accentCard(Context c, int fill, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(fill);
        d.setCornerRadius(dp(c, radiusDp));
        return d;
    }

    public static TextView text(Context c, CharSequence value, float sp, int color, boolean display) {
        TextView t = new TextView(c);
        t.setText(value);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(Tokens.typeface(c, display, false));
        t.setIncludeFontPadding(false);
        t.setLineSpacing(0f, 1.05f);
        return t;
    }

    public static TextView strong(Context c, CharSequence value, float sp, int color) {
        TextView t = text(c, value, sp, color, false);
        t.setTypeface(Tokens.typeface(c, false, true));
        return t;
    }

    public static TextView label(Context c, CharSequence value, int color) {
        TextView t = text(c, value, Tokens.LABEL, color, false);
        t.setAllCaps(!Prefs.isRtl(c));
        // Letter spacing breaks Arabic letter joining, so it stays off in RTL.
        t.setLetterSpacing(Prefs.isRtl(c) ? 0f : 0.08f);
        return t;
    }

    public static ImageButton key(Context c, int drawableRes, CharSequence description,
                                  int tint, View.OnClickListener listener) {
        ImageButton b = new ImageButton(c);
        b.setImageResource(drawableRes);
        b.setContentDescription(description);
        b.setBackground(card(c, theme == null ? 0xFF141A20 : theme.surfaceAlt, Tokens.R_SMALL));
        b.setColorFilter(tint);
        b.setScaleType(ImageView.ScaleType.CENTER);
        b.setPadding(dp(c, Tokens.S3), dp(c, Tokens.S3), dp(c, Tokens.S3), dp(c, Tokens.S3));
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

    public static void ellipsize(TextView view) {
        view.setMaxLines(1);
        view.setEllipsize(TextUtils.TruncateAt.END);
    }
}
