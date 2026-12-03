package com.xq.assist;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.os.IBinder;
import android.view.Gravity;
import android.view.WindowManager;

public class AssistService extends Service {

    private Thread worker;
    private volatile boolean running = true;

    private WindowManager wm;
    private OverlayView overlay;

    private final XiangqiEngine engine = new XiangqiEngine();

    private char[][] candidate = null;
    private char[][] stable = null;
    private int turn = 1;

    @Override
    public void onCreate() {
        super.onCreate();
        startForegroundNotice();

        if (!RootShell.init()) {
            stopSelf();
            return;
        }
        RootShell.grantOverlay(getPackageName());

        SharedPreferences sp = getSharedPreferences("xq", MODE_PRIVATE);
        if (sp.getBoolean("calib", false)) {
            Config.BOARD_LEFT = sp.getInt("bl", Config.BOARD_LEFT);
            Config.BOARD_TOP  = sp.getInt("bt", Config.BOARD_TOP);
            Config.GRID_W     = sp.getInt("gw", Config.GRID_W);
            Config.GRID_H     = sp.getInt("gh", Config.GRID_H);
        }

        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        overlay = new OverlayView(this);

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;

        try {
            wm.addView(overlay, lp);
        } catch (Exception e) {
            // 悬浮窗权限未到位
        }

        BoardRecognizer.initTemplates();

        worker = new Thread(this::loop, "xq-worker");
        worker.start();
    }

    private void startForegroundNotice() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        NotificationChannel ch = new NotificationChannel(
                "xq", "XQ Assist", NotificationManager.IMPORTANCE_LOW);
        nm.createNotificationChannel(ch);

        Notification n = new Notification.Builder(this, "xq")
                .setContentTitle("XQ Assist 运行中")
                .setContentText("识别棋盘并给出建议着法")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .setOngoing(true)
                .build();
        startForeground(1, n);
    }

    private void loop() {
        while (running) {
            if (!FocusCheck.isGameForeground()) {
                overlay.clear();
                candidate = null;
                stable = null;
                sleep(900);
                continue;
            }

            Bitmap shot = Capture.grabPipe();
            if (shot == null) {
                sleep(350);
                continue;
            }

            Bitmap board = BoardRecognizer.locate(shot);
            if (board == null) {
                overlay.clear();
                sleep(450);
                continue;
            }

            char[][] cur = BoardRecognizer.recognize(board);

            if (!FenUtil.validate(cur)) {
                sleep(250);
                continue;
            }

            if (candidate == null || !BoardRecognizer.same(cur, candidate)) {
                candidate = cur;
                sleep(200);
                continue;
            }

            if (stable != null && BoardRecognizer.same(cur, stable)) {
                sleep(250);
                continue;
            }

            int mover = moverColor(stable, cur);
            if (mover != 0) {
                turn = -mover;
            }
            stable = cur;

            if (turn != 1) {
                overlay.info = "等待对方走子";
                overlay.best = null;
                overlay.postInvalidate();
                sleep(220);
                continue;
            }

            String fen = FenUtil.boardToFen(cur, true);
            String mv = engine.bestMove(fen, 900);

            if (mv != null && mv.length() >= 4) {
                int[] pts = FenUtil.moveToScreen(mv);
                if (pts != null) {
                    overlay.best = pts;
                    overlay.info = "AI " + mv;
                    overlay.postInvalidate();
                }
            } else {
                overlay.info = "无解 / 识别失败";
                overlay.best = null;
                overlay.postInvalidate();
            }

            sleep(150);
        }
    }

    /**
     * 差分推断哪一方移动：找"上一帧有子、这一帧变空"的格子，返回该子颜色。
     * 1 = 红方走了，-1 = 黑方走了，0 = 判断不出（保持上一次 turn）。
     */
    private int moverColor(char[][] prev, char[][] cur) {
        if (prev == null) return 0;
        for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 9; c++) {
                char o = prev[r][c];
                char n = cur[r][c];
                if (o != 0 && n == 0) {
                    return Character.isUpperCase(o) ? 1 : -1;
                }
            }
        }
        return 0;
    }

    private void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        running = false;
        if (worker != null) worker.interrupt();
        if (overlay != null && wm != null) {
            try { wm.removeView(overlay); } catch (Exception ignored) {}
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
