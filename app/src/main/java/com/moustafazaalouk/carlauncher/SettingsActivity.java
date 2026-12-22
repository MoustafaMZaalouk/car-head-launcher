package com.moustafazaalouk.carlauncher;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** Everything the launcher can be told: language, clock, projection app, default home. */
public class SettingsActivity extends Activity {

    public static final String EXTRA_PICK_PROJECTION = "pick_projection";

    private Resources res;
    private LinearLayout content;
    private LinearLayout languageRow;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        res = Prefs.resources(this);
        setContentView(buildRoot());
        if (getIntent() != null && getIntent().getBooleanExtra(EXTRA_PICK_PROJECTION, false)) {
            showProjectionPicker();
        }
    }

    private View buildRoot() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(res.getColor(R.color.bg));
        scroll.setLayoutDirection(Prefs.isRtl(this) ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);

        content = Ui.column(this);
        int pad = Ui.dp(this, 24);
        content.setPadding(pad, Ui.dp(this, 20), pad, Ui.dp(this, 24));
        scroll.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        content.addView(buildTitle());
        content.addView(buildLanguageCard());
        content.addView(buildClockCard());
        content.addView(buildProjectionCard());
        content.addView(buildHomeCard());

        TextView version = Ui.text(this, res.getString(R.string.version, versionName()), 13f,
                res.getColor(R.color.text_muted), false);
        version.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams versionLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        versionLp.topMargin = Ui.dp(this, 18);
        content.addView(version, versionLp);
        return scroll;
    }

    private String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "0.1.0";
        }
    }

    private View buildTitle() {
        LinearLayout row = Ui.row(this);
        TextView title = Ui.text(this, res.getString(R.string.settings), 34f,
                res.getColor(R.color.text), true);
        row.addView(title, Ui.weighted(ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView done = Ui.text(this, res.getString(R.string.done), 17f,
                res.getColor(R.color.bg), false);
        done.setGravity(Gravity.CENTER);
        done.setBackground(Ui.card(this, res.getColor(R.color.accent), 16f));
        done.setPadding(Ui.dp(this, 22), Ui.dp(this, 10), Ui.dp(this, 22), Ui.dp(this, 10));
        done.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        row.addView(done);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(this, 20);
        row.setLayoutParams(lp);
        return row;
    }

    private LinearLayout card() {
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.card(this, res.getColor(R.color.surface), 22f));
        int p = Ui.dp(this, 20);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(this, 14);
        card.setLayoutParams(lp);
        return card;
    }

    private View buildLanguageCard() {
        LinearLayout card = card();
        card.addView(Ui.label(this, res.getString(R.string.language), 13f,
                res.getColor(R.color.text_muted)));

        languageRow = Ui.row(this);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.topMargin = Ui.dp(this, 14);
        card.addView(languageRow, rowLp);

        addLanguageOption("", res.getString(R.string.language_system));
        addLanguageOption("ar", res.getString(R.string.arabic));
        addLanguageOption("en", res.getString(R.string.english));
        refreshLanguageRow();
        return card;
    }

    private void addLanguageOption(final String code, String text) {
        final TextView option = Ui.text(this, text, 17f, res.getColor(R.color.text), false);
        option.setGravity(Gravity.CENTER);
        option.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14));
        option.setTag(code);
        option.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Prefs.setLanguage(SettingsActivity.this, code);
                recreate();
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMarginEnd(Ui.dp(this, 8));
        languageRow.addView(option, lp);
    }

    private void refreshLanguageRow() {
        if (languageRow == null) return;
        String current = Prefs.language(this);
        for (int i = 0; i < languageRow.getChildCount(); i++) {
            TextView option = (TextView) languageRow.getChildAt(i);
            Object tag = option.getTag();
            boolean selected = tag != null && tag.toString().equals(current);
            if (selected) {
                option.setBackground(Ui.card(this, res.getColor(R.color.accent_dim), 16f));
                option.setTextColor(res.getColor(R.color.accent));
            } else {
                option.setBackground(Ui.card(this, res.getColor(R.color.surface_pressed), 16f));
                option.setTextColor(res.getColor(R.color.text_muted));
            }
        }
    }

    private View buildClockCard() {
        LinearLayout card = card();
        LinearLayout row = Ui.row(this);
        TextView label = Ui.text(this, res.getString(R.string.clock_24h), 18f,
                res.getColor(R.color.text), false);
        row.addView(label, Ui.weighted(ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Switch toggle = new Switch(this);
        toggle.setChecked(Prefs.clock24(this));
        toggle.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                Prefs.setClock24(SettingsActivity.this, isChecked);
            }
        });
        row.addView(toggle);
        card.addView(row);
        return card;
    }

    private View buildProjectionCard() {
        LinearLayout card = card();
        card.addView(Ui.label(this, res.getString(R.string.projection_pick), 13f,
                res.getColor(R.color.text_muted)));

        PackageManager pm = getPackageManager();
        String pkg = Projection.resolvePackage(this, pm,
                AppEntry.load(this, pm, Prefs.locale(this)));
        String name = pkg == null ? res.getString(R.string.projection_none)
                : AppEntry.labelOf(pm, pkg);
        TextView value = Ui.text(this, name, 22f, res.getColor(R.color.text), false);
        LinearLayout.LayoutParams valueLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        valueLp.topMargin = Ui.dp(this, 8);
        card.addView(value, valueLp);
        card.addView(Ui.text(this, res.getString(R.string.projection_pick_hint), 14f,
                res.getColor(R.color.text_muted), false));
        card.setClickable(true);
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showProjectionPicker();
            }
        });
        return card;
    }

    private void showProjectionPicker() {
        PackageManager pm = getPackageManager();
        final List<AppEntry> all = AppEntry.load(this, pm, Prefs.locale(this));
        final List<AppEntry> ordered = new ArrayList<>();
        for (AppEntry app : all) {
            if (Projection.looksLikeProjection(app.packageName, app.label)) ordered.add(app);
        }
        for (AppEntry app : all) {
            if (!ordered.contains(app)) ordered.add(app);
        }

        final String[] labels = new String[ordered.size() + 1];
        labels[0] = res.getString(R.string.language_system);
        for (int i = 0; i < ordered.size(); i++) {
            labels[i + 1] = ordered.get(i).label;
        }
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(R.string.projection_pick)
                .setItems(labels, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which == 0) {
                            Prefs.setProjectionPackage(SettingsActivity.this, null);
                        } else {
                            Prefs.setProjectionPackage(SettingsActivity.this,
                                    ordered.get(which - 1).packageName);
                        }
                        recreate();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private View buildHomeCard() {
        LinearLayout card = card();
        card.addView(Ui.text(this, res.getString(R.string.set_home), 18f,
                res.getColor(R.color.text), false));
        TextView hint = Ui.text(this, res.getString(R.string.set_home_hint), 14f,
                res.getColor(R.color.text_muted), false);
        LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hintLp.topMargin = Ui.dp(this, 6);
        card.addView(hint, hintLp);
        card.setClickable(true);
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openHomeChooser();
            }
        });
        return card;
    }

    private void openHomeChooser() {
        try {
            Intent chooser = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN,
                    Intent.CATEGORY_HOME);
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(chooser);
        } catch (Exception e) {
            try {
                startActivity(new Intent(android.provider.Settings.ACTION_HOME_SETTINGS));
            } catch (Exception inner) {
                Toast.makeText(this, R.string.set_home_hint, Toast.LENGTH_LONG).show();
            }
        }
    }
}
