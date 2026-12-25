package org.nx2a.t0100d8800b87c000;
import java.io.*;
import java.security.*;
import java.util.*;
import java.util.zip.*;

final class Pack {
    interface Progress { void update(int percent); }
    static void extract(InputStream input, InputStream index, File stage, Progress progress) throws Exception {
        byte[] buf=new byte[262144];
        MessageDigest hash=MessageDigest.getInstance("SHA-256");
        try(ZipInputStream zip=new ZipInputStream(new BufferedInputStream(input,262144));
            BufferedReader list=new BufferedReader(new InputStreamReader(index,"UTF-8"))) {
            long total=0;
            int previous=-1;
            boolean legacyPortuguese=false;
            for(String line;(line=list.readLine())!=null;) {
                String[] row=line.split("\t",3);
                ZipEntry entry=zip.getNextEntry();
                long remaining=Long.parseLong(row[1]);
                // The first S23 pack used the Portuguese file in the English slot.
                if(entry!=null && entry.getSize()==572542 && row[2].equals("RomFS/Data/StreamingAssets/Files/Locale/en.locale")
                        && row[0].equals("2b8457b8c792053d0dfec2d2d621d7a9e393c2815f7d684804aa6fb565704ad2")){
                    legacyPortuguese=true;
                    remaining=572542;
                    row[0]="79c2dabcc9d32449ed79df6fc4b64228ea7b8a63d1057dac6ac6556cbcd701f5";
                }
                if(legacyPortuguese && row[2].equals("env.txt"))
                    row[0]="578661fdc377735fb7c75652a1948c4e5180899e02eaf69d168cb8ca4cfa7313";
                if(entry==null || !row[2].equals(entry.getName()) || entry.getSize()!=remaining ||
                   entry.getMethod()!=ZipEntry.STORED) throw new IOException("Select the original ZIP for this version.");
                File dest=new File(stage,row[2]);
                if(!dest.getCanonicalPath().startsWith(stage.getCanonicalPath()+"/")) throw new IOException("Invalid path");
                dest.getParentFile().mkdirs();
                try(OutputStream out=new BufferedOutputStream(new FileOutputStream(dest))) {
                    for(int n;(n=zip.read(buf))!=-1;) {
                        if((remaining-=n)<0) throw new IOException("File larger than expected");
                        out.write(buf,0,n);
                        hash.update(buf,0,n);
                        total+=n;
                        int pct=(int)Math.min(99,total*100/2382721060L);
                        if(pct!=previous) progress.update(previous=pct);
                    }
                }
                byte[] digest=hash.digest();
                for(int i=0;i<32;i++)
                    if(remaining!=0 || (digest[i]&255)!=Integer.parseInt(row[0].substring(i*2,i*2+2),16))
                        throw new IOException("Incomplete or corrupt data.");
            }
            if(zip.getNextEntry()!=null) throw new IOException("Unexpected content.");
        }
    }
}
