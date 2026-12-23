package com.moustafazaalouk.carlauncher;

import android.Manifest;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** Bluetooth: turn the radio on, list what is already paired, and ask for an A2DP connection. */
public class BluetoothActivity extends Activity {

    private static final int REQ_CONNECT = 61;
    private static final int REQ_ENABLE = 62;

    private Theme theme;
    private Resources res;
    private LinearLayout list;
    private TextView status;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        theme = Theme.of(this);
        Ui.theme(theme);
        res = Prefs.resources(this);
        setContentView(buildRoot());
        hideSystemUi();
        ensurePermission();
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideSystemUi();
        refresh();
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

    private String connectPermission() {
        return Build.VERSION.SDK_INT >= 31
                ? Manifest.permission.BLUETOOTH_CONNECT
                : Manifest.permission.BLUETOOTH;
    }

    private void ensurePermission() {
        if (Build.VERSION.SDK_INT < 23) return;
        if (checkSelfPermission(connectPermission()) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{connectPermission()}, REQ_CONNECT);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        refresh();
    }

    private View buildRoot() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(theme.bg);
        scroll.setLayoutDirection(Prefs.isRtl(this) ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);

        LinearLayout root = Ui.column(this);
        int pad = Ui.dp(this, 24);
        root.setPadding(pad, Ui.dp(this, 16), pad, Ui.dp(this, 16));
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout header = Ui.row(this);
        header.addView(Ui.text(this, res.getString(R.string.bluetooth), Tokens.TITLE, theme.text, true),
                Ui.weighted(ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView done = Ui.text(this, res.getString(R.string.done), Tokens.BODY, theme.bg, false);
        done.setGravity(Gravity.CENTER);
        done.setBackground(Ui.card(this, theme.accent, Tokens.R_SMALL));
        done.setPadding(Ui.dp(this, 20), Ui.dp(this, 8), Ui.dp(this, 20), Ui.dp(this, 8));
        done.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        header.addView(done);
        LinearLayout.LayoutParams headerLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        headerLp.bottomMargin = Ui.dp(this, 12);
        root.addView(header, headerLp);

        status = Ui.text(this, "", Tokens.BODY, theme.muted, false);
        LinearLayout.LayoutParams statusLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        statusLp.bottomMargin = Ui.dp(this, 12);
        root.addView(status, statusLp);

        list = Ui.column(this);
        root.addView(list);

        TextView settings = Ui.text(this, res.getString(R.string.bt_settings), Tokens.BODY,
                theme.accent, false);
        settings.setPadding(Ui.dp(this, 4), Ui.dp(this, 16), Ui.dp(this, 4), Ui.dp(this, 8));
        settings.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Bt.openSettings(BluetoothActivity.this);
            }
        });
        root.addView(settings);
        return scroll;
    }

    private void refresh() {
        if (list == null) return;
        list.removeAllViews();
        if (!Bt.available()) {
            status.setText(res.getString(R.string.bt_missing));
            return;
        }
        boolean enabled = Bt.enabled();
        status.setText(res.getString(enabled ? R.string.bt_on : R.string.bt_off));
        if (!enabled) {
            TextView turnOn = Ui.text(this, res.getString(R.string.bt_turn_on), Tokens.BODY,
                    theme.bg, false);
            turnOn.setGravity(Gravity.CENTER);
            turnOn.setBackground(Ui.card(this, theme.accent, Tokens.R_SMALL));
            turnOn.setPadding(Ui.dp(this, 20), Ui.dp(this, 10), Ui.dp(this, 20), Ui.dp(this, 10));
            turnOn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    try {
                        startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE),
                                REQ_ENABLE);
                    } catch (Exception e) {
                        Bt.openSettings(BluetoothActivity.this);
                    }
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = Ui.dp(this, 16);
            list.addView(turnOn, lp);
            return;
        }
        List<Bt.Device> devices = new ArrayList<>(Bt.bonded(this));
        if (devices.isEmpty()) {
            list.addView(Ui.text(this, res.getString(R.string.bt_none), Tokens.BODY,
                    theme.muted, false));
            return;
        }
        for (final Bt.Device device : devices) {
            list.addView(deviceRow(device));
        }
    }

    private View deviceRow(final Bt.Device device) {
        LinearLayout row = Ui.row(this);
        row.setBackground(Ui.card(this, theme.surface, Tokens.R_CARD));
        int p = Ui.dp(this, 16);
        row.setPadding(p, p, p, p);
        LinearLayout texts = Ui.column(this);
        texts.setLayoutParams(Ui.weighted(ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        texts.addView(Ui.text(this, device.name, Tokens.HEADING, theme.text, false));
        texts.addView(Ui.text(this, device.address, Tokens.CAPTION, theme.muted, false));
        row.addView(texts);

        TextView connect = Ui.text(this, res.getString(R.string.bt_connect), Tokens.BODY,
                theme.accent, false);
        connect.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        connect.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Bt.connectA2dp(BluetoothActivity.this, device.address);
                Toast.makeText(BluetoothActivity.this, R.string.bt_connecting,
                        Toast.LENGTH_SHORT).show();
            }
        });
        row.addView(connect);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(this, 8);
        row.setLayoutParams(lp);
        return row;
    }
}
