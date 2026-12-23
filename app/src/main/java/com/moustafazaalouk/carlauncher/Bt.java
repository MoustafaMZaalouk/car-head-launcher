package com.moustafazaalouk.carlauncher;

import android.bluetooth.BluetoothA2dp;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothProfile;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Bluetooth state and A2DP connection for the phones already paired with the unit. */
public final class Bt {

    public static final class Device {
        public final String name;
        public final String address;

        Device(String name, String address) {
            this.name = name;
            this.address = address;
        }
    }

    private Bt() {
    }

    public static BluetoothAdapter adapter() {
        try {
            return BluetoothAdapter.getDefaultAdapter();
        } catch (Exception e) {
            return null;
        }
    }

    public static boolean available() {
        return adapter() != null;
    }

    public static boolean enabled() {
        try {
            BluetoothAdapter a = adapter();
            return a != null && a.isEnabled();
        } catch (Exception e) {
            return false;
        }
    }

    public static List<Device> bonded(Context c) {
        List<Device> out = new ArrayList<>();
        try {
            BluetoothAdapter a = adapter();
            if (a == null) return out;
            Set<BluetoothDevice> devices = a.getBondedDevices();
            if (devices == null) return out;
            for (BluetoothDevice d : devices) {
                String name = d.getName();
                out.add(new Device(name == null || name.isEmpty() ? d.getAddress() : name,
                        d.getAddress()));
            }
        } catch (SecurityException ignored) {
            // permission not granted yet
        } catch (Exception ignored) {
            // adapter off
        }
        return out;
    }

    /** Asks the unit to connect A2DP to a paired device; the system may still refuse. */
    public static void connectA2dp(final Context c, final String address) {
        try {
            BluetoothAdapter a = adapter();
            if (a == null) return;
            a.getProfileProxy(c, new BluetoothProfile.ServiceListener() {
                @Override
                public void onServiceConnected(int profile, BluetoothProfile proxy) {
                    try {
                        if (profile == BluetoothProfile.A2DP && proxy instanceof BluetoothA2dp) {
                            BluetoothDevice device = a.getRemoteDevice(address);
                            // connect(BluetoothDevice) is a hidden method on BluetoothA2dp, so it
                            // is called reflectively and the caller falls back to settings when
                            // the platform refuses.
                            try {
                                BluetoothA2dp.class
                                        .getMethod("connect", BluetoothDevice.class)
                                        .invoke(proxy, device);
                            } catch (Exception hiddenApiBlocked) {
                                openSettings(c);
                            }
                        }
                    } catch (Exception ignored) {
                        // system refused
                    }
                }

                @Override
                public void onServiceDisconnected(int profile) {
                    // nothing to clean up
                }
            }, BluetoothProfile.A2DP);
        } catch (Exception ignored) {
            // adapter unavailable
        }
    }

    public static void openSettings(Context c) {
        try {
            c.startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception ignored) {
            // no settings panel on this unit
        }
    }
}
