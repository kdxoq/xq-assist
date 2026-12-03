package com.xq.assist;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class XiangqiEngine {

    private final char[] b = new char[90];
    private int sideToMove = 1;

    private volatile boolean stop;
    private long deadline;

    private static final int INF = 1000000;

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
            default: return 0;
        }
    }

    private static boolean isRed(char c) {
        return c >= 'A' && c <= 'Z';
    }

    private static boolean own(char me, char o) {
        return o != 0 && isRed(me) == isRed(o);
    }

    private static boolean inB(int r, int c) {
        return r >= 0 && r < 10 && c >= 0 && c < 9;
    }

    public void setFen(String fen) {
        for (int i = 0; i < 90; i++) b[i] = 0;

        int r = 0;
        int c = 0;
        int i = 0;
        for (; i < fen.length(); i++) {
            char ch = fen.charAt(i);
            if (ch == ' ') break;
            if (ch == '/') {
                r++;
                c = 0;
                continue;
            }
            if (ch >= '1' && ch <= '9') {
                c += ch - '0';
                continue;
            }
            if (r < 10 && c < 9) b[r * 9 + c] = ch;
            c++;
        }

        String rest = fen.substring(Math.min(i + 1, fen.length())).trim();
        sideToMove = rest.startsWith("b") ? -1 : 1;
    }

    private void gen(int side, List<int[]> out) {
        for (int s = 0; s < 90; s++) {
            char p = b[s];
            if (p == 0 || isRed(p) != (side > 0)) continue;

            int r = s / 9;
            int c = s % 9;
            char q = Character.toUpperCase(p);

            if (q == 'R') {
                int[][] d = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
                for (int i = 0; i < 4; i++) {
                    int rr = r + d[i][0];
                    int cc = c + d[i][1];
                    while (inB(rr, cc)) {
                        char t = b[rr * 9 + cc];
                        if (t == 0) {
                            out.add(new int[]{s, rr * 9 + cc});
                        } else {
                            if (!own(p, t)) out.add(new int[]{s, rr * 9 + cc});
                            break;
                        }
                        rr += d[i][0];
                        cc += d[i][1];
                    }
                }
            } else if (q == 'C') {
                int[][] d = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
                for (int i = 0; i < 4; i++) {
                    int rr = r + d[i][0];
                    int cc = c + d[i][1];
                    boolean jump = false;
                    while (inB(rr, cc)) {
                        char t = b[rr * 9 + cc];
                        if (!jump) {
                            if (t == 0) {
                                out.add(new int[]{s, rr * 9 + cc});
                            } else {
                                jump = true;
                            }
                        } else {
                            if (t != 0) {
                                if (!own(p, t)) out.add(new int[]{s, rr * 9 + cc});
                                break;
                            }
                        }
                        rr += d[i][0];
                        cc += d[i][1];
                    }
                }
            } else if (q == 'N') {
                int[][] mv = {
                    {-2, -1, -1, 0}, {-2, 1, -1, 0},
                    {2, -1, 1, 0}, {2, 1, 1, 0},
                    {-1, -2, 0, -1}, {1, -2, 0, -1},
                    {-1, 2, 0, 1}, {1, 2, 0, 1}
                };
                for (int i = 0; i < 8; i++) {
                    int rr = r + mv[i][0];
                    int cc = c + mv[i][1];
                    if (!inB(rr, cc)) continue;

                    int lr = r + mv[i][2];
                    int lc = c + mv[i][3];
                    if (inB(lr, lc) && b[lr * 9 + lc] != 0) continue;

                    char t = b[rr * 9 + cc];
                    if (own(p, t)) continue;
                    out.add(new int[]{s, rr * 9 + cc});
                }
            } else if (q == 'B') {
                int[][] mv = {{-2, -2}, {-2, 2}, {2, -2}, {2, 2}};
                for (int i = 0; i < 4; i++) {
                    int rr = r + mv[i][0];
                    int cc = c + mv[i][1];
                    if (!inB(rr, cc)) continue;

                    int er = r + mv[i][0] / 2;
                    int ec = c + mv[i][1] / 2;
                    if (b[er * 9 + ec] != 0) continue;

                    if (isRed(p) && rr < 5) continue;
                    if (!isRed(p) && rr > 4) continue;

                    char t = b[rr * 9 + cc];
                    if (own(p, t)) continue;
                    out.add(new int[]{s, rr * 9 + cc});
                }
            } else if (q == 'A') {
                int[][] mv = {{-1, -1}, {-1, 1}, {1, -1}, {1, 1}};
                for (int i = 0; i < 4; i++) {
                    int rr = r + mv[i][0];
                    int cc = c + mv[i][1];
                    if (!inB(rr, cc) || cc < 3 || cc > 5) continue;

                    boolean red = isRed(p);
                    if (red && (rr < 7 || rr > 9)) continue;
                    if (!red && (rr < 0 || rr > 2)) continue;

                    char t = b[rr * 9 + cc];
                    if (own(p, t)) continue;
                    out.add(new int[]{s, rr * 9 + cc});
                }
            } else if (q == 'K') {
                int[][] mv = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
                for (int i = 0; i < 4; i++) {
                    int rr = r + mv[i][0];
                    int cc = c + mv[i][1];
                    if (!inB(rr, cc) || cc < 3 || cc > 5) continue;

                    boolean red = isRed(p);
                    if (red && (rr < 7 || rr > 9)) continue;
                    if (!red && (rr < 0 || rr > 2)) continue;

                    char t = b[rr * 9 + cc];
                    if (own(p, t)) continue;
                    out.add(new int[]{s, rr * 9 + cc});
                }
            } else if (q == 'P') {
                boolean red = isRed(p);

                int rr = r + (red ? -1 : 1);
                if (inB(rr, c)) {
                    char t = b[rr * 9 + c];
                    if (!own(p, t)) out.add(new int[]{s, rr * 9 + c});
                }

                boolean cross = red ? r <= 4 : r >= 5;
                if (cross) {
                    for (int dc = -1; dc <= 1; dc += 2) {
                        int c2 = c + dc;
                        if (!inB(r, c2)) continue;
                        char t = b[r * 9 + c2];
                        if (!own(p, t)) out.add(new int[]{s, r * 9 + c2});
                    }
                }
            }
        }
    }

    private boolean inCheck(int side) {
        char myKing = side > 0 ? 'K' : 'k';
        int ksq = -1;
        for (int s = 0; s < 90; s++) {
            if (b[s] == myKing) {
                ksq = s;
                break;
            }
        }
        if (ksq < 0) return true;

        int kr = ksq / 9;
        int kc = ksq % 9;

        char oppKing = side > 0 ? 'k' : 'K';
        for (int rr = 0; rr < 10; rr++) {
            if (b[rr * 9 + kc] == oppKing) {
                boolean blocked = false;
                for (int x = Math.min(rr, kr) + 1; x < Math.max(rr, kr); x++) {
                    if (b[x * 9 + kc] != 0) {
                        blocked = true;
                        break;
                    }
                }
                if (!blocked) return true;
            }
        }

        for (int s = 0; s < 90; s++) {
            char p = b[s];
            if (p == 0 || isRed(p) == (side > 0)) continue;

            int r = s / 9;
            int c = s % 9;
            char q = Character.toUpperCase(p);

            if (q == 'R') {
                if (r == kr || c == kc) {
                    boolean blocked = false;
                    if (r == kr) {
                        for (int x = Math.min(c, kc) + 1; x < Math.max(c, kc); x++) {
                            if (b[r * 9 + x] != 0) {
                                blocked = true;
                                break;
                            }
                        }
                    } else {
                        for (int x = Math.min(r, kr) + 1; x < Math.max(r, kr); x++) {
                            if (b[x * 9 + c] != 0) {
                                blocked = true;
                                break;
                            }
                        }
                    }
                    if (!blocked) return true;
                }
            } else if (q == 'C') {
                if (r == kr || c == kc) {
                    int cnt = 0;
                    if (r == kr) {
                        for (int x = Math.min(c, kc) + 1; x < Math.max(c, kc); x++) {
                            if (b[r * 9 + x] != 0) cnt++;
                        }
                    } else {
                        for (int x = Math.min(r, kr) + 1; x < Math.max(r, kr); x++) {
                            if (b[x * 9 + c] != 0) cnt++;
                        }
                    }
                    if (cnt == 1) return true;
                }
            } else if (q == 'N') {
                int dr = Math.abs(r - kr);
                int dc = Math.abs(c - kc);
                if ((dr == 2 && dc == 1) || (dr == 1 && dc == 2)) {
                    int lr;
                    int lc;
                    if (dr == 2) {
                        lr = (r + kr) / 2;
                        lc = c;
                    } else {
                        lr = r;
                        lc = (c + kc) / 2;
                    }
                    if (b[lr * 9 + lc] == 0) return true;
                }
            } else if (q == 'P') {
                boolean red = isRed(p);
                int dr = kr - r;
                int dc = Math.abs(c - kc);
                if (red && dr == -1 && dc == 0) return true;
                if (!red && dr == 1 && dc == 0) return true;
                boolean cross = red ? r <= 4 : r >= 5;
                if (cross && dr == 0 && dc == 1) return true;
            }
        }
        return false;
    }

    private int evaluate(int side) {
        int s = 0;
        for (int i = 0; i < 90; i++) {
            char p = b[i];
            if (p == 0) continue;

            int v = VAL[idx(p)];
            int r = i / 9;
            int c = i % 9;
            char q = Character.toUpperCase(p);
            boolean red = isRed(p);

            if (q == 'P') {
                boolean cross = red ? r <= 4 : r >= 5;
                if (cross) v += 300 + (red ? (4 - r) : (r - 5)) * 80;
            }
            if (q == 'N' || q == 'C' || q == 'R') {
                v += (4 - Math.abs(c - 4)) * 12;
            }

            s += red ? v : -v;
        }
        return side > 0 ? s : -s;
    }

    private void order(List<int[]> mv) {
        Collections.sort(mv, new Comparator<int[]>() {
            @Override
            public int compare(int[] x, int[] y) {
                int cx = b[x[1]] == 0 ? 0 : VAL[idx(b[x[1]])];
                int cy = b[y[1]] == 0 ? 0 : VAL[idx(b[y[1]])];
                return Integer.compare(cy, cx);
            }
        });
    }

    private int negamax(int depth, int alpha, int beta, int side) {
        if (stop || System.currentTimeMillis() > deadline) {
            stop = true;
            return evaluate(side);
        }
        if (depth <= 0) return evaluate(side);

        List<int[]> moves = new ArrayList<int[]>();
        gen(side, moves);
        if (moves.isEmpty()) return -INF + 100;
        order(moves);

        int best = -INF;
        for (int mi = 0; mi < moves.size(); mi++) {
            int[] m = moves.get(mi);
            char undo = b[m[1]];
            b[m[1]] = b[m[0]];
            b[m[0]] = 0;

            if (inCheck(side)) {
                b[m[0]] = b[m[1]];
                b[m[1]] = undo;
                continue;
            }
            if (undo != 0 && Character.toUpperCase(undo) == 'K' && isRed(undo) != (side > 0)) {
                b[m[0]] = b[m[1]];
                b[m[1]] = undo;
                return INF - 1;
            }

            int sc = -negamax(depth - 1, -beta, -alpha, -side);

            b[m[0]] = b[m[1]];
            b[m[1]] = undo;

            if (sc > best) best = sc;
            if (sc > alpha) alpha = sc;
            if (alpha >= beta) break;
        }
        if (best == -INF) return -INF + 100;
        return best;
    }

    private int[] rootSearch(int depth) {
        List<int[]> moves = new ArrayList<int[]>();
        gen(sideToMove, moves);
        if (moves.isEmpty()) return null;
        order(moves);

        int[] best = null;
        int alpha = -INF;
        int beta = INF;

        for (int mi = 0; mi < moves.size(); mi++) {
            if (stop) break;
            int[] m = moves.get(mi);
            char undo = b[m[1]];
                        b[m[1]] = b[m[0]];
            b[m[0]] = 0;

            if (inCheck(sideToMove)) {
                b[m[0]] = b[m[1]];
                b[m[1]] = undo;
                continue;
            }

            int sc = -negamax(depth - 1, -beta, -alpha, -sideToMove);

            b[m[0]] = b[m[1]];
            b[m[1]] = undo;

            if (best == null || sc > alpha) {
                alpha = sc;
                best = m;
            }
        }
        return best;
    }

    private static String toUci(int[] m) {
        int f = m[0];
        int t = m[1];
        char f1 = (char) ('a' + f % 9);
        char r1 = (char) ('0' + (9 - f / 9));
        char f2 = (char) ('a' + t % 9);
        char r2 = (char) ('0' + (9 - t / 9));
        return "" + f1 + r1 + f2 + r2;
    }

    public String bestMove(String fen, int timeMs) {
        setFen(fen);
        stop = false;
        deadline = System.currentTimeMillis() + timeMs;

        int[] best = null;
        for (int depth = 1; depth <= 8; depth++) {
            int[] r = rootSearch(depth);
            if (r != null) best = r;
            if (stop || System.currentTimeMillis() > deadline) break;
        }
        if (best == null) return null;
        return toUci(best);
    }
}
