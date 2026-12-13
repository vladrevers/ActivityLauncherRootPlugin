package net.activitylauncher.plugin.root;

import android.content.ComponentName;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.regex.Pattern;

final class RootLauncher {

    private static final Pattern SAFE_NAME = Pattern.compile("[A-Za-z0-9_.$]+");
    private static final Pattern AM_ERROR =
            Pattern.compile("(?m)^\\s*(Error\\b|Exception\\b|[\\w.$]+Exception\\b)");
    private static final int MAX_COMMAND_LENGTH = 16 * 1024;
    private static final int MAX_OUTPUT = 4 * 1024;
    private static final long TIMEOUT_MS = 30_000;

    private RootLauncher() {}

    @SuppressWarnings("deprecation")
    static String buildCommand(Intent intent) {
        ComponentName c = intent.getComponent();
        if (c == null
                || !SAFE_NAME.matcher(c.getPackageName()).matches()
                || !SAFE_NAME.matcher(c.getClassName()).matches()) {
            throw new IllegalArgumentException("Explicit component required");
        }

        StringBuilder sb = new StringBuilder("am start --user current");
        arg(sb, "-n", c.flattenToString());

        if (intent.getAction() != null) arg(sb, "-a", intent.getAction());

        Uri data = intent.getData();
        if (data != null) arg(sb, "-d", data.toString());

        if (intent.getType() != null) arg(sb, "-t", intent.getType());

        Set<String> categories = intent.getCategories();
        if (categories != null) {
            for (String cat : categories) arg(sb, "-c", cat);
        }

        if (intent.getFlags() != 0) {
            arg(sb, "-f", Integer.toString(intent.getFlags()));
        }

        Bundle extras = intent.getExtras();
        if (extras != null) {
            for (String key : extras.keySet()) {
                Object v = extras.get(key);
                String flag;
                if (v instanceof String) flag = "--es";
                else if (v instanceof Integer) flag = "--ei";
                else if (v instanceof Long) flag = "--el";
                else if (v instanceof Boolean) flag = "--ez";
                else if (v instanceof Float) flag = "--ef";
                else if (v instanceof Double) flag = "--ed";
                else continue;
                sb.append(' ').append(flag).append(' ')
                  .append(quote(key)).append(' ').append(quote(String.valueOf(v)));
            }
        }

        if (sb.length() > MAX_COMMAND_LENGTH) {
            throw new IllegalArgumentException("Intent too large");
        }
        return sb.toString();
    }

    static void run(String command) throws IOException, InterruptedException {
        Process p;
        try {
            p = new ProcessBuilder("su", "-c", command)
                    .redirectErrorStream(true)
                    .start();
        } catch (IOException e) {
            throw new IOException("Root (su) is not available");
        }
        try {
            p.getOutputStream().close();
        } catch (IOException ignored) {
        }

        long deadline = SystemClock.uptimeMillis() + TIMEOUT_MS;
        int code;
        while (true) {
            try {
                code = p.exitValue();
                break;
            } catch (IllegalThreadStateException stillRunning) {
                if (SystemClock.uptimeMillis() > deadline) {
                    p.destroy();
                    throw new IOException("su timed out");
                }
                Thread.sleep(50);
            }
        }

        String out = readCapped(p.getInputStream()).trim();
        p.destroy();
        if (code != 0 || AM_ERROR.matcher(out).find()) {
            throw new IOException(out.isEmpty() ? "su failed with exit code " + code : out);
        }
    }

    private static void arg(StringBuilder sb, String flag, String value) {
        sb.append(' ').append(flag).append(' ').append(quote(value));
    }

    private static String quote(String s) {
        if (s.indexOf('\0') >= 0) throw new IllegalArgumentException("NUL in argument");
        return "'" + s.replace("'", "'\\''") + "'";
    }

    private static String readCapped(InputStream in) throws IOException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        byte[] chunk = new byte[512];
        int n;
        while (buf.size() < MAX_OUTPUT && (n = in.read(chunk)) > 0) {
            buf.write(chunk, 0, n);
        }
        return new String(buf.toByteArray(), StandardCharsets.UTF_8);
    }
}
