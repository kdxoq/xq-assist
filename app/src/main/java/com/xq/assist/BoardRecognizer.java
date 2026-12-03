package com.xq.assist;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

import java.util.Arrays;

public class BoardRecognizer {

    public static int lastLeft, lastTop, lastGridW, lastGridH;

    private static final String[] CN = {"帥","仕","相","傌","俥","炮","兵",
                                        "將","士","象","馬","車","砲","卒"};
    private static final char[] FEN_CHARS = {'K','A','B','N','R','C','P',
                                             'k','a','b','n','r','c','p'};

    private static final int T = 32;
    private static final int ACCEPT = 430;
    private static final int MARGIN = 45;

    private static boolean[][] tpl = null;

    private static int gray(int c) {
        return (int) (0.299 * ((c >> 16) & 0xFF)
                    + 0.587 * ((c >> 8) & 0xFF)
                    + 0.114 * (c & 0xFF));
    }

    private static boolean[] adaptiveMask(Bitmap b, int x0, int y0, int w, int h) {
        int[] px = new int[w * h];
        b.getPixels(px, 0, w, x0, y0, w, h);
        int sum = 0;
        for (int p : px) sum += gray(p);
        int mean = px.length == 0 ? 0 : sum / px.length;
        boolean[] m = new boolean[w * h];
        for (int i = 0; i < px.length; i++) m[i] = gray(px[i]) < mean - 20;
        return m;
    }

    private static boolean[] resizeMask(boolean[] src, int sw, int sh, int dw, int dh) {
        boolean[] d = new boolean[dw * dh];
        for (int y = 0; y < dh; y++) {
            int sy = y * sh / dh;
            for (int x = 0; x < dw; x++) {
                int sx = x * sw / dw;
                d[y * dw + x] = src[sy * sw + sx];
            }
        }
        return d;
    }

    public static void initTemplates() {
        if (tpl != null) return;
        tpl = new boolean[14][];
        for (int i = 0; i < 14; i++) {
            Bitmap b = Bitmap.createBitmap(T, T, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(b);
            cv.drawColor(Color.WHITE);
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setTextSize(T * 0.90f);
            p.setTextAlign(Paint.Align.CENTER);
            p.setFakeBoldText(true);
            p.setColor(0xFF000000);
            cv.drawText(CN[i], T / 2f, T * 0.80f, p);
            tpl[i] = adaptiveMask(b, 0, 0, T, T);
            b.recycle();
        }
    }

    public static Bitmap locate(Bitmap full) {
        lastLeft  = Config.BOARD_LEFT;
        lastTop   = Config.BOARD_TOP;
        lastGridW = Config.GRID_W;
        lastGridH = Config.GRID_H;

        if (lastGridW < 40 || lastGridH < 40) return null;
        if (lastLeft < 0 || lastTop < 0) return null;
        if (lastLeft + 8 * lastGridW >= full.getWidth()) return null;
        if (lastTop + 9 * lastGridH >= full.getHeight()) return null;
        return full;
    }

    public static char[][] recognize(Bitmap full) {
        initTemplates();
        char[][] g = new char[10][9];

        int gw = lastGridW, gh = lastGridH;
        int sample = Math.min(gw, gh);
        int half = sample / 2;

        for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 9; c++) {
                int cx = lastLeft + c * gw;
                int cy = lastTop + r * gh;
                int x0 = cx - half;
                int y0 = cy - half;

                if (x0 < 0 || y0 < 0
                        || x0 + sample > full.getWidth()
                        || y0 + sample > full.getHeight()) continue;

                Bitmap cell = Bitmap.createBitmap(full, x0, y0, sample, sample);
                int[] px = new int[sample * sample];
                cell.getPixels(px, 0, sample, 0, 0, sample, sample);

                double cc = sample / 2.0;
                double rIn   = sample * 0.34;
                double rOut0 = sample * 0.42;
                double rOut1 = sample * 0.49;

                int[] ring = new int[sample * sample];
                int rn = 0;
                for (int y = 0; y < sample; y++) {
                    for (int x = 0; x < sample; x++) {
                        double dx = x - cc + 0.5;
                        double dy = y - cc + 0.5;
                        double d2 = dx * dx + dy * dy;
                        if (d2 >= rOut0 * rOut0 && d2 <= rOut1 * rOut1) {
                            ring[rn++] = gray(px[y * sample + x]);
                        }
                    }
                }
                if (rn < 30) { cell.recycle(); continue; }

                int[] sorted = Arrays.copyOf(ring, rn);
                Arrays.sort(sorted);
                int bgG = sorted[rn / 2];

                int inC = 0, ink = 0, redPx = 0;
                for (int y = 0; y < sample; y++) {
                    for (int x = 0; x < sample; x++) {
                        double dx = x - cc + 0.5;
                        double dy = y - cc + 0.5;
                        if (dx * dx + dy * dy > rIn * rIn) continue;
                        inC++;

                        int p = px[y * sample + x];
                        if (Math.abs(gray(p) - bgG) > 30) ink++;

                        int rr = (p >> 16) & 0xFF;
                        int gg = (p >> 8) & 0xFF;
                        int bb = p & 0xFF;
                        int mx = Math.max(rr, Math.max(gg, bb));
                        int mn = Math.min(rr, Math.min(gg, bb));
                        int sat = mx == 0 ? 0 : (mx - mn) * 255 / mx;
                        if (rr == mx && sat > 90 && rr > 90) redPx++;
                    }
                }
                if (inC < 50) { cell.recycle(); continue; }

                double inkR = (double) ink / inC;
                double redR = (double) redPx / inC;

                if (inkR < 0.35 && redR < 0.05) { cell.recycle(); continue; }
                boolean red = redR > 0.06;

                int box = (int) (sample * 0.50);
                int bx = (sample - box) / 2;
                boolean[] m = adaptiveMask(cell, bx, bx, box, box);
                boolean[] m32 = resizeMask(m, box, box, T, T);

                int best = Integer.MAX_VALUE, second = Integer.MAX_VALUE, bi = -1;
                for (int i = 0; i < 14; i++) {
                    if (red != (i < 7)) continue;
                    int d = 0;
                    for (int k = 0; k < m32.length; k++) if (m32[k] != tpl[i][k]) d++;
                    if (d < best) { second = best; best = d; bi = i; }
                    else if (d < second) { second = d; }
                }

                if (bi >= 0 && best <= ACCEPT && (second - best) >= MARGIN
                        && FenUtil.validateChar(g, FEN_CHARS[bi])
                        && CharRules.placeOk(g, r, c, FEN_CHARS[bi])) {
                    g[r][c] = FEN_CHARS[bi];
                }

                cell.recycle();
            }
        }
        return g;
    }

    public static boolean same(char[][] a, char[][] b) {
        if (a == null || b == null) return false;
        for (int r =
