// SPDX-License-Identifier: GPL-3.0-or-later
package dev.idroid.panel;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/** Keeps one bounded, line-aligned GPU host log from the preceding start. */
final class GpuLogRetention {
    private GpuLogRetention() { }

    static void preserveTail(File home, String sourceName, String previousName, long maxBytes)
            throws IOException {
        preserveTail(new File(home, sourceName), new File(home, previousName), home, maxBytes);
    }

    // A separate temp directory makes replacement failures testable without permission tricks.
    static void preserveTail(File source, File previous, File tempDirectory, long maxBytes)
            throws IOException {
        File tmp = null;
        try {
            if (!source.isFile() || source.length() == 0 || maxBytes <= 0) {
                Files.deleteIfExists(previous.toPath());
                return;
            }
            tmp = File.createTempFile("previous-gpu-", ".tmp", tempDirectory);
            try (RandomAccessFile in = new RandomAccessFile(source, "r");
                 FileOutputStream out = new FileOutputStream(tmp)) {
                long end = in.length();
                long start = Math.max(0, end - maxBytes);
                in.seek(start == 0 ? 0 : start - 1);
                int preceding = start == 0 ? '\n' : in.read();
                byte[] data = new byte[(int) (end - start)];
                in.readFully(data);
                int offset = 0;
                if (preceding != '\n') {
                    while (offset < data.length && data[offset++] != '\n') { }
                }
                if (offset < data.length) out.write(data, offset, data.length - offset);
            }
            if (tmp.length() == 0) {
                Files.deleteIfExists(previous.toPath());
                return;
            }
            Files.move(tmp.toPath(), previous.toPath(), StandardCopyOption.REPLACE_EXISTING);
            tmp = null;
        } catch (IOException e) {
            try {
                Files.deleteIfExists(previous.toPath());
            } catch (IOException cleanup) {
                e.addSuppressed(cleanup);
            }
            throw e;
        } finally {
            if (tmp != null) tmp.delete();
        }
    }
}
