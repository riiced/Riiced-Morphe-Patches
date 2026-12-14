package app.riiced.extension.hillclimb;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import java.util.Locale;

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

    /** Patches stay off until the user taps TikTok button in the game menu. */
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
     * Hooked at the very start of MainActivity.openUrl(String), which the game's native menu
     * calls for its link buttons. When the URL is the TikTok link, flips the mod on/off, shows a
     * toast and returns true so the hook skips opening TikTok. Any other URL returns false and
     * opens normally. Called from the native engine thread, so UI work is posted to the main thread.
     */
    public static boolean onOpenUrl(String url) {
        try {
            if (url == null || !url.toLowerCase(Locale.ROOT).contains("tiktok.com")) {
                return false;
            }
            final Context context = applicationContext();
            if (context == null) {
                return false;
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
            return true;
        } catch (Throwable t) {
            // Never let the toggle break the menu: open the URL as usual.
            return false;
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
