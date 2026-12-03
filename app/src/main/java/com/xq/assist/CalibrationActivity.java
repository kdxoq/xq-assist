package com.xq.assist;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Toast;

public class CalibrationActivity extends Activity {

    private Bitmap shot;
    private View view;

    private final int[] tapSX = new int[4];
    private final int[] tapSY = new int[4];
    private int tapCount = 0;

    private float scale = 1f;
    private float offX = 0f;
    private float offY = 0f;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);

        new Thread(() -> {
            final Bitmap b = Capture.grabPipe();
            runOnUiThread(() -> {
                if (b == null) {
                    Toast.makeText(this, "截屏失败：检查 root 授权", Toast.LENGTH_LONG).show();
                    finish();
                    return;
                }
                shot = b;
                setupView();
            });
        }, "xq-calib-capture").start();
    }

    private void setupView() {
        view = new View(this) {
            @Override
            protected void onDraw(Canvas cv) {
                cv.drawColor(0xFF000000);

                float vw = getWidth(), vh = getHeight();
                float sw = shot.getWidth(), sh = shot.getHeight();
                scale = Math.min(vw / sw, vh / sh);
                offX = (vw - sw * scale) / 2f;
                offY = (vh - sh * scale) / 2f;

                Paint img = new Paint();
                img.setFilterBitmap(true);
                cv.save();
                cv.translate(offX, offY);
                cv.scale(scale, scale);
                cv.drawBitmap(shot, 0, 0, img);
                cv.restore();

                Paint mark = new Paint(Paint.ANTI_ALIAS_FLAG);
                mark.setStyle(Paint.Style.STROKE);
                mark.setStrokeWidth(5);

                for (int i = 0; i < tapCount; i++) {
                    float dx = offX + tapSX[i] * scale;
                    float dy = offY + tapSY[i] * scale;
                    mark.setColor(i == 0 ? 0xFFFFEB3B : 0xFF00E5FF);
                    cv.drawCircle(dx, dy, 28, mark);
                    Paint lab = new Paint(Paint.ANTI_ALIAS_FLAG);
                    lab.setColor(0xFFFFFFFF);
                    lab.setTextSize(38);
                    lab.setShadowLayer(5, 2, 2, 0xFF000000);
                    cv.drawText(String.valueOf(i + 1), dx + 34, dy - 18, lab);
                }

                Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
                txt.setColor(0xFFFFFFFF);
                txt.setTextSize(44);
                txt.setShadowLayer(6, 2, 2, 0xFF000000);
                String hint;
                switch (tapCount) {
                    case 0: hint = "1/4 点棋盘左上角最外交叉点"; break;
                    case 1: hint = "2/4 点右上角最外交叉点"; break;
                    case 2: hint = "3/4 点右下角最外交叉点"; break;
                    case 3: hint = "4/4 点左下角最外交叉点"; break;
                    default: hint = "校验中…"; break;
                }
                cv.drawText(hint, 40, 80, txt);

                Paint bar = new Paint();
                bar.setColor(0x99000000);
                cv.drawRect(24, 34, getWidth() - 24, 108, bar);
            }

            @Override
            public boolean onTouchEvent(MotionEvent e) {
                if (e.getAction() != MotionEvent.ACTION_DOWN) return true;
                if (shot == null || tapCount >= 4) return true;

                float vx = e.getX(), vy = e.getY();
                float sx = (vx - offX) / scale;
                float sy = (vy - offY) / scale;

                if (sx < 0 || sy < 0
                        || sx > shot.getWidth() || sy > shot.getHeight()) return true;

                tapSX[tapCount] = (int) sx;
                tapSY[tapCount] = (int) sy;
                tapCount++;
                invalidate();

                if (tapCount == 4) validateAndSave();
                return true;
            }
        };

        setContentView(view);
        hideSystemBars();
    }

    private void hideSystemBars() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
    }

    private void validateAndSave() {
        int x0 = tapSX[0], y0 = tapSY[0];
        int x1 = tapSX[1];
        int y3 = tapSY[3];

        int gridW = (x1 - x0) / 8;
        int gridH = (y3 - y0) / 9;

        String err = null;

        if (tapSX[1] <= tapSX[0] || tapSY[3] <= tapSY[0]) {
            err = "点的顺序不对：必须是 左上 → 右上 → 右下 → 左下";
        } else if (tapSX[3] <= tapSX[0] || tapSY[1] <= tapSY[0]) {
            err = "右上点和左下点位置异常，请重标";
        } else if (gridW < 80 || gridW > 200) {
            err = "横向格宽 " + gridW + " 不在 80–200 区间，左上/右上点没点到交叉点";
        } else if (gridH < 80 || gridH > 200) {
            err = "纵向格高 " + gridH + " 不在 80–200 区间，左上/左下点没点到交叉点";
        } else if (Math.abs(gridW - gridH) > Math.max(gridW, gridH) / 4) {
            err = "格宽 " + gridW + " 与格高 " + gridH
                    + " 相差超过 25%，棋盘不是正方形格子，四点有误";
        } else if (x0 + 8 * gridW > shot.getWidth() || y0 + 9 * gridH > shot.getHeight()) {
            err = "棋盘范围超出屏幕，请把整个棋盘显示完整再标定";
        }

        if (err != null) {
            Toast.makeText(this, err, Toast.LENGTH_LONG).show();
            tapCount = 0;
            if (view != null) view.invalidate();
            return;
        }

        SharedPreferences sp = getSharedPreferences("xq", MODE_PRIVATE);
        sp.edit()
                .putInt("bl", x0)
                .putInt("bt", y0)
                .putInt("gw", gridW)
                .putInt("gh", gridH)
                .putBoolean("calib", true)
                .apply();

        Config.BOARD_LEFT = x0;
        Config.BOARD_TOP = y0;
        Config.GRID_W = gridW;
        Config.GRID_H = gridH;

        BoardRecognizer.lastLeft = x0;
        BoardRecognizer.lastTop = y0;
        BoardRecognizer.lastGridW = gridW;
        BoardRecognizer.lastGridH = gridH;

        Toast.makeText(this,
                "标定成功\nleft=" + x0 + "  top=" + y0
                        + "\ngridW=" + gridW + "  gridH=" + gridH,
                Toast.LENGTH_LONG).show();
        finish();
    }
}
