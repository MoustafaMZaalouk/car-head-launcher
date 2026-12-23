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
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** Everything the launcher can be told. Every control writes a preference and rebuilds the screen. */
public class SettingsActivity extends Activity {

    public static final String EXTRA_PICK_PROJECTION = "pick_projection";

    private Theme theme;
    private Resources res;
    private LinearLayout content;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        theme = Theme.of(this);
        Ui.theme(theme);
        res = Prefs.resources(this);
        setContentView(buildRoot());
        hideSystemUi();
        if (getIntent() != null && getIntent().getBooleanExtra(EXTRA_PICK_PROJECTION, false)) {
            showProjectionPicker();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideSystemUi();
    }

    private void hideSystemUi() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    private View buildRoot() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(theme.bg);
        scroll.setLayoutDirection(Prefs.isRtl(this) ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);

        content = Ui.column(this);
        int pad = Ui.dp(this, 24);
        content.setPadding(pad, Ui.dp(this, 16), pad, Ui.dp(this, 24));
        scroll.addView(content, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        content.addView(buildTitle());
        content.addView(buildLanguageCard());
        content.addView(buildAppearanceCard());
        content.addView(buildTogglesCard());
        content.addView(buildMediaCard());
        content.addView(buildProjectionCard());
        content.addView(buildHomeCard());

        TextView version = Ui.text(this, res.getString(R.string.version, versionName()), 12f,
                theme.muted, false);
        version.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout.LayoutParams versionLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        versionLp.topMargin = Ui.dp(this, 16);
        content.addView(version, versionLp);
        return scroll;
    }

    private String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "0.2.0";
        }
    }

    private View buildTitle() {
        LinearLayout row = Ui.row(this);
        row.addView(Ui.text(this, res.getString(R.string.settings), Tokens.TITLE, theme.text, true),
                Ui.weighted(ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView done = Ui.text(this, res.getString(R.string.done), Tokens.BODY, theme.bg, false);
        done.setGravity(Gravity.CENTER);
        done.setBackground(Ui.card(this, theme.accent, 12f));
        done.setPadding(Ui.dp(this, 20), Ui.dp(this, 8), Ui.dp(this, 20), Ui.dp(this, 8));
        done.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        row.addView(done);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(this, 16);
        row.setLayoutParams(lp);
        return row;
    }

    private LinearLayout card(int labelRes) {
        LinearLayout card = Ui.column(this);
        card.setBackground(Ui.card(this, theme.surface, 20f));
        int p = Ui.dp(this, 16);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(this, 8);
        card.setLayoutParams(lp);
        if (labelRes != 0) {
            card.addView(Ui.label(this, res.getString(labelRes), theme.muted));
        }
        return card;
    }

    private LinearLayout segmentedRow() {
        LinearLayout row = Ui.row(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 8);
        row.setLayoutParams(lp);
        return row;
    }

    private TextView option(String text, boolean selected, View.OnClickListener listener) {
        TextView t = Ui.text(this, text, Tokens.BODY, selected ? theme.accent : theme.muted, false);
        t.setGravity(Gravity.CENTER);
        t.setBackground(Ui.card(this, selected ? theme.accentDim : theme.surfaceAlt, 12f));
        t.setPadding(Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12));
        t.setOnClickListener(listener);
        return t;
    }

    private View buildLanguageCard() {
        LinearLayout card = card(R.string.language);
        LinearLayout row = segmentedRow();
        String current = Prefs.language(this);
        row.addView(option(res.getString(R.string.language_system), current.isEmpty(),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Prefs.setLanguage(SettingsActivity.this, "");
                        recreate();
                    }
                }), weight());
        row.addView(option(res.getString(R.string.arabic), "ar".equals(current),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Prefs.setLanguage(SettingsActivity.this, "ar");
                        recreate();
                    }
                }), weight());
        row.addView(option(res.getString(R.string.english), "en".equals(current),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Prefs.setLanguage(SettingsActivity.this, "en");
                        recreate();
                    }
                }), weight());
        card.addView(row);
        return card;
    }

    private LinearLayout.LayoutParams weight() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMarginEnd(Ui.dp(this, 4));
        return lp;
    }

    private View buildAppearanceCard() {
        LinearLayout card = card(R.string.theme);
        LinearLayout row = segmentedRow();
        row.addView(option(res.getString(R.string.theme_dark), Prefs.darkTheme(this),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Prefs.setDarkTheme(SettingsActivity.this, true);
                        recreate();
                    }
                }), weight());
        row.addView(option(res.getString(R.string.theme_light), !Prefs.darkTheme(this),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Prefs.setDarkTheme(SettingsActivity.this, false);
                        recreate();
                    }
                }), weight());
        card.addView(row);

        card.addView(Ui.label(this, res.getString(R.string.layout), theme.muted));
        LinearLayout layouts = segmentedRow();
        final String[] names = {
                res.getString(R.string.layout_cards),
                res.getString(R.string.layout_tiles),
                res.getString(R.string.layout_focus)
        };
        int currentLayout = Prefs.layoutStyle(this);
        for (int i = 0; i < names.length; i++) {
            final int style = i;
            layouts.addView(option(names[i], i == currentLayout, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Prefs.setLayoutStyle(SettingsActivity.this, style);
                    recreate();
                }
            }), weight());
        }
        card.addView(layouts);

        LinearLayout.LayoutParams accentLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        accentLp.topMargin = Ui.dp(this, Tokens.S4);
        TextView accentLabel = Ui.label(this, res.getString(R.string.accent), theme.muted);
        card.addView(accentLabel, accentLp);
        LinearLayout swatches = Ui.row(this);
        LinearLayout.LayoutParams swatchLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        swatchLp.topMargin = Ui.dp(this, 8);
        swatches.setLayoutParams(swatchLp);
        int current = Prefs.accent(this);
        for (int i = 0; i < Theme.accentCount(); i++) {
            final int index = i;
            View dot = new View(this);
            dot.setBackground(Ui.card(this, Theme.accentAt(i), 20f));
            dot.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Prefs.setAccent(SettingsActivity.this, index);
                    recreate();
                }
            });
            LinearLayout.LayoutParams dotLp = Ui.lp(Ui.dp(this, 32), Ui.dp(this, 32));
            dotLp.setMarginEnd(Ui.dp(this, 8));
            if (i == current) {
                dot.setAlpha(1f);
                dot.setScaleX(1.15f);
                dot.setScaleY(1.15f);
            } else {
                dot.setAlpha(0.55f);
            }
            swatches.addView(dot, dotLp);
        }
        card.addView(swatches);
        return card;
    }

    private View buildTogglesCard() {
        LinearLayout card = card(0);
        card.addView(switchRow(R.string.clock_24h, Prefs.clock24(this),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        Prefs.setClock24(SettingsActivity.this, isChecked);
                    }
                }));
        card.addView(switchRow(R.string.dashboard, Prefs.dashboard(this),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        Prefs.setDashboard(SettingsActivity.this, isChecked);
                    }
                }));
        card.addView(Ui.text(this, res.getString(R.string.dashboard_hint), Tokens.CAPTION, theme.muted, false));
        return card;
    }

    private View switchRow(int labelRes, boolean checked,
                           CompoundButton.OnCheckedChangeListener listener) {
        LinearLayout row = Ui.row(this);
        row.addView(Ui.text(this, res.getString(labelRes), Tokens.BODY, theme.text, false),
                Ui.weighted(ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Switch toggle = new Switch(this);
        toggle.setChecked(checked);
        toggle.setOnCheckedChangeListener(listener);
        row.addView(toggle);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(this, 4);
        row.setLayoutParams(lp);
        return row;
    }

    private View buildMediaCard() {
        LinearLayout card = card(R.string.media_access);
        boolean granted = Media.hasAccess(this);
        TextView value = Ui.text(this,
                res.getString(granted ? R.string.media_granted : R.string.media_access_hint),
                15f, granted ? theme.accent : theme.text, false);
        LinearLayout.LayoutParams valueLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        valueLp.topMargin = Ui.dp(this, 8);
        card.addView(value, valueLp);
        card.setClickable(true);
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    startActivity(Media.accessSettingsIntent());
                } catch (Exception e) {
                    Toast.makeText(SettingsActivity.this, R.string.media_access,
                            Toast.LENGTH_LONG).show();
                }
            }
        });
        return card;
    }

    private View buildProjectionCard() {
        LinearLayout card = card(R.string.projection_pick);
        PackageManager pm = getPackageManager();
        String pkg = Projection.resolvePackage(this, pm,
                AppEntry.load(this, pm, Prefs.locale(this)));
        String name = pkg == null ? res.getString(R.string.projection_none)
                : AppEntry.labelOf(pm, pkg);
        TextView value = Ui.text(this, name, Tokens.HEADING, theme.text, false);
        LinearLayout.LayoutParams valueLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        valueLp.topMargin = Ui.dp(this, 8);
        card.addView(value, valueLp);
        card.addView(Ui.text(this, res.getString(R.string.projection_pick_hint), 12f,
                theme.muted, false));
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
        LinearLayout card = card(0);
        card.addView(Ui.text(this, res.getString(R.string.set_home), Tokens.BODY, theme.text, false));
        TextView hint = Ui.text(this, res.getString(R.string.set_home_hint), Tokens.CAPTION, theme.muted, false);
        LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hintLp.topMargin = Ui.dp(this, 4);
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
