package app.riiced.extension.chesscom.hint;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.FrameLayout;

import java.lang.reflect.Method;

import app.riiced.extension.chesscom.Utils;
import app.riiced.extension.chesscom.settings.MorpheSettingsActivity;
import app.riiced.extension.chesscom.theme.Accent;

/** A separate BottomButton wrapper for the two-stage live-game Hint action. */
public final class HintButton extends FrameLayout {
    private static final String BOTTOM_BUTTON = "com.chess.internal.views.BottomButton";
    private View button;
    private Method setColor;

    public HintButton(Context context, AttributeSet attrs) {
        super(context, attrs);
        if (!MorpheSettingsActivity.hintEnabled()) {
            setVisibility(GONE);
            return;
        }
        try {
            Class<?> type = Class.forName(BOTTOM_BUTTON);
            button = (View) type.getConstructor(Context.class, AttributeSet.class).newInstance(context, attrs);
            button.setId(NO_ID);
            setColor = type.getMethod("setColor", int.class);
            addView(button, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
            setContentDescription(null);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            button.setOnClickListener(view -> Hint.press(this));
        } catch (Throwable throwable) {
            Utils.logError("Hint button failed", throwable);
            setVisibility(GONE);
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        refresh();
    }

    private void refresh() {
        if (button == null || setColor == null) return;
        try {
            if (Hint.hasHint(this)) setColor.invoke(button, Accent.current());
        } catch (Throwable throwable) {
            Utils.logError("Hint button tint failed", throwable);
        }
    }
}
