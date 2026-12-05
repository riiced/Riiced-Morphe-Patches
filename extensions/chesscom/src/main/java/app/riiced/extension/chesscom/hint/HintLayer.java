package app.riiced.extension.chesscom.hint;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;
import android.view.ViewGroup;

import app.riiced.extension.chesscom.board.Board;
import app.riiced.extension.chesscom.board.BoardViews;

/** Draws Hint output without touching the original Arrows/MarksLayer renderer. */
final class HintLayer extends View {
    private final ViewGroup pieceView;
    private final View board;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    HintLayer(ViewGroup pieceView, View board) {
        super(pieceView.getContext());
        this.pieceView = pieceView;
        this.board = board;
        setWillNotDraw(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float size = BoardViews.squareSize(board, pieceView);
        if (size <= 0) return;
        Hint.draw(canvas, board, size, this, paint, path);
    }
}
