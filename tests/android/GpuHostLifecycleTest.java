// SPDX-License-Identifier: GPL-3.0-or-later
package dev.idroid.panel;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public final class GpuHostLifecycleTest {
    public static void main(String[] args) throws Exception {
        File home = Files.createTempDirectory("gpu-lifecycle").toFile();
        File hostLog = new File(home, "gpu-host.log");
        File log = new File(home, "gpu-host-lifecycle.log");
        try {
            Files.write(hostLog.toPath(),
                    "startup\ngpu-host: pid=4321\ngpu-host: listening on @gpu\n".getBytes(StandardCharsets.UTF_8));
            long pid = GpuHostLifecycle.readPid(hostLog, 0);
            if (pid != 4321L) throw new AssertionError("native PID not read: " + pid);
            GpuHostLifecycle.appendExit(log, "boot-a", pid, "system", "YES", 17, 1234L);
            String first = new String(Files.readAllBytes(log.toPath()), StandardCharsets.UTF_8);
            if (!first.contains("time_ms=1234") || !first.contains("boot=boot-a")
                    || !first.contains("event=exit pid=4321 status=17") || !first.contains("driver=system")
                    || !first.contains("probe=YES"))
                throw new AssertionError("missing lifecycle fields: " + first);

            StringBuilder large = new StringBuilder();
            while (large.length() < GpuHostLifecycle.MAX_BYTES)
                large.append("old diagnostic record\n");
            Files.write(log.toPath(), large.toString().getBytes(StandardCharsets.UTF_8));
            GpuHostLifecycle.appendExit(log, "boot-b", -1, "turnip", "APPS", 9, 5678L);
            byte[] bytes = Files.readAllBytes(log.toPath());
            String bounded = new String(bytes, StandardCharsets.UTF_8);
            if (bytes.length > GpuHostLifecycle.MAX_BYTES || !bounded.contains("boot=boot-b")
                    || bounded.contains("old diagnostic record"))
                throw new AssertionError("lifecycle history was not bounded");
        } finally {
            Files.deleteIfExists(log.toPath());
            Files.deleteIfExists(hostLog.toPath());
            Files.deleteIfExists(home.toPath());
        }
    }
}
