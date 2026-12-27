package org.nx2a.t0100d8800b87c000;
import java.io.*;
import java.nio.file.*;
class Check {
    public static void main(String[] args)throws Exception{
        File stage=new File(args[1]);
        Pack.extract(new FileInputStream(args[0]),new FileInputStream("index.tsv"),stage,p->{});
        System.out.println("SHA-256 OK: "+Files.walk(stage.toPath()).filter(Files::isRegularFile).count());
        // A pack whose in-ZIP index does not match its content is rejected.
        byte[] zip=Files.readAllBytes(Paths.get(args[0]));
        zip[zip.length/2]^=1;
        try{
            Pack.extract(new ByteArrayInputStream(zip),new ByteArrayInputStream(new byte[0]),stage,p->{});
            throw new AssertionError();
        }catch(IOException ok){System.out.println("Wrong pack rejected: "+ok);}
    }
}
