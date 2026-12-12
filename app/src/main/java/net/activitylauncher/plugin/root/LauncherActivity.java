package net.activitylauncher.plugin.root;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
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
            Toast.makeText(this, "Invalid request", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        new Thread(() -> {
            String error = null;
            try {
                RootLauncher.run(command);
            } catch (Exception e) {
                error = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            }
            final String err = error;
            runOnUiThread(() -> {
                if (err != null) {
                    Toast.makeText(this, err.length() > 200 ? err.substring(0, 200) + "..." : err,
                            Toast.LENGTH_LONG).show();
                }
                finish();
            });
        }, "root-launch").start();
    }
}
