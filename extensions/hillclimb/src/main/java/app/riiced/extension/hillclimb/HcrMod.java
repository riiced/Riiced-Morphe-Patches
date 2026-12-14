package app.riiced.extension.hillclimb;

import android.content.Context;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.TextView;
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

    /** Patches stay off until the user taps "About" in the More menu to switch them on. */
    private static final boolean DEFAULT_ENABLED = false;

    /** Position of the "About" row in the More dialog of the 1.75.0 APK. */
    private static final int ABOUT_ROW = 2;

    /**
     * Diagnostic mode: every click that reaches the hook and is not the About row shows a toast
     * with its position and text, and everything is logged under the tag HCR_MOD.
     * Set to false once the toggle works.
     */
    private static final boolean DEBUG_TOASTS = true;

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
        if (context == null) {
            return;
        }
        try {
            final String label = rowLabel(parent, view, position);
            final boolean about = position == ABOUT_ROW || looksLikeAbout(label);
            Log.i("HCR_MOD", "onItemClick position=" + position + " label=" + label + " about=" + about);

            if (about) {
                toggle(context);
            } else if (DEBUG_TOASTS) {
                Toast.makeText(context, "HCR click #" + position + " \"" + label + "\"",
                        Toast.LENGTH_SHORT).show();
            }
        } catch (Throwable t) {
            // Never let the toggle break the menu.
            try {
                Log.e("HCR_MOD", "onMoreItemClick failed", t);
            } catch (Throwable ignored) {
            }
        }
    }

    private static boolean looksLikeAbout(String label) {
        if (label == null) {
            return false;
        }
        final String text = label.toLowerCase(Locale.ROOT);
        // English and Turkish ("Hakkinda" with or without the dotless i).
        return text.contains("about") || text.contains("hakk");
    }

    /** Text of the clicked row: adapter item if it is a string, otherwise the first TextView. */
    private static String rowLabel(AdapterView<?> parent, View view, int position) {
        try {
            if (parent != null) {
                final Object item = parent.getItemAtPosition(position);
                if (item instanceof CharSequence) {
                    return item.toString();
                }
            }
        } catch (Throwable ignored) {
        }
        return textOf(view, 0);
    }

    private static String textOf(View view, int depth) {
        if (view instanceof TextView) {
            final CharSequence text = ((TextView) view).getText();
            return text == null ? null : text.toString();
        }
        if (view instanceof ViewGroup && depth < 3) {
            final ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                final String found = textOf(group.getChildAt(i), depth + 1);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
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
