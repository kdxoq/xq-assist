package com.xq.assist;

public class FenUtil {

    public static String boardToFen(char[][] g, boolean redToMove) {
        StringBuilder sb = new StringBuilder();
        for (int r = 0; r < 10; r++) {
            int empty = 0;
            for (int c = 0; c < 9; c++) {
                char ch = g[r][c];
                if (ch == 0) {
                    empty++;
                    continue;
                }
                if (empty > 0) {
                    sb.append(empty);
                    empty = 0;
                }
                sb.append(ch);
            }
            if (empty > 0) sb.append(empty);
            if (r < 9) sb.append('/');
        }
        sb.append(redToMove ? " w" : " b").append(" - - 0 1");
        return sb.toString();
    }

    private static int maxCount(char ch) {
        switch (Character.toUpperCase(ch)) {
            case 'K': return 1;
            case 'A': return 2;
            case 'B': return 2;
            case 'N': return 2;
            case 'R': return 2;
            case 'C': return 2;
            case 'P': return 5;
            default:  return 2;
        }
    }

    public static boolean validateChar(char[][] g, char ch) {
        int cnt = 0;
        for (int r = 0; r < 10; r++)
            for (int c = 0; c < 9; c++)
                if (g[r][c] == ch) cnt++;
        return cnt < maxCount(ch);
    }

    public static boolean validate(char[][] g) {
        int rk = 0, bk = 0, rn = 0, bn = 0;
        for (int r = 0; r < 10; r++) {
            for (int c = 0; c < 9; c++) {
                char ch = g[r][c];
                if (ch == 'K') rk++;
                else if (ch == 'k') bk++;
                else if (ch != 0) {
                    if (Character.isUpperCase(ch)) rn++;
                    else bn++;
                }
            }
        }
        return rk == 1 && bk == 1 && rn <= 16 && bn <= 16;
    }

    public static int[] moveToScreen(String uci) {
        int c1 = uci.charAt(0) - 'a';
        int r1 = uci.charAt(1) - '0';
        int c2 = uci.charAt(2) - 'a';
        int r2 = uci.charAt(3) - '0';

        int x1 = BoardRecognizer.lastLeft + c1 * BoardRecognizer.lastGridW;
        int y1 = BoardRecognizer.lastTop  + (9 - r1) * BoardRecognizer.lastGridH;
        int x2 = BoardRecognizer.lastLeft + c2 * BoardRecognizer.lastGridW;
        int y2 = BoardRecognizer.lastTop  + (9 - r2) * BoardRecognizer.lastGridH;
        return new int[]{x1, y1, x2, y2};
    }
}
