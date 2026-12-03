package com.xq.assist;

public class CharRules {

    /**
     * 判断某棋子能否落在 (row, col)。
     * row 0 = 黑方底线（屏幕顶部），row 9 = 红方底线（屏幕底部）。
     */
    public static boolean placeOk(char[][] g, int row, int col, char ch) {
        if (row < 0 || row > 9 || col < 0 || col > 8) return false;

        boolean red = Character.isUpperCase(ch);
        char q = Character.toUpperCase(ch);

        // 将 / 帅 / 士 / 仕：只能在九宫内
        if (q == 'K' || q == 'A') {
            if (col < 3 || col > 5) return false;
            return red ? (row >= 7 && row <= 9) : (row >= 0 && row <= 2);
        }

        // 象 / 相：只能在己方半场，且仅 7 个固定点
        if (q == 'B') {
            if (red) {
                if (row < 5) return false;
                return (row == 9 && (col == 2 || col == 6))
                    || (row == 7 && (col == 0 || col == 4 || col == 8))
                    || (row == 5 && (col == 2 || col == 6));
            } else {
                if (row > 4) return false;
                return (row == 0 && (col == 2 || col == 6))
                    || (row == 2 && (col == 0 || col == 4 || col == 8))
                    || (row == 4 && (col == 2 || col == 6));
            }
        }

        // 兵 / 卒：红兵起点 row 6 只能向上（row 减小），黑卒起点 row 3 只能向下
        if (q == 'P') {
            return red ? (row <= 6) : (row >= 3);
        }

        // 车 / 马 / 炮：无位置限制
        return true;
    }
}
