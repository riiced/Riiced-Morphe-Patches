package app.riiced.extension.hillclimb;

import android.content.Context;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Toast;

/**
 * Runtime helper for the Hill Climb Racing patches.
 *
 * All logic lives here (plain, compiler-checked Java) so the injected smali only has to
 * contain a single static call. Every public method is crash-proof: any failure is swallowed
 * and the game simply behaves as if the patch was not there.
 */
@SuppressWarnings("unused")
public final class HcrMod {

    private static final String PREFS = "hcr_morphe_mod";
    private static final String KEY_ENABLED = "enabled";

    /** Patches are active until the user taps "About" in the More menu to switch them off. */
    private static final boolean DEFAULT_ENABLED = true;

    /** Position of the "About" row in the More dialog of the 1.75.0 APK. */
    private static final int ABOUT_ROW = 2;

    /** -1 = not loaded yet, 0 = off, 1 = on. */
    private static volatile int state = -1;

    private HcrMod() {
    }

    /** Called by every gated patch (ads, rewarded video, free store). Safe on any thread. */
    public static boolean isEnabled() {
        final int cached = state;
        if (cached >= 0) {
            return cached == 1;
        }
        try {
            final Context context = applicationContext();
            if (context == null) {
                // Too early (no Application yet): use the default but do not cache it.
                return DEFAULT_ENABLED;
            }
            final boolean enabled = readEnabled(context);
            state = enabled ? 1 : 0;
            return enabled;
        } catch (Throwable t) {
            return DEFAULT_ENABLED;
        }
    }

    /**
     * Hooked at the very start of MainActivity.onItemClick(AdapterView, View, int, long).
     * Toggles the patches when the "About" row is tapped; the original method then runs untouched.
     */
    public static void onMoreItemClick(Context context, AdapterView<?> parent, View view, int position) {
        if (position != ABOUT_ROW || context == null) {
            return;
        }
        try {
            toggle(context);
        } catch (Throwable ignored) {
            // Never let the toggle break the menu.
        }
    }

    private static void toggle(Context context) {
        final Context app = context.getApplicationContext() != null
                ? context.getApplicationContext()
                : context;

        final boolean next = !readEnabled(app);
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_ENABLED, next)
                .apply();
        state = next ? 1 : 0;

        Toast.makeText(context, next ? "Hill Climb mod: ON" : "Hill Climb mod: OFF",
                Toast.LENGTH_SHORT).show();
    }

    private static boolean readEnabled(Context context) {
        try {
            return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .getBoolean(KEY_ENABLED, DEFAULT_ENABLED);
        } catch (Throwable t) {
            return DEFAULT_ENABLED;
        }
    }

    private static Context applicationContext() {
        try {
            final Object app = Class.forName("android.app.ActivityThread")
                    .getMethod("currentApplication")
                    .invoke(null);
            return app instanceof Context ? (Context) app : null;
        } catch (Throwable t) {
            return null;
        }
    }
}
