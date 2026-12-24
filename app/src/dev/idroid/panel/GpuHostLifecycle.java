// SPDX-License-Identifier: GPL-3.0-or-later
package dev.idroid.panel;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;

/** Writes bounded, timestamped GPU host lifecycle records without relying on Process.pid(). */
final class GpuHostLifecycle {
    static final int MAX_BYTES = 64 * 1024;

    private GpuHostLifecycle() { }

    static long readPid(File log, long from) {
        if (!log.isFile() || from < 0) return -1;
        try (RandomAccessFile in = new RandomAccessFile(log, "r")) {
            if (from > in.length()) return -1;
            in.seek(from);
            for (String line; (line = in.readLine()) != null; ) {
                String prefix = "gpu-host: pid=";
                if (!line.startsWith(prefix)) continue;
                try { return Long.parseLong(line.substring(prefix.length()).trim()); }
                catch (NumberFormatException ignored) { return -1; }
            }
        } catch (IOException ignored) {
            // PID is supplementary: process exit monitoring must still work without it.
        }
        return -1;
    }

    static void appendExit(File file, String bootId, long pid, String driver, String probe,
            int status, long timestampMillis) throws IOException {
        String line = "time_ms=" + timestampMillis + " boot=" + safe(bootId)
                + " event=exit pid=" + (pid >= 0 ? Long.toString(pid) : "unknown")
                + " status=" + status + " driver=" + safe(driver)
                + " probe=" + safe(probe) + "\n";
        byte[] bytes = line.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_BYTES) throw new IOException("GPU lifecycle record exceeds limit");
        boolean append = file.isFile() && file.length() + bytes.length <= MAX_BYTES;
        try (FileOutputStream out = new FileOutputStream(file, append)) {
            out.write(bytes);
        }
    }

    private static String safe(String value) {
        if (value == null) return "unknown";
        return value.replace(' ', '_').replace('\n', '_').replace('\r', '_');
    }
}
