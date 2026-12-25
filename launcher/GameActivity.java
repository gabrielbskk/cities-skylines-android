package org.nx2a.t0100d8800b87c000;

import android.app.AlertDialog;
import android.app.NativeActivity;
import android.content.Intent;
import android.net.Uri;
import android.os.Process;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * The native game activity (libdmhost.so, ANativeActivity) plus the Vulkan driver picker.
 *
 * The host looks for public void openExternalCanvasMenu() on the activity class to show its
 * "External resolution" row; the launcher patches libdmhost.so so that row is labelled
 * "Vulkan driver". Tapping it opens the dialog below, over the paused game.
 */
public class GameActivity extends NativeActivity {
    private static final int REQ_DRIVER = 41;

    /** Called by libdmhost.so (front_android.c: menu_java) from the input thread. */
    public void openExternalCanvasMenu() {
        runOnUiThread(this::showDriverDialog);
    }

    private int dp(int v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private Button dialogButton(LinearLayout box, String text, boolean enabled, Runnable action, AlertDialog dialogHolder[]) {
        Button b = new Button(this);
        b.setText(text);
        b.setEnabled(enabled);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        b.setLayoutParams(lp);
        b.setOnClickListener(v -> {
            if (dialogHolder[0] != null) dialogHolder[0].dismiss();
            action.run();
        });
        box.addView(b);
        return b;
    }

    private void showDriverDialog() {
        if (isFinishing() || isDestroyed()) return;
        final AlertDialog[] holder = new AlertDialog[1];
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(8), dp(20), dp(8));

        TextView msg = new TextView(this);
        msg.setText("Current: " + DriverStore.label(this)
                + "\nChanges take effect the next time the game starts.");
        msg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        msg.setPadding(0, 0, 0, dp(4));
        box.addView(msg);

        boolean hasCustom = !DriverStore.activeDriver(this).isEmpty();
        dialogButton(box, "Import driver (.zip)...", true, this::pickDriverZip, holder);
        dialogButton(box, "Use system driver", hasCustom, this::useSystemDriver, holder);
        dialogButton(box, "Cancel", true, () -> {}, holder);

        AlertDialog d = new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Vulkan driver")
                .setView(box)
                .create();
        holder[0] = d;
        d.show();
    }

    private void pickDriverZip() {
        try {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("*/*")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(i, REQ_DRIVER);
        } catch (Exception e) {
            showMessage("Driver import failed", "No file picker available: " + e.getMessage());
        }
    }

    private void useSystemDriver() {
        try {
            DriverStore.selectSystem(this);
            DriverStore.applyDriver(this);
            showRestart("The system Vulkan driver will be used the next time the game starts.");
        } catch (Exception e) {
            showMessage("Vulkan driver", "Could not update env.txt: " + e.getMessage());
        }
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != REQ_DRIVER || result != RESULT_OK || data == null || data.getData() == null) return;
        final Uri uri = data.getData();
        try {
            getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (Exception ignored) {}
        new Thread(() -> {
            try {
                DriverStore.Installed in = DriverStore.install(GameActivity.this, uri);
                runOnUiThread(() -> showRestart("Driver installed: " + in.name
                        + "\nIt will be used the next time the game starts."));
            } catch (Exception e) {
                runOnUiThread(() -> showMessage("Driver import failed",
                        e.getMessage() == null ? "Could not read the ZIP." : e.getMessage()));
            }
        }, "driver-import").start();
    }

    private void showRestart(String message) {
        if (isFinishing() || isDestroyed()) return;
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Vulkan driver")
                .setMessage(message + "\nClose the game now, then open it again to apply.")
                .setPositiveButton("Close game", (d, w) -> {
                    finishAffinity();
                    Process.killProcess(Process.myPid());
                })
                .setNegativeButton("Later", null)
                .show();
    }

    private void showMessage(String title, String message) {
        if (isFinishing() || isDestroyed()) return;
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
    }
}
