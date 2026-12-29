package org.nx2a.t0100d8800b87c000;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;
import java.util.zip.*;

public class ImportActivity extends Activity {
    private File root;
    private TextView status, driverStatus, detail;
    private Button action, driverButton, systemButton, settingsButton, cancelButton;
    private ProgressBar bar;
    private boolean busy;
    private boolean dataReady;
    private volatile boolean cancelRequested;
    private long startTimeNs;
    private long lastDone;
    private long lastTimeNs;
    private Handler ui = new Handler(Looper.getMainLooper());

    private int dp(int v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                getResources().getDisplayMetrics());
    }

    private void refreshDriver(){
        String d=DriverStore.label(this);
        driverStatus.setText("Vulkan driver: "+d);
        systemButton.setEnabled(!busy && !DriverStore.activeDriver(this).isEmpty());
        driverButton.setEnabled(!busy);
    }

    private void play(){
        try{ DriverStore.applyDriver(this); }catch(IOException e){ message("Could not apply Vulkan driver. "+e.getMessage()); return; }
        startActivity(new Intent(this,GameActivity.class));
        finish();
    }

    private void openSettings() {
        startActivity(new Intent(this, SettingsActivity.class));
    }

    private InputStream indexStream() throws IOException {
        File installed=new File(root,"index.tsv");
        return installed.isFile()?new FileInputStream(installed):getAssets().open("index.tsv");
    }

    private boolean ready() throws IOException {
        try(BufferedReader r=new BufferedReader(new InputStreamReader(indexStream(),"UTF-8"))){
            for(String s;(s=r.readLine())!=null;){
                String[] row=s.split("\t",3);
                File f=new File(root,row[2]);
                if(!f.isFile() || (!row[2].equals("env.txt") && !row[2].endsWith("/Locale/en.locale") &&
                    f.length()!=Long.parseLong(row[1]))) return false;
            }
        }
        return true;
    }

    private String readableBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        int exp = (int) (Math.log(bytes) / Math.log(1024));
        String[] units = {"B", "KB", "MB", "GB", "TB"};
        double value = bytes / Math.pow(1024, exp);
        return String.format(Locale.US, "%.2f %s", value, units[exp]);
    }

    private String readableRate(long bytesPerSec) {
        return readableBytes(bytesPerSec) + "/s";
    }

    private String formatEta(long seconds) {
        if (seconds < 0) return "--:--";
        long h = seconds / 3600;
        long m = (seconds % 3600) / 60;
        long s = seconds % 60;
        if (h > 0) return String.format(Locale.US, "%02d:%02d:%02d", h, m, s);
        return String.format(Locale.US, "%02d:%02d", m, s);
    }

    public void onCreate(Bundle b){
        super.onCreate(b);
        root=getExternalFilesDir(null);
        LinearLayout panel=new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER);
        panel.setBackgroundColor(0xff102b40);
        panel.setPadding(dp(20), dp(20), dp(20), dp(20));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(panel);

        TextView title=new TextView(this);
        title.setText("Cities: Skylines");
        title.setTextSize(28);
        title.setGravity(Gravity.CENTER);
        panel.addView(title);

        status=new TextView(this);
        status.setPadding(20,24,20,24);
        status.setGravity(Gravity.CENTER);
        status.setText("Checking game data…");
        panel.addView(status);

        detail = new TextView(this);
        detail.setPadding(20,4,20,4);
        detail.setGravity(Gravity.CENTER);
        detail.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        panel.addView(detail);

        bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        panel.addView(bar,getResources().getDisplayMetrics().widthPixels/2,-2);

        action=new Button(this);
        action.setText("Import game data");
        action.setEnabled(false);
        action.setOnClickListener(v->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),1));
        panel.addView(action);

        cancelButton=new Button(this);
        cancelButton.setText("Cancel import");
        cancelButton.setEnabled(false);
        cancelButton.setVisibility(View.GONE);
        cancelButton.setOnClickListener(v->{
            cancelRequested = true;
            cancelButton.setEnabled(false);
            cancelButton.setText("Cancelling…");
        });
        panel.addView(cancelButton);

        driverStatus=new TextView(this);
        driverStatus.setPadding(20,12,20,4);
        driverStatus.setGravity(Gravity.CENTER);
        panel.addView(driverStatus);

        LinearLayout row=new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        driverButton=new Button(this);
        driverButton.setText("Import Vulkan driver");
        driverButton.setOnClickListener(v->{
            if(busy)return;
            startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),2);
        });
        systemButton=new Button(this);
        systemButton.setText("System driver");
        systemButton.setOnClickListener(v->{
            if(busy)return;
            DriverStore.selectSystem(this);
            refreshDriver();
            if(dataReady)readyToPlay();
            else message("The system Vulkan driver will be used.");
        });
        settingsButton = new Button(this);
        settingsButton.setText("Settings");
        settingsButton.setOnClickListener(v -> openSettings());
        row.addView(driverButton);
        row.addView(systemButton);
        row.addView(settingsButton);
        panel.addView(row);

        setContentView(scroll);
        if(root==null){status.setText("Storage unavailable.");return;}
        refreshDriver();
        new Thread(()->{
            boolean ok=false;
            try{ok=ready();}catch(IOException ignored){}
            final boolean verified=ok;
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing())return;
                if(verified)readyToPlay();
                else message("Select CitiesSkylines-data.zip (base, update or DLC pack)");
            });
        }).start();
    }

    /* The game data checks out: offer a Start game button instead of launching the game by itself. */
    private void readyToPlay(){
        dataReady=true;
        busy=false;
        cancelRequested=false;
        cancelButton.setEnabled(false);
        cancelButton.setVisibility(View.GONE);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        status.setText(readyText());
        action.setEnabled(true);
        action.setText("Start game");
        action.setOnClickListener(v->play());
        bar.setProgress(100);
        detail.setText("");
        refreshDriver();
    }

    private String readyText(){ return "Game data verified."+versionText(); }

    private String versionText(){
        try{
            String json=new String(java.nio.file.Files.readAllBytes(new File(root,"nx2a-data.json").toPath()),StandardCharsets.UTF_8);
            Matcher m=Pattern.compile("\"display\"\\s*:\\s*\"([^\"]+)\"").matcher(json);
            return m.find()?" Version "+m.group(1)+".":"";
        }catch(Exception e){return "";}
    }

    private void message(String s){
        busy=false;
        cancelRequested=false;
        cancelButton.setEnabled(false);
        cancelButton.setVisibility(View.GONE);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        status.setText(s);
        action.setEnabled(true);
        detail.setText("");
        bar.setProgress(0);
        refreshDriver();
    }

    private void setProgress(int pct, String currentFile, long done, long total) {
        ui.post(() -> {
            bar.setProgress(pct);
            long nowNs = System.nanoTime();
            long elapsedMs = (nowNs - startTimeNs) / 1_000_000;
            String rateText = "";
            String etaText = "";
            if (elapsedMs > 500 && done > lastDone) {
                long bytesPerSec = (long) ((done - lastDone) * 1000.0 / elapsedMs);
                rateText = readableRate(bytesPerSec) + "  ";
                if (bytesPerSec > 0 && total > 0) {
                    long remainingBytes = total - done;
                    long etaSec = remainingBytes / bytesPerSec;
                    etaText = "ETA " + formatEta(etaSec);
                }
            }
            lastDone = done;
            lastTimeNs = nowNs;
            StringBuilder sb = new StringBuilder();
            sb.append(pct).append("%");
            if (done > 0 && total > 0) {
                sb.append("  (").append(readableBytes(done)).append(" / ").append(readableBytes(total)).append(")");
            }
            if (!rateText.isEmpty()) sb.append("  ").append(rateText);
            if (!etaText.isEmpty()) sb.append("  ").append(etaText);
            if (currentFile != null && !currentFile.isEmpty()) {
                sb.append("\n").append(currentFile);
            }
            detail.setText(sb.toString());
        });
    }

    public void onBackPressed(){if(!busy)super.onBackPressed();}

    protected void onActivityResult(int request,int result,Intent intent){
        super.onActivityResult(request,result,intent);
        if((request!=1&&request!=2)||result!=RESULT_OK||intent==null||intent.getData()==null||busy)return;
        busy=true;
        cancelRequested=false;
        Pack.resetCancelled();
        action.setEnabled(false);
        cancelButton.setEnabled(true);
        cancelButton.setVisibility(View.VISIBLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        startTimeNs = System.nanoTime();
        lastDone = 0;
        lastTimeNs = startTimeNs;
        if(request==2){
            driverStatus.setText("Preparing driver import…");
            new Thread(()->installDriver(intent)).start();
            return;
        }
        status.setText("Preparing import…");
        new Thread(()->install(intent)).start();
    }

    private static void clear(File f) throws IOException {
        if(!f.exists())return;
        File[] children=f.listFiles();
        if(children!=null)for(File c:children)clear(c);
        if(!f.delete())throw new IOException("Could not clear the previous import.");
    }

    private synchronized static void unpack(ImportActivity a,Intent intent)throws Exception{
        Pack.resetCancelled();
        a.cancelRequested = false;
        File stage=new File(a.root,".importing");
        File backup=new File(a.root,".backup");
        clear(stage);
        clear(backup);
        if(!stage.mkdir())throw new IOException("Temporary folder unavailable.");
        try{
            try(InputStream in=a.getContentResolver().openInputStream(intent.getData())){
                Pack.extract(in,a.getAssets().open("index.tsv"),stage,p->{
                    if (Pack.cancelled) throw new RuntimeException("Cancelled");
                    long now = System.nanoTime();
                    long elapsedMs = (now - a.startTimeNs) / 1_000_000;
                    long total = 0;
                    long done = 0;
                    // We don't have direct access to total/done here from the callback,
                    // but the Progress interface only gives percent. We'll approximate.
                    a.setProgress(p, null, 0, 0);
                });
            }
            // Swap only after the new pack verified. The previous install is
            // kept in .backup until every part moved, so a failed update
            // restores the version that was working.
            String[] names={"RomFS","mods","shaders.dmsv","nintendo_ext.ttf","env.txt","nx2a-data.json","index.tsv"};
            if(!backup.mkdir())throw new IOException("Temporary folder unavailable.");
            try{
                for(String name:names){
                    File target=new File(a.root,name);
                    if(target.exists()&&!target.renameTo(new File(backup,name)))
                        throw new IOException("Could not set aside "+name);
                }
                for(String name:names){
                    File from=new File(stage,name);
                    if(from.exists()&&!from.renameTo(new File(a.root,name)))
                        throw new IOException("Could not install "+name);
                }
            }catch(Exception swap){
                for(String name:names){
                    clear(new File(a.root,name));
                    File old=new File(backup,name);
                    if(old.exists())old.renameTo(new File(a.root,name));
                }
                throw swap;
            }
            File settings=new File(a.root,"settings.txt");
            if(!settings.exists())try(FileWriter f=new FileWriter(settings)){f.write("display=2\n");}
        }finally{clear(stage);clear(backup);}
    }

    private void install(Intent intent){
        try{
            unpack(this,intent);
            if(Pack.cancelled) {
                runOnUiThread(()->message("Import cancelled."));
                return;
            }
            if(!ready())throw new IOException("Check your data pack.");
            runOnUiThread(()->readyToPlay());
        }catch(Exception ex){runOnUiThread(()->message("Import failed. "+ex.getMessage()));}
    }

    /* Reads a driver ZIP (meta.json + lib*.so) from the picker and stores the library in internal storage. */
    private void installDriver(Intent intent){
        final Uri uri=intent.getData();
        try{
            DriverStore.Installed in=DriverStore.install(this,uri);
            runOnUiThread(()->{
                message("Vulkan driver imported: "+in.name+". The driver is used on the next launch.");
                if(dataReady){action.setText("Start game");action.setOnClickListener(v->play());}
                refreshDriver();
            });
        }catch(Exception ex){
            runOnUiThread(()->message("Driver import failed. "+ex.getMessage()));
        }
    }
}
