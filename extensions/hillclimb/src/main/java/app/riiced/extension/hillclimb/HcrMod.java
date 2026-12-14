package app.riiced.extension.hillclimb;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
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

    /** Patches stay off until the user taps "More apps" in the game's More menu. */
    private static final boolean DEFAULT_ENABLED = false;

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
     * Hooked at the very start of MainActivity.moreApps() (public static, no arguments), which the
     * game's native More screen calls when "More apps" is tapped. Flips the mod on/off and shows a
     * toast. The hook returns right after this call, so the Play Store is not opened.
     * Called from the native engine thread, so everything UI related is posted to the main thread.
     */
    public static void onMoreApps() {
        try {
            final Context context = applicationContext();
            if (context == null) {
                return;
            }
            final boolean next = !readEnabled(context);
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean(KEY_ENABLED, next)
                    .apply();
            state = next ? 1 : 0;
            Log.i("HCR_MOD", "toggled, enabled=" + next);

            final String message = next ? "Hill Climb mod: ON" : "Hill Climb mod: OFF";
            new Handler(Looper.getMainLooper()).post(new Runnable() {
                @Override
                public void run() {
                    try {
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
                    } catch (Throwable ignored) {
                    }
                }
            });
        } catch (Throwable t) {
            // Never let the toggle break the menu.
        }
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
