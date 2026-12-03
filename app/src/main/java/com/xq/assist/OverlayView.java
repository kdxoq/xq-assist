package com.xq.assist;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

public class OverlayView extends View {

    public volatile int[] best = null;
    public volatile String info = "";

    public OverlayView(Context c) {
        super(c);
        setWillNotDraw(false);
    }

    public OverlayView(Context c, AttributeSet a) {
        super(c, a);
        setWillNotDraw(false);
    }

    public void clear() {
        best = null;
        info = "";
        postInvalidate();
    }

    @Override
    protected void onDraw(Canvas cv) {
        super.onDraw(cv);
        if (best == null || best.length < 4) return;

        float gw = BoardRecognizer.lastGridW > 0 ? BoardRecognizer.lastGridW : 110;
        float gh = BoardRecognizer.lastGridH > 0 ? BoardRecognizer.lastGridH : 110;
        float radius = Math.max(24, Math.min(gw, gh) * 0.42f);

        Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(Math.max(4, gw / 16f));

        ring.setColor(0xCC00E676);
        cv.drawCircle(best[0], best[1], radius, ring);
        ring.setColor(0xCCFF5252);
        cv.drawCircle(best[2], best[3], radius, ring);

        Paint arrow = new Paint(Paint.ANTI_ALIAS_FLAG);
        arrow.setColor(0xCC00E676);
        arrow.setStyle(Paint.Style.STROKE);
        arrow.setStrokeWidth(Math.max(5, gw / 12f));
        cv.drawLine(best[0], best[1], best[2], best[3], arrow);

        double ang = Math.atan2(best[3] - best[1], best[2] - best[0]);
        float headLen = Math.max(20, gw * 0.30f);
        float spread = 0.45f;
        cv.drawLine(best[2], best[3],
                (float) (best[2] - headLen * Math.cos(ang - spread)),
                (float) (best[3] - headLen * Math.sin(ang - spread)), arrow);
        cv.drawLine(best[2], best[3],
                (float) (best[2] - headLen * Math.cos(ang + spread)),
                (float) (best[3] - headLen * Math.sin(ang + spread)), arrow);

        if (info != null && !info.isEmpty()) {
            Paint bg = new Paint();
            bg.setColor(0x66000000);
            float tx = Math.max(20, BoardRecognizer.lastTop - Math.max(56, gh * 0.55f));
            float th = Math.max(48, gh * 0.48f);
            cv.drawRect(20, tx - th * 0.8f,
                    Math.max(360, best[0] + 420), tx + th * 0.3f, bg);

            Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
            tp.setColor(0xFFFFFFFF);
            tp.setTextSize(th * 0.8f);
            tp.setShadowLayer(6, 2, 2, 0xFF000000);
            cv.drawText(info, 32, tx, tp);
        }
    }
}
