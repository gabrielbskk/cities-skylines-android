package org.nx2a.t0100d8800b87c000;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Read-modify-write KEY=VALUE rows in the host's env.txt / settings.txt,
 * keeping every other line (comments included) and the original order.
 *
 * The host reads env.txt at launch (every KEY=VALUE row is setenv'd, so any
 * DM_* switch works from there) and settings.txt rows like docked=/fps= before
 * the game starts. DriverStore rewrites env.txt too (DM_VK_DRIVER rows); the
 * keys here never overlap.
 */
final class RowFile {
    private RowFile() {}

    private static String keyOf(String line) {
        int eq = line.indexOf('=');
        return eq > 0 ? line.substring(0, eq).trim() : null;
    }

    /** The row's value, or null when the file or the row is absent. */
    static String get(File f, String key) {
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            for (String s; (s = r.readLine()) != null; )
                if (key.equals(keyOf(s))) return s.substring(s.indexOf('=') + 1).trim();
        } catch (IOException e) { /* absent or unreadable */ }
        return null;
    }

    /** Sets the row (appending it when absent); a null value removes it. Creates the file when missing. */
    static void set(File f, String key, String value) throws IOException {
        List<String> lines = new ArrayList<>();
        boolean found = false;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            for (String s; (s = r.readLine()) != null; ) {
                if (key.equals(keyOf(s))) {
                    found = true;
                    if (value != null) lines.add(key + "=" + value);
                    // null value: the row is dropped
                } else lines.add(s);
            }
        } catch (FileNotFoundException e) { /* a new file */ }
        catch (IOException e) { throw e; }
        if (!found && value != null) lines.add(key + "=" + value);
        File tmp = new File(f.getParentFile(), f.getName() + ".tmp");
        try (Writer w = new OutputStreamWriter(new FileOutputStream(tmp), StandardCharsets.UTF_8)) {
            for (String s : lines) w.write(s + "\n");
        }
        if (f.exists() && !f.delete()) throw new IOException("Could not rewrite " + f.getName());
        if (!tmp.renameTo(f)) throw new IOException("Could not update " + f.getName());
    }
}
