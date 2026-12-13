package net.activitylauncher.plugin.root;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import java.net.URISyntaxException;

public class LauncherActivity extends Activity {

    private static final String ACTION = "activitylauncher.intent.action.LAUNCH_ACTIVITY";
    private static final String EXTRA_INTENT = "intent";
    private static final String LEGACY_EXTRA_INTENT = "extra_intent";
    private static final int MAX_URI_LENGTH = 8 * 1024;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final Context app = getApplicationContext();

        final String command;
        try {
            Intent in = getIntent();
            if (in == null || !ACTION.equals(in.getAction())) throw new IllegalArgumentException();

            String uri = in.getStringExtra(EXTRA_INTENT);
            if (uri == null) uri = in.getStringExtra(LEGACY_EXTRA_INTENT);
            if (uri == null || uri.length() > MAX_URI_LENGTH) throw new IllegalArgumentException();

            Intent target = Intent.parseUri(uri, Intent.URI_INTENT_SCHEME);
            command = RootLauncher.buildCommand(target);
        } catch (URISyntaxException | RuntimeException e) {
            toast(app, "Invalid request", Toast.LENGTH_SHORT);
            finish();
            return;
        }

        new Thread(() -> launch(app, command), "root-launch").start();
        finish();
    }

    private static void launch(Context app, String command) {
        try {
            RootLauncher.run(command);
        } catch (Exception e) {
            String message = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            toast(app, message.length() > 200 ? message.substring(0, 200) + "..." : message,
                    Toast.LENGTH_LONG);
        }
    }

    private static void toast(Context app, String message, int duration) {
        new Handler(Looper.getMainLooper()).post(
                () -> Toast.makeText(app, message, duration).show());
    }
}
