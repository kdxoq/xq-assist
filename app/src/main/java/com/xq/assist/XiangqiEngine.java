package com.xq.assist;

import java.util.ArrayList;
import java.util.List;

public class XiangqiEngine {

    private final char[] b = new char[90];
    private int sideToMove = 1;

    private volatile boolean stop;
    private long deadline;

    private static final int INF = 1_000_000;

    private static final int[] VAL = {
        100000, 2000, 2000, 4000, 9000, 4500, 1000,
        100000, 2000, 2000, 4000, 9000, 4500, 1000
    };

    private static int idx(char c) {
        switch (c) {
            case 'K': return 0;
            case 'A': return 1;
            case 'B': return 2;
            case 'N': return 3;
            case 'R': return 4;
            case 'C': return 5;
            case 'P': return 6;
            case 'k': return 7;
            case 'a': return 8;
            case 'b': return 9;
            case 'n': return 10;
            case 'r': return 11;
            case 'c': return 12;
            case 'p': return 13;
            default:  return 0;
        }
    }

    private static boolean isRed(char c) {
        return c >= 'A' && c <= 'Z';
    }

    private static boolean own(char me, char other) {
        if (other == 0) return false;
        return isRed(me) == isRed(other);
    }

    private static boolean inBoard(int r, int c) {
        return r >= 0 && r < 10 && c >= 0 && c < 9;
    }

    public void setFen(String fen) {
        java.util.Arrays.fill(b, (char) 0);
        int r = 0, c = 0, i = 0;
        for (; i < fen.length(); i++) {
            char ch = fen.charAt(i);
            if (ch == ' ') break;
            if (ch == '/') { r++; c = 0; continue; }
            if (ch >= '1' && ch <= '9') { c += ch - '0'; continue; }
            if (r < 10 && c < 9) b[r * 9 + c] = ch;
            c++;
        }
        String rest = fen.substring(Math.min(i + 1, fen.length())).trim();
        sideToMove = rest.startsWith("b") ? -1 : 1;
    }

    // ---------------- 走法生成 ----------------
    private void gen(int side, List<int[]> out, boolean captureOnly) {
        for (int s = 0; s < 90; s++) {
            char p = b[s];
            if (p == 0) continue;
            if (isRed(p) != (side > 0)) continue;

            int r = s / 9, c = s % 9;
            char q = Character.toUpperCase(p);

            if (q == 'R') {
                int[][] dirs = {{-1,0},{1,0},{0,-1},{0,1}};
                for (int[] d : dirs) {
                    int rr = r + d[0], cc = c + d[1];
                    while (inBoard(rr, cc)) {
                        char t = b[rr * 9 + cc];
                        if (t == 0) {
                            if (!captureOnly) out.add(new int[]{s, rr * 9 + cc});
                        } else {
                            if (!own(p, t)) out.add(new int[]{s, rr * 9 + cc});
                            break;
                        }
                        rr += d[0]; cc += d[1];
                    }
                }
            } else if (q == 'C') {
                int[][] dirs = {{-1,0},{1,0},{0,-1},{0,1}};
                for (int[] d : dirs) {
                    int rr = r + d[0], cc = c + d[1];
                    boolean jumped = false;
                    while (inBoard(rr, cc)) {
                        char t = b[rr * 9 + cc];
                        if (!jumped) {
                            if (t == 0) {
                                if (!captureOnly) out.add(new int[]{s, rr * 9 + cc});
                            } else {
                                jumped = true;
                            }
                        } else {
                            if (t != 0) {
                                if (!own(p, t)) out.add(new int[]{s, rr * 9 + cc});
                                break;
                            }
                        }
                        rr += d[0]; cc += d[1];
                    }
                }
            } else if (q == 'N') {
                int[][] mv = {
                    {-2,-1,-1, 0}, {-2, 1,-1, 0},
                    { 2,-1, 1, 0}, { 2, 1, 1, 0},
                    {-1,-2, 0,-1}, { 1,-2, 0,-1},
                    {-1, 2, 0, 1}, { 1, 2, 0, 1}
                };
                for (int[] m : mv) {
                    int rr = r + m[0], cc = c + m[1];
                    if (!inBoard(rr, cc)) continue;
                    int legR = r + m[2], legC = c + m[3];
                    if (inBoard(legR, legC) && b[legR * 9 + legC] != 0) continue;
                    char t = b[rr * 9 + cc];
                    if (own(p, t)) continue;
                    if (captureOnly && t == 0) continue;
                    out.add(new int[]{s, rr * 9 + cc});
                }
            } else if (q == 'B') {
                int[][] mv = {{-2,-2},{-2,2},{2,-2},{2,2}};
                for (int[] m : mv) {
                    int rr = r + m[0], cc = c + m[1];
                    if (!inBoard(rr, cc)) continue;
                    int er = r + m[0] / 2, ec = c + m[1] / 2;
                    if (b[er * 9 + ec] != 0) continue;
                    if (isRed(p) && rr < 5) continue;
                    if (!isRed(p) && rr > 4) continue;
                    char t = b[rr * 9 + cc];
                    if (own(p, t)) continue;
                    if (captureOnly && t == 0) continue;
                    out.add(new int[]{s, rr * 9 + cc});
                }
            } else if (q == 'A') {
                int[][] mv = {{-1,-1},{-1,1},{1,-1},{1,1}};
                for (int[] m : mv) {
                    int rr = r + m[0], cc = c + m[1];
                    if (!inBoard(rr, cc)) continue;
                    if (cc < 3 || cc > 5) continue;
                    boolean red = isRed(p);
                    if (red && (rr < 7 || rr > 9)) continue;
                    if (!red && (rr < 0 || rr > 2)) continue;
                    char t = b[rr * 9 + cc];
                    if (own(p, t)) continue;
                    if (captureOnly && t == 0) continue;
                    out.add(new int[]{s, rr * 9 + cc});
                }
            } else if (q == 'K') {
                int[][] mv = {{-1,0},{1,0},{0,-1},{0,1}};
                for (int[] m : mv) {
                    int rr = r + m[0], cc = c + m[1];
                    if (!inBoard(rr, cc)) continue;
                    if (cc < 3 || cc > 5) continue;
                    boolean red = isRed(p);
                    if (red && (rr < 7 || rr > 9)) continue;
                    if (!red && (rr < 0 || rr > 2)) continue;
                    char t = b[rr * 9 + cc];
                    if (own(p, t)) continue;
                    if (captureOnly && t == 0) continue;
                    out.add(new int[]{s, rr * 9 + cc});
                }
            } else if (q == 'P') {
                boolean red = isRed(p);
                int fr = red ? -1 : 1;
                int rr = r + fr;
                if (inBoard(rr, c)) {
                    char t = b[rr * 9 + c];
                    if (!own(p, t) && !(captureOnly && t == 0))
                   
