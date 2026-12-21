package uk.purposebridge.retro;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;

/** A diagnostic screen: what is this device, and what do its keys send? */
public class MainActivity extends Activity {

    private static final String TEST_URL = "https://purposebridge.zapto.org/";
    private static final int KEY_LOG_SIZE = 30;
    private static final long EXIT_WINDOW_MS = 2000;

    private final Deque<String> keys = new ArrayDeque<>();
    private TextView lastKey;
    private TextView keyLog;
    private TextView results;
    private EditText input;
    private String deviceInfo;
    private long lastBack;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(8 * getResources().getDisplayMetrics().density);
        column.setPadding(pad, pad, pad, pad);

        lastKey = text(column, "Press any key");
        lastKey.setTextSize(18);
        lastKey.setTextColor(Color.rgb(0x33, 0xFF, 0x66));

        deviceInfo = describeDevice();
        results = new TextView(this);

        Button share = button(column, "Share report", this::share);
        button(column, "Copy report", this::copy);
        button(column, "Test HTTPS request", this::testHttps);
        button(column, "Open web page", this::openWebPage);
        column.addView(results);

        input = new EditText(this);
        input.setHint("Type here with T9");
        column.addView(input);

        text(column, deviceInfo);
        text(column, "Keys, newest first (press Back twice to exit):");
        keyLog = text(column, "");

        ScrollView scroll = new ScrollView(this);
        scroll.addView(column);
        setContentView(scroll);
        share.requestFocus();
    }

    /** Every hardware key passes through here. Keys are logged, not consumed. */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
            String line = String.format(Locale.UK, "%s code=%d scan=%d",
                    KeyEvent.keyCodeToString(event.getKeyCode()).replace("KEYCODE_", ""),
                    event.getKeyCode(), event.getScanCode());
            lastKey.setText(line);
            keys.addFirst(line);
            while (keys.size() > KEY_LOG_SIZE) {
                keys.removeLast();
            }
            keyLog.setText(String.join("\n", keys));
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    public void onBackPressed() {
        long now = SystemClock.elapsedRealtime();
        if (lastBack != 0 && now - lastBack < EXIT_WINDOW_MS) {
            super.onBackPressed();
        } else {
            lastBack = now;
            lastKey.setText("BACK: press again to exit");
        }
    }

    private TextView text(LinearLayout parent, String value) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTypeface(Typeface.MONOSPACE);
        parent.addView(view);
        return view;
    }

    private Button button(LinearLayout parent, String label, Runnable action) {
        Button view = new Button(this);
        view.setText(label);
        view.setAllCaps(false);
        view.setOnClickListener((View v) -> action.run());
        view.setBackground(buttonBackground());
        parent.addView(view);
        return view;
    }

    /** The stock focus highlight is too faint to navigate by with a keypad. */
    private StateListDrawable buttonBackground() {
        float density = getResources().getDisplayMetrics().density;
        GradientDrawable focused = new GradientDrawable();
        focused.setColor(Color.rgb(0x1E, 0x5C, 0x30));
        focused.setStroke(Math.round(3 * density), Color.rgb(0x33, 0xFF, 0x66));
        GradientDrawable normal = new GradientDrawable();
        normal.setColor(Color.rgb(0x55, 0x55, 0x55));
        normal.setStroke(Math.round(3 * density), Color.TRANSPARENT);
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[] {android.R.attr.state_focused}, focused);
        states.addState(new int[] {}, normal);
        return states;
    }

    private String describeDevice() {
        DisplayMetrics m = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getRealMetrics(m);
        Configuration c = getResources().getConfiguration();
        return "Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")\n"
                + "Device: " + Build.MANUFACTURER + " " + Build.MODEL + "\n"
                + "ABIs: " + String.join(", ", Build.SUPPORTED_ABIS) + "\n"
                + "Screen: " + m.widthPixels + "x" + m.heightPixels + " px, "
                + m.densityDpi + " dpi\n"
                + "Screen dp: " + c.screenWidthDp + "x" + c.screenHeightDp + "\n"
                + "Keyboard: " + keyboard(c.keyboard)
                + ", navigation: " + navigation(c.navigation) + "\n"
                + "Touchscreen: " + (c.touchscreen == Configuration.TOUCHSCREEN_NOTOUCH
                        ? "none" : "yes") + "\n"
                + "Play Services package: " + packageVersion("com.google.android.gms") + "\n"
                + "Play Store package: " + packageVersion("com.android.vending");
    }

    private static String keyboard(int value) {
        switch (value) {
            case Configuration.KEYBOARD_NOKEYS: return "none";
            case Configuration.KEYBOARD_QWERTY: return "qwerty";
            case Configuration.KEYBOARD_12KEY: return "12-key";
            default: return "undefined";
        }
    }

    private static String navigation(int value) {
        switch (value) {
            case Configuration.NAVIGATION_NONAV: return "none";
            case Configuration.NAVIGATION_DPAD: return "d-pad";
            case Configuration.NAVIGATION_TRACKBALL: return "trackball";
            case Configuration.NAVIGATION_WHEEL: return "wheel";
            default: return "undefined";
        }
    }

    /** microG installs under the Google package name, so check its version string. */
    private String packageVersion(String name) {
        try {
            PackageInfo info = getPackageManager().getPackageInfo(name, 0);
            return info.versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "not installed";
        }
    }

    private String report() {
        return "Retro " + getString(R.string.version) + "\n" + deviceInfo
                + "\n\nTyped: " + input.getText()
                + "\nResults:\n" + results.getText()
                + "\nKeys, newest first:\n" + String.join("\n", keys);
    }

    private void share() {
        Intent send = new Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_SUBJECT, "Retro device report")
                .putExtra(Intent.EXTRA_TEXT, report());
        start(Intent.createChooser(send, "Share report"), "Share");
    }

    private void copy() {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(ClipData.newPlainText("Retro report", report()));
        results.append("Report copied\n");
    }

    private void openWebPage() {
        start(new Intent(Intent.ACTION_VIEW, Uri.parse(TEST_URL)), "Open web page");
    }

    private void start(Intent intent, String what) {
        try {
            startActivity(intent);
            results.append(what + ": handed to the system\n");
        } catch (RuntimeException e) {
            results.append(what + " failed: " + e.getClass().getSimpleName() + "\n");
        }
    }

    private void testHttps() {
        results.append("HTTPS: requesting...\n");
        new Thread(() -> {
            String outcome;
            try {
                HttpURLConnection connection =
                        (HttpURLConnection) new URL(TEST_URL).openConnection();
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(10000);
                try {
                    outcome = "HTTP " + connection.getResponseCode();
                } finally {
                    connection.disconnect();
                }
            } catch (IOException e) {
                outcome = e.getClass().getSimpleName() + ": " + e.getMessage();
            }
            String line = "HTTPS: " + outcome + "\n";
            runOnUiThread(() -> results.append(line));
        }).start();
    }
}
