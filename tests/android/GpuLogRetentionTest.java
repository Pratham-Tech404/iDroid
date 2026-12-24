// SPDX-License-Identifier: GPL-3.0-or-later
package dev.idroid.panel;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public final class GpuLogRetentionTest {
    public static void main(String[] args) throws Exception {
        File home = Files.createTempDirectory("gpu-retention").toFile();
        try {
            File source = new File(home, "gpu-host.log");
            File previous = new File(home, "gpu-host.previous.log");
            Files.write(source.toPath(), "partial-old-line\nfirst\nsecond\n".getBytes(StandardCharsets.UTF_8));
            GpuLogRetention.preserveTail(home, "gpu-host.log", "gpu-host.previous.log", 12);
            String saved = new String(Files.readAllBytes(previous.toPath()), StandardCharsets.UTF_8);
            if (!"second\n".equals(saved)) throw new AssertionError("tail is not line aligned: " + saved);

            Files.write(previous.toPath(), "stale snapshot".getBytes(StandardCharsets.UTF_8));
            File notDirectory = new File(home, "not-a-directory");
            Files.write(notDirectory.toPath(), new byte[] { 1 });
            try {
                GpuLogRetention.preserveTail(source, previous, notDirectory, 64);
                throw new AssertionError("expected replacement failure");
            } catch (IOException expected) {
                if (previous.exists()) throw new AssertionError("failed replacement left stale snapshot");
            }

            Files.write(previous.toPath(), "stale snapshot".getBytes(StandardCharsets.UTF_8));
            GpuLogRetention.preserveTail(home, "missing.log", "gpu-host.previous.log", 64);
            if (previous.exists()) throw new AssertionError("missing source retained stale snapshot");
        } finally {
            File[] files = home.listFiles();
            if (files != null) for (File file : files) Files.deleteIfExists(file.toPath());
            Files.deleteIfExists(home.toPath());
        }
    }
}
