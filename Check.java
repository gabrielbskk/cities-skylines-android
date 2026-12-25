package org.nx2a.t0100d8800b87c000;
import java.io.*;
class Check {
    public static void main(String[] args)throws Exception{
        File stage=new File(args[1]);
        Pack.extract(new FileInputStream(args[0]),new FileInputStream("index.tsv"),stage,p->{});
        System.out.println("SHA-256 OK: "+java.nio.file.Files.walk(stage.toPath()).filter(java.nio.file.Files::isRegularFile).count());
        try{
            Pack.extract(new FileInputStream(args[0]),new ByteArrayInputStream("00\t1\t../bad\n".getBytes()),stage,p->{});
            throw new AssertionError();
        }catch(IOException ok){System.out.println("Wrong pack rejected: "+ok);}
    }
}
