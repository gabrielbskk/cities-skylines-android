package org.nx2a.t0100d8800b87c000;

import android.content.Context;
import android.net.Uri;
import android.os.Environment;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Stores imported Vulkan drivers in the app's internal files folder and keeps env.txt in sync.
 *
 * The host reads env.txt before Vulkan starts: DM_VK_DRIVER names the library and the patched
 * libadrenotools.so uses NX2A_VK_DRIVER_DIR as the driver directory (the APK library folder
 * still holds the adrenotools hook libraries).
 */
final class DriverStore {
    static final long MAX_DRIVER_BYTES = 64L * 1024 * 1024;
    private static final Pattern LIB_NAME = Pattern.compile("lib[A-Za-z0-9_.+-]+\\.so");

    private DriverStore() {}

    static File driverDir(Context c) {
        return new File(c.getFilesDir(), "vkdriver");
    }

    private static File envFile(Context c) {
        File root = c.getExternalFilesDir(null);
        return root == null ? null : new File(root, "env.txt");
    }

    /** The driver selected for the next launch (library file name), or "" for the system driver. */
    static String activeDriver(Context c) {
        File f = new File(driverDir(c), "active.txt");
        if (!f.isFile()) return "";
        try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(
                new FileInputStream(f), StandardCharsets.UTF_8))) {
            String s = r.readLine();
            s = s == null ? "" : s.trim();
            return LIB_NAME.matcher(s).matches() && new File(driverDir(c), s).isFile() ? s : "";
        } catch (IOException e) {
            return "";
        }
    }

    /** Friendly name of the selected driver (from meta.json at import time), or "" for system. */
    static String activeName(Context c) {
        String lib = activeDriver(c);
        if (lib.isEmpty()) return "";
        File f = new File(driverDir(c), "active.txt");
        try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(
                new FileInputStream(f), StandardCharsets.UTF_8))) {
            r.readLine();
            String s = r.readLine();
            s = s == null ? "" : s.trim();
            return s.isEmpty() ? lib : s;
        } catch (IOException e) {
            return lib;
        }
    }

    static String label(Context c) {
        String n = activeName(c);
        return n.isEmpty() ? "System driver" : n;
    }

    static void selectSystem(Context c) {
        new File(driverDir(c), "active.txt").delete();
    }

    /** Rewrites env.txt so the next launch loads the active driver (or the system one). */
    static void applyDriver(Context c) throws IOException {
        File env = envFile(c);
        if (env == null) throw new IOException("Storage unavailable.");
        if (!env.isFile()) return;
        String active = activeDriver(c);
        ArrayList<String> lines = new ArrayList<>();
        try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(
                new FileInputStream(env), StandardCharsets.UTF_8))) {
            for (String s; (s = r.readLine()) != null; ) {
                if (!s.startsWith("DM_VK_DRIVER=") && !s.startsWith("NX2A_VK_DRIVER_DIR=")) {
                    lines.add(s);
                }
            }
        }
        if (!active.isEmpty()) {
            lines.add("DM_VK_DRIVER=" + active);
            lines.add("NX2A_VK_DRIVER_DIR=" + driverDir(c).getAbsolutePath() + "/");
        }
        File tmp = new File(env.getParentFile(), "env.txt.tmp");
        try (Writer w = new OutputStreamWriter(new FileOutputStream(tmp), StandardCharsets.UTF_8)) {
            for (String s : lines) w.write(s + "\n");
        }
        if (!tmp.renameTo(env)) {
            if (!env.delete() || !tmp.renameTo(env)) throw new IOException("Could not update env.txt");
        }
    }

    /** Result of a driver import: the stored file name and the friendly name from meta.json. */
    static final class Installed {
        final String lib, name;
        Installed(String lib, String name) { this.lib = lib; this.name = name; }
    }

    /**
     * Reads a driver ZIP from the picker (meta.json + lib*.so), validates it and stores the library
     * in internal storage, selecting it for the next launch. Rewrites env.txt too.
     */
    static Installed install(Context c, Uri uri) throws IOException {
        File dir = driverDir(c);
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("Driver folder unavailable.");
        byte[] meta = null, lib = null;
        String libName = null;
        InputStream raw = c.getContentResolver().openInputStream(uri);
        if (raw == null) throw new IOException("Could not open the file.");
        try (ZipInputStream zip = new ZipInputStream(new java.io.BufferedInputStream(raw, 65536))) {
            for (ZipEntry e; (e = zip.getNextEntry()) != null; ) {
                if (e.isDirectory()) continue;
                String n = e.getName();
                int slash = Math.max(n.lastIndexOf('/'), n.lastIndexOf('\\'));
                String base = slash >= 0 ? n.substring(slash + 1) : n;
                if (base.equals("meta.json")) {
                    meta = readLimited(zip, 65536);
                } else if (LIB_NAME.matcher(base).matches()) {
                    byte[] data = readLimited(zip, MAX_DRIVER_BYTES);
                    if (isArm64Elf(data)) {
                        lib = data;
                        libName = base;
                    }
                }
            }
        } catch (IOException e) {
            throw new IOException(e.getMessage() == null ? "Could not read the ZIP." : e.getMessage());
        }
        if (lib == null || libName == null)
            throw new IOException("No ARM64 Vulkan driver (lib*.so) found in the ZIP.");
        String display = libName;
        if (meta != null) {
            String m = new String(meta, StandardCharsets.UTF_8);
            Matcher x = Pattern.compile("\"libraryName\"\\s*:\\s*\"([^\"]+)\"").matcher(m);
            if (x.find()) {
                String declared = x.group(1);
                if (!declared.equals(libName) && LIB_NAME.matcher(declared).matches())
                    throw new IOException("meta.json names " + declared + " but the ZIP contains " + libName + ".");
            }
            Matcher nm = Pattern.compile("\"name\"\\s*:\\s*\"([^\"]{1,80})\"").matcher(m);
            if (nm.find()) display = nm.group(1);
        }
        File target = new File(dir, libName);
        File tmp = new File(dir, libName + ".tmp");
        try (FileOutputStream out = new FileOutputStream(tmp)) {
            out.write(lib);
        }
        if (!tmp.renameTo(target)) {
            if (!target.delete() || !tmp.renameTo(target)) throw new IOException("Could not store the driver.");
        }
        try (Writer w = new OutputStreamWriter(new FileOutputStream(new File(dir, "active.txt")), StandardCharsets.UTF_8)) {
            w.write(libName + "\n" + display + "\n");
        }
        applyDriver(c);
        return new Installed(libName, display);
    }

    private static boolean isArm64Elf(byte[] d) {
        return d.length >= 20 && (d[0] & 255) == 0x7f && d[1] == 'E' && d[2] == 'L' && d[3] == 'F'
                && d[4] == 2 && (d[5] & 255) == 1 /* little endian */
                && (d[18] & 255) == 0xB7 && (d[19] & 255) == 0x00; /* EM_AARCH64 */
    }

    private static byte[] readLimited(InputStream in, long max) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[65536];
        int n;
        long total = 0;
        while ((n = in.read(buf)) != -1) {
            total += n;
            if (total > max) throw new IOException("Driver file is too large.");
            out.write(buf, 0, n);
        }
        return out.toByteArray();
    }
}
