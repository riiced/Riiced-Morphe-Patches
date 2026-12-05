package app.riiced.extension.chesscom.hint;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;

import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import app.riiced.extension.chesscom.Utils;
import app.riiced.extension.chesscom.board.Board;
import app.riiced.extension.chesscom.board.BoardViews;
import app.riiced.extension.chesscom.settings.MorpheSettingsActivity;
import app.riiced.extension.chesscom.stockfish.Engine;

/** Separate live-game Stockfish hint controller. It never calls the original Analysis/Arrows code. */
public final class Hint {
    private static final Set<String> LIVE_SCREENS = new HashSet<>(Arrays.asList(
        "com.chess.realchess.ui.game.RealGameActivity",
        "com.chess.realchess.ui.wait.WaitGameActivity",
        "com.chess.features.daily.DailyGameActivity",
        "com.chess.features.connectedboards.ConnectedBoardGameActivity",
        "com.chess.features.live.LiveGameActivity",
        "com.chess.features.live.LiveGameActivityV2"
    ));
    private static final int[] COLORS = {0xA81E8CFF, 0x8F1E8CFF, 0x761E8CFF, 0x5D1E8CFF, 0x441E8CFF};
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "MorpheHintStockfish");
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY);
        return thread;
    });
    private static final Engine ENGINE = new Engine();
    private static final Map<View, State> STATES = new HashMap<>();
    private static volatile String wanted;
    private static WeakReference<View> wantedScreen = new WeakReference<>(null);
    private static volatile boolean searching;
    private static Method fenGetter;

    private Hint() {}

    static final class State {
        final View board;
        final View layer;
        int[][] moves = new int[0][];
        int stage;
        State(View board, View layer) { this.board = board; this.layer = layer; }
        void clear() { stage = 0; moves = new int[0][]; }
    }

    public static void attach(ViewGroup pieceView) {
        if (pieceView == null) return;
        try {
            Object host = BoardViews.host(pieceView);
            if (!(host instanceof View)) return;
            View board = (View) host;
            synchronized (STATES) {
                if (STATES.containsKey(board)) return;
                HintLayer layer = new HintLayer(pieceView, board);
                State state = new State(board, layer);
                pieceView.addView(layer, BoardViews.indexUnderMovingPieces(pieceView));
                if (BoardViews.isV2Pieces(pieceView)) layer.setZ(1f);
                BoardViews.fill(pieceView, layer);
                STATES.put(board, state);
                onPosition(BoardViews.position(board));
            }
        } catch (Throwable throwable) {
            Utils.logError("Hint layer failed", throwable);
        }
    }

    public static void onPosition(Object position) {
        if (position == null || !MorpheSettingsActivity.hintEnabled()) return;
        Activity activity = Utils.topActivity();
        if (activity == null || !isLive(activity.getClass().getName())) return;
        String fen = fen(position);
        if (fen == null) return;
        View decor = activity.getWindow().getDecorView();
        State state = stateNear(decor);
        if (state != null) {
            state.clear();
            invalidate(state);
        }
        if (fen.equals(wanted) && wantedScreen.get() == decor) return;
        wanted = fen;
        wantedScreen = new WeakReference<>(decor);
        if (searching) ENGINE.stopSearch();
        WORKER.execute(() -> analyse(fen, new WeakReference<>(decor)));
    }

    private static boolean isLive(String name) {
        if (LIVE_SCREENS.contains(name)) return true;
        String lower = name.toLowerCase();
        return (lower.contains("live") || lower.contains("daily"))
            && !lower.contains("archive") && !lower.contains("analysis") && !lower.contains("review");
    }

    private static void analyse(String fen, WeakReference<View> screen) {
        if (!fen.equals(wanted)) return;
        Context context = Utils.context();
        if (context == null) return;
        if (!ENGINE.ready() && !ENGINE.start(context)) return;
        searching = true;
        Engine.Result result;
        try {
            result = ENGINE.analyse(fen, 18, MorpheSettingsActivity.hintLines(), null);
        } finally {
            searching = false;
        }
        if (!fen.equals(wanted) || !result.valid()) return;
        int[][] moves = squares(result.moves);
        MAIN.post(() -> {
            View view = screen.get();
            State state = view == null ? null : stateNear(view);
            if (state != null && fen.equals(wanted)) {
                state.moves = moves;
                state.clear();
                invalidate(state);
            }
        });
    }

    private static int[][] squares(List<String> moves) {
        List<int[]> result = new ArrayList<>();
        for (String move : moves) {
            if (move == null || move.length() < 4) continue;
            result.add(new int[]{move.charAt(0) - 'a' + 8 * (move.charAt(1) - '1'),
                move.charAt(2) - 'a' + 8 * (move.charAt(3) - '1')});
        }
        return result.toArray(new int[result.size()][]);
    }

    public static void press(View view) {
        State state = stateNear(view);
        if (state == null || state.moves.length == 0) {
            Utils.toast("Hint is still calculating");
            return;
        }
        state.stage = state.stage == 1 ? 2 : 1;
        invalidate(state);
    }

    public static boolean hasHint(View view) {
        State state = stateNear(view);
        return state != null && state.moves.length > 0;
    }

    private static State stateNear(View view) {
        if (view == null) return null;
        View root = view.getRootView();
        synchronized (STATES) {
            State fallback = null;
            for (State state : STATES.values()) {
                if (state.board.getRootView() != root) continue;
                if (state.board.isShown()) return state;
                fallback = state;
            }
            return fallback;
        }
    }

    private static void invalidate(State state) {
        state.layer.invalidate();
        state.board.invalidate();
        synchronized (STATES) {
            // The layer is a child of the piece view; invalidating the board also schedules its redraw.
            for (View board : STATES.keySet()) if (board.getRootView() == state.board.getRootView()) board.invalidate();
        }
    }

    static void draw(Canvas canvas, View board, float size, View layer, Paint paint, Path path) {
        State state;
        synchronized (STATES) { state = STATES.get(board); }
        if (state == null || state.stage == 0) return;
        boolean flip = BoardViews.flip(board);
        int count = Math.min(MorpheSettingsActivity.hintLines(), state.moves.length);
        if (state.stage == 1) {
            for (int i = 0; i < count; i++) {
                int square = state.moves[i][0];
                paint.setColor(COLORS[Math.min(i, COLORS.length - 1)]);
                canvas.drawRect(Board.left(square, flip, size), Board.top(square, flip, size),
                    Board.left(square, flip, size) + size, Board.top(square, flip, size) + size, paint);
            }
        } else {
            for (int i = count - 1; i >= 0; i--) {
                paint.setColor(COLORS[Math.min(i, COLORS.length - 1)]);
                drawArrow(canvas, path, paint, state.moves[i][0], state.moves[i][1], size, flip);
            }
        }
    }

    private static void drawArrow(Canvas canvas, Path path, Paint paint, int from, int to, float size, boolean flip) {
        float x1 = Board.left(from, flip, size) + size / 2, y1 = Board.top(from, flip, size) + size / 2;
        float x2 = Board.left(to, flip, size) + size / 2, y2 = Board.top(to, flip, size) + size / 2;
        float dx = x2 - x1, dy = y2 - y1, length = (float) Math.hypot(dx, dy);
        if (length <= 0) return;
        float ux = dx / length, uy = dy / length, px = -uy, py = ux;
        float tail = size * .12f, head = size * .28f, half = size * .13f;
        float tx = x2 - ux * tail, ty = y2 - uy * tail;
        path.reset();
        path.moveTo(x1 + px * half, y1 + py * half);
        path.lineTo(tx + px * half, ty + py * half);
        path.lineTo(tx + px * half * 1.2f - ux * head, ty + py * half * 1.2f - uy * head);
        path.lineTo(x2, y2);
        path.lineTo(tx - px * half * 1.2f - ux * head, ty - py * half * 1.2f - uy * head);
        path.lineTo(tx - px * half, ty - py * half);
        path.lineTo(x1 - px * half, y1 - py * half);
        path.close();
        canvas.drawPath(path, paint);
    }

    private static String fen(Object position) {
        try {
            if (fenGetter == null) fenGetter = findFenGetter(position.getClass());
            if (fenGetter == null) return null;
            Object value = fenGetter.invoke(position);
            if (!(value instanceof String)) return null;
            String[] fields = ((String) value).trim().split(" +");
            if (fields.length != 6 || fields[0].split("/", -1).length != 8) return null;
            StringBuilder result = new StringBuilder(fields[0]);
            for (int i = 1; i < fields.length; i++) result.append(' ').append(fields[i]);
            return result.toString();
        } catch (Throwable ignored) { return null; }
    }

    private static Method findFenGetter(Class<?> type) {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            for (Class<?> api : c.getInterfaces()) {
                for (Method method : api.getMethods()) {
                    if (method.getParameterTypes().length == 0 && method.getReturnType() == String.class
                        && !method.getName().equals("toString")) return method;
                }
            }
        }
        return null;
    }
}
