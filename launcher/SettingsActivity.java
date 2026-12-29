package org.nx2a.t0100d8800b87c000;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;

/**
 * Settings screen: shows the installed game version, the active Vulkan driver,
 * lets the user clear game data, and opens the about dialog.
 */
public class SettingsActivity extends Activity {
    private File root;
    private TextView statusView, versionView, driverView, storageView;
    private Button clearButton, backButton, aboutButton;
    private Button modeButton, turboButton, fpsButton, cachesButton;
    private boolean busy;

    private int dp(int v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                getResources().getDisplayMetrics());
    }

    private void addText(LinearLayout panel, String text, int size, boolean center) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
        t.setPadding(dp(16), dp(8), dp(16), dp(8));
        t.setGravity(center ? Gravity.CENTER : Gravity.START);
        panel.addView(t);
    }

    private Button addButton(LinearLayout panel, String text, Runnable action) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        lp.leftMargin = dp(32);
        lp.rightMargin = dp(32);
        b.setLayoutParams(lp);
        b.setOnClickListener(v -> action.run());
        panel.addView(b);
        return b;
    }

    private void refresh() {
        String version = readInstalledVersion();
        versionView.setText("Game version: " + (version.isEmpty() ? "not installed" : version));
        driverView.setText("Vulkan driver: " + DriverStore.label(this));
        long free = root.getUsableSpace();
        storageView.setText("Free space: " + readableBytes(free));
        boolean en = !busy && ready();
        clearButton.setEnabled(en);
        String docked = RowFile.get(settingsFile(), "docked");
        modeButton.setText("Operation mode: " + ("0".equals(docked) ? "Handheld (720p)" : "Docked (1080p)"));
        String turbo = RowFile.get(envFile(), "DM_GPU_TURBO");
        turboButton.setText("GPU turbo: " + (turbo == null || turbo.equals("0") ? "Off"
                : turbo.equals("auto") ? "Auto" : "On"));
        fpsButton.setText("FPS counter: " + ("1".equals(RowFile.get(settingsFile(), "fps")) ? "On" : "Off"));
        modeButton.setEnabled(en);
        turboButton.setEnabled(en);
        fpsButton.setEnabled(en);
        cachesButton.setEnabled(en);
    }

    private File envFile() { return new File(root, "env.txt"); }

    private File settingsFile() { return new File(root, "settings.txt"); }

    private boolean ready() {
        try {
            return new File(root, "nx2a-data.json").isFile()
                    && new File(root, "RomFS").isDirectory();
        } catch (Exception e) {
            return false;
        }
    }

    private String readInstalledVersion() {
        try {
            String json = new String(java.nio.file.Files.readAllBytes(
                    new File(root, "nx2a-data.json").toPath()), StandardCharsets.UTF_8);
            Matcher m = Pattern.compile("\"display\"\\s*:\\s*\"([^\"]+)\"").matcher(json);
            return m.find() ? m.group(1) : "";
        } catch (Exception e) {
            return "";
        }
    }

    private static String readableBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        int exp = (int) (Math.log(bytes) / Math.log(1024));
        String[] units = {"B", "KB", "MB", "GB", "TB"};
        double value = bytes / Math.pow(1024, exp);
        return String.format(Locale.US, "%.2f %s", value, units[exp]);
    }

    private String fpsTargetText() {
        String t = RowFile.get(envFile(), "DM_FPS_TARGET");
        if (t == null || t.equals("0")) return "Auto";
        if (t.equals("30")) return "30";
        if (t.equals("60")) return "60";
        if (t.equals("120")) return "120";
        return "Auto";
    }
    private String fpsCeilingText() {
        String t = RowFile.get(envFile(), "DM_FPS_CEILING");
        if (t == null || t.equals("0")) return "Off (none)";
        if (t.equals("30")) return "30";
        if (t.equals("60")) return "60";
        return "Off";
    }
    private String adaptiveText() {
        String t = RowFile.get(settingsFile(), "DM_ADAPTIVE_FPS");
        return "1".equals(t) ? "On" : "Off";
    }
    private String presentText() {
        String t = RowFile.get(settingsFile(), "DM_PRESENT_INTERVAL");
        if (t == null || t.equals("")) return "Auto (game)";
        if (t.equals("1")) return "V-Sync (1x)";
        if (t.equals("2")) return "Half (30 fps)";
        if (t.equals("3")) return "Quarter (20 fps)";
        return "Auto (game)";
    }
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        root = getExternalFilesDir(null);
        if (root == null) {
            Toast.makeText(this, "Storage unavailable", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER);
        panel.setBackgroundColor(0xff102b40);
        panel.setPadding(dp(24), dp(24), dp(24), dp(24));

        ScrollView scroll = new ScrollView(this);
        scroll.addView(panel);
        setContentView(scroll);

        addText(panel, "Settings", 24, true);

        versionView = new TextView(this);
        versionView.setPadding(dp(16), dp(8), dp(16), dp(8));
        versionView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        panel.addView(versionView);

        driverView = new TextView(this);
        driverView.setPadding(dp(16), dp(8), dp(16), dp(8));
        driverView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        panel.addView(driverView);

        storageView = new TextView(this);
        storageView.setPadding(dp(16), dp(8), dp(16), dp(8));
        storageView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        panel.addView(storageView);

        clearButton = addButton(panel, "Clear game data", this::confirmClearData);
        backButton = addButton(panel, "Back to main menu", this::goBack);
        aboutButton = addButton(panel, "About", this::showAbout);

        addText(panel, "Performance", 18, true);

        modeButton = addButton(panel, "Operation mode", this::chooseMode);
        turboButton = addButton(panel, "GPU turbo", this::chooseTurbo);
        fpsButton = addButton(panel, "FPS counter", this::toggleFps);
        cachesButton = addButton(panel, "Clear shader caches", this::confirmClearCaches);

        refresh();
    }

    /** Docked renders at 1080p; Handheld (the Switch in your hands) renders at 720p, which holds the frame rate in heavy scenes. Applied on next launch. */
    private void chooseMode() {
        if (busy || !ready()) return;
        String docked = RowFile.get(settingsFile(), "docked");
        int sel = "0".equals(docked) ? 1 : 0;
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Operation mode")
                .setSingleChoiceItems(new String[]{
                        "Docked (1080p)", "Handheld (720p) - higher frame rate"}, sel, (d, w) -> {
                    try {
                        RowFile.set(settingsFile(), "docked", w == 1 ? "0" : "1");
                        Toast.makeText(this, "Saved. Applied on the next launch.", Toast.LENGTH_SHORT).show();
                    } catch (IOException e) {
                        Toast.makeText(this, "Could not update settings.txt: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                    d.dismiss();
                    refresh();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /* GPU turbo (DM_GPU_TURBO, the KGSL property libadrenotools sets): On holds the Adreno at its
       highest clock (heat where it is not needed), Auto turns it on only while frames miss the
       display. Works with the system driver and with Turnip. Applied on next launch. */
    private void chooseTurbo() {
        if (busy || !ready()) return;
        String turbo = RowFile.get(envFile(), "DM_GPU_TURBO");
        int sel = turbo != null && turbo.equals("1") ? 1 : turbo != null && turbo.equals("auto") ? 2 : 0;
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("GPU turbo")
                .setSingleChoiceItems(new String[]{"Off", "On (always highest clock)", "Auto (on when frames run late)"}, sel, (d, w) -> {
                    try {
                        RowFile.set(envFile(), "DM_GPU_TURBO", w == 1 ? "1" : w == 2 ? "auto" : null);
                        Toast.makeText(this, "Saved. Applied on the next launch.", Toast.LENGTH_SHORT).show();
                    } catch (IOException e) {
                        Toast.makeText(this, "Could not update env.txt: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                    d.dismiss();
                    refresh();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void toggleFps() {
        if (busy || !ready()) return;
        try {
            RowFile.set(settingsFile(), "fps", "1".equals(RowFile.get(settingsFile(), "fps")) ? "0" : "1");
            Toast.makeText(this, "Saved. Applied on the next launch.", Toast.LENGTH_SHORT).show();
        } catch (IOException e) {
            Toast.makeText(this, "Could not update settings.txt: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
        refresh();
    }

    /* The shader and pipeline caches are built for one driver: after switching the Vulkan driver
       they can cause stutter or wrong rendering, so this drops them (the game rebuilds them on
       the next run; the first scenes stutter while it does). Game data and saves stay. */
    private void confirmClearCaches() {
        if (busy || !ready()) return;
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Clear shader caches")
                .setMessage("Drop the Vulkan pipeline and shader caches? Game data and saves stay. " +
                        "Use this after switching the Vulkan driver. The game rebuilds them on the next run.")
                .setPositiveButton("Clear", (d, w) -> clearCaches())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void clearCaches() {
        busy = true;
        enableControls(false);
        new Thread(() -> {
            try {
                for (String name : new String[]{"shaders.dmsv", "vk_pipeline_cache.bin", "vk_pipelines.bin"}) {
                    File target = new File(root, name);
                    if (target.exists()) clear(target);
                }
                runOnUiThread(() -> {
                    busy = false;
                    Toast.makeText(SettingsActivity.this, "Shader caches cleared.", Toast.LENGTH_LONG).show();
                    refresh();
                });
            } catch (final Exception e) {
                runOnUiThread(() -> {
                    busy = false;
                    Toast.makeText(SettingsActivity.this,
                            "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        }, "clear-caches").start();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void goBack() {
        startActivity(new Intent(this, ImportActivity.class));
        finish();
    }

    private void confirmClearData() {
        if (busy) return;
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Clear game data")
                .setMessage("This will delete RomFS, mods, shaders and settings. " +
                        "The game will need to be imported again. Continue?")
                .setPositiveButton("Clear", (d, w) -> clearData())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void clearData() {
        busy = true;
        versionView.setEnabled(false);
        driverView.setEnabled(false);
        storageView.setEnabled(false);
        clearButton.setEnabled(false);
        backButton.setEnabled(false);
        aboutButton.setEnabled(false);

        new Thread(() -> {
            try {
                String[] names = {"RomFS", "mods", "shaders.dmsv", "nintendo_ext.ttf",
                        "env.txt", "nx2a-data.json", "index.tsv", "settings.txt",
                        "vk_pipeline_cache.bin", "vk_pipelines.bin"};
                for (String name : names) {
                    File target = new File(root, name);
                    if (target.exists()) {
                        clear(target);
                    }
                }
                runOnUiThread(() -> {
                    busy = false;
                    Toast.makeText(SettingsActivity.this,
                            "Game data cleared.", Toast.LENGTH_LONG).show();
                    refresh();
                    enableControls(true);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    busy = false;
                    enableControls(true);
                    Toast.makeText(SettingsActivity.this,
                            "Failed to clear data: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        }, "clear-data").start();
    }

    private static void clear(File f) throws IOException {
        if (!f.exists()) return;
        File[] children = f.listFiles();
        if (children != null) {
            for (File c : children) clear(c);
        }
        if (!f.delete()) throw new IOException("Could not delete " + f);
    }

    private void enableControls(boolean enabled) {
        versionView.setEnabled(enabled);
        driverView.setEnabled(enabled);
        storageView.setEnabled(enabled);
        clearButton.setEnabled(enabled && ready());
        backButton.setEnabled(enabled);
        aboutButton.setEnabled(enabled);
        modeButton.setEnabled(enabled && ready());
        turboButton.setEnabled(enabled && ready());
        fpsButton.setEnabled(enabled && ready());
        cachesButton.setEnabled(enabled && ready());
    }

    private void showAbout() {
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("About")
                .setMessage("Cities: Skylines — Android Launcher\n" +
                        "Version 1.0.7\n\n" +
                        "Launcher and importer for the nx2android port " +
                        "of Cities: Skylines — Nintendo Switch Edition.\n\n" +
                        "License: MIT\n" +
                        "Not affiliated with Colossal Order, Paradox, Nintendo or nx2android.")
                .setPositiveButton("OK", null)
                .show();
    }
}
