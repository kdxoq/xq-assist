    private void order(List<int[]> mv) {
        java.util.Collections.sort(mv, new java.util.Comparator<int[]>() {
            @Override
            public int compare(int[] x, int[] y) {
                int cx = b[x[1]] == 0 ? 0 : VAL[idx(b[x[1]])];
                int cy = b[y[1]] == 0 ? 0 : VAL[idx(b[y[1]])];
                return Integer.compare(cy, cx);
            }
        });
    }
