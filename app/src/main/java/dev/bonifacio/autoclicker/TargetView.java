package dev.bonifacio.autoclicker;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/**
 * A "mira" que fica flutuando na tela. O clique acontece exatamente no centro dela.
 * Desenhamos tudo na mão com Canvas — sem imagem, fica leve e nítido em qualquer tela.
 */
final class TargetView extends View {

    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cross = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float density;

    TargetView(Context c) {
        super(c);
        density = c.getResources().getDisplayMetrics().density;

        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(3 * density);
        ring.setColor(0xFF7C5CFF);

        fill.setColor(0x447C5CFF);

        cross.setColor(0xFFFFFFFF);
        cross.setStrokeWidth(2 * density);
    }

    @Override
    protected void onDraw(Canvas cv) {
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float r = Math.min(cx, cy) - ring.getStrokeWidth();

        cv.drawCircle(cx, cy, r, fill);   // fundo translúcido
        cv.drawCircle(cx, cy, r, ring);   // anel roxo
        cv.drawLine(cx - r * 0.5f, cy, cx + r * 0.5f, cy, cross); // cruz
        cv.drawLine(cx, cy - r * 0.5f, cx, cy + r * 0.5f, cross);
        cv.drawCircle(cx, cy, 3 * density, cross); // ponto central = onde clica
    }
}
