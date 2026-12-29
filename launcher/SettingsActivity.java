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
        versionView.setText("Versão do jogo: " + (version.isEmpty() ? "não instalada" : version));
        driverView.setText("Driver Vulkan: " + DriverStore.label(this));
        long free = root.getUsableSpace();
        storageView.setText("Espaço livre: " + readableBytes(free));
        clearButton.setEnabled(!busy && ready());
    }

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

        addText(panel, "Configurações", 24, true);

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

        clearButton = addButton(panel, "Limpar dados do jogo", this::confirmClearData);
        backButton = addButton(panel, "Voltar ao menu principal", this::goBack);
        aboutButton = addButton(panel, "Sobre", this::showAbout);

        refresh();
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
                .setTitle("Limpar dados do jogo")
                .setMessage("Isso apagará RomFS, mods, shaders e configurações. " +
                        "O jogo precisará ser importado novamente. Deseja continuar?")
                .setPositiveButton("Limpar", (d, w) -> clearData())
                .setNegativeButton("Cancelar", null)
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
                        "env.txt", "nx2a-data.json", "index.tsv", "settings.txt"};
                for (String name : names) {
                    File target = new File(root, name);
                    if (target.exists()) {
                        clear(target);
                    }
                }
                runOnUiThread(() -> {
                    busy = false;
                    Toast.makeText(SettingsActivity.this,
                            "Dados do jogo apagados.", Toast.LENGTH_LONG).show();
                    refresh();
                    enableControls(true);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    busy = false;
                    enableControls(true);
                    Toast.makeText(SettingsActivity.this,
                            "Falha ao limpar dados: " + e.getMessage(), Toast.LENGTH_LONG).show();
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
    }

    private void showAbout() {
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Sobre")
                .setMessage("Cities: Skylines — Android Launcher\n" +
                        "Versão 1.0.4\n\n" +
                        "Launcher e importador para o port nx2android " +
                        "de Cities: Skylines — Nintendo Switch Edition.\n\n" +
                        "Licença: MIT\n" +
                        "Não afiliado à Colossal Order, Paradox, Nintendo ou nx2android.")
                .setPositiveButton("OK", null)
                .show();
    }
}
