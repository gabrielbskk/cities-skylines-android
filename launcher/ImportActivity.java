package org.nx2a.t0100d8800b87c000;
import android.app.*;
import android.net.Uri;
import android.os.Bundle;
import android.content.Intent;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;
import java.util.zip.*;

public class ImportActivity extends Activity {
    private File root;
    private TextView status, driverStatus;
    private Button action, driverButton, systemButton;
    private ProgressBar bar;
    private boolean busy;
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
    public void onCreate(Bundle b){
        super.onCreate(b);
        root=getExternalFilesDir(null);
        LinearLayout panel=new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER);
        panel.setBackgroundColor(0xff102b40);
        TextView title=new TextView(this);
        title.setText("Cities: Skylines");
        title.setTextSize(28);
        panel.addView(title);
        status=new TextView(this);
        status.setPadding(20,24,20,24);
        status.setGravity(Gravity.CENTER);
        status.setText("Checking game data…");
        panel.addView(status);
        bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        panel.addView(bar,getResources().getDisplayMetrics().widthPixels/2,-2);
        action=new Button(this);
        action.setText("Import game data");
        action.setEnabled(false);
        action.setOnClickListener(v->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),1));
        panel.addView(action);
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
            message(readyText());
        });
        row.addView(driverButton);
        row.addView(systemButton);
        panel.addView(row);
        setContentView(panel);
        if(root==null){status.setText("Storage unavailable.");return;}
        refreshDriver();
        new Thread(()->{
            try{if(ready()){runOnUiThread(()->{if(!isDestroyed()&&!isFinishing())play();});return;}}
            catch(IOException ignored){}
            runOnUiThread(()->message("Select CitiesSkylines-data.zip (base, update or DLC pack)"));
        }).start();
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
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        status.setText(s);
        action.setEnabled(true);
        refreshDriver();
    }
    public void onBackPressed(){if(!busy)super.onBackPressed();}
    protected void onActivityResult(int request,int result,Intent intent){
        super.onActivityResult(request,result,intent);
        if((request!=1&&request!=2)||result!=RESULT_OK||intent==null||intent.getData()==null||busy)return;
        busy=true;
        action.setEnabled(false);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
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
        File stage=new File(a.root,".importing");
        File backup=new File(a.root,".backup");
        clear(stage);
        clear(backup);
        if(!stage.mkdir())throw new IOException("Temporary folder unavailable.");
        try{
            try(InputStream in=a.getContentResolver().openInputStream(intent.getData())){
                Pack.extract(in,a.getAssets().open("index.tsv"),stage,p->a.runOnUiThread(()->{
                    a.bar.setProgress(p);a.status.setText("Extracting and verifying \u2022 "+p+"%");
                }));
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
            if(!ready())throw new IOException("Check your data pack.");
            runOnUiThread(()->{
                bar.setProgress(100);message("Game data verified."+versionText());
                action.setText("Start game");action.setOnClickListener(v->play());
            });
        }catch(Exception ex){runOnUiThread(()->message("Import failed. "+ex.getMessage()));}
    }
    /* Reads a driver ZIP (meta.json + lib*.so) from the picker and stores the library in internal storage. */
    private void installDriver(Intent intent){
        final Uri uri=intent.getData();
        try{
            DriverStore.Installed in=DriverStore.install(this,uri);
            runOnUiThread(()->{
                message("Vulkan driver imported: "+in.name+". The driver is used on the next launch.");
                refreshDriver();
            });
        }catch(Exception ex){
            runOnUiThread(()->message("Driver import failed. "+ex.getMessage()));
        }
    }
}
