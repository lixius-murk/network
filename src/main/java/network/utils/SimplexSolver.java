package network.utils;

public class SimplexSolver {
    private static final double EPS = 1e-9;

    public static class Solution {
        public final boolean unbounded;
        public final double value;
        public final double[] x;
        //dual values (shadow prices) of the constraints
        public final double[] duals;

        public Solution(boolean unbounded, double value, double[] x, double[] duals) {
            this.unbounded = unbounded;
            this.value = value;
            this.x = x;
            this.duals = duals;
        }
    }

    //maximize c*x subject to a*x <= b, x >= 0, b >= 0 (so the origin is a feasible start)
    //Bland's rule is used to avoid cycling on degenerate flow problems
    public Solution maximize(double[] c, double[][] a, double[] b) {
        int n = c.length;
        int m = a.length;
        double[][] t = new double[m + 1][n + m + 1];
        int[] basis = new int[m];
        for (int i = 0; i < m; i++) {
            System.arraycopy(a[i], 0, t[i], 0, n);
            t[i][n + i] = 1;
            t[i][n + m] = b[i];
            basis[i] = n + i;
        }
        for (int j = 0; j < n; j++) {
            t[m][j] = -c[j];
        }

        while (true) {
            int col = -1;
            for (int j = 0; j < n + m; j++) {
                if (t[m][j] < -EPS) {
                    col = j;
                    break;
                }
            }
            if (col < 0) {
                break;
            }
            int row = -1;
            double best = Double.POSITIVE_INFINITY;
            for (int i = 0; i < m; i++) {
                if (t[i][col] > EPS) {
                    double ratio = t[i][n + m] / t[i][col];
                    if (ratio < best - EPS || (Math.abs(ratio - best) <= EPS && basis[i] < basis[row])) {
                        best = ratio;
                        row = i;
                    }
                }
            }
            if (row < 0) {
                return new Solution(true, Double.POSITIVE_INFINITY, null, null);
            }
            pivot(t, row, col);
            basis[row] = col;
        }

        double[] x = new double[n];
        for (int i = 0; i < m; i++) {
            if (basis[i] < n) {
                x[basis[i]] = t[i][n + m];
            }
        }
        double[] duals = new double[m];
        for (int i = 0; i < m; i++) {
            duals[i] = t[m][n + i];
        }
        return new Solution(false, t[m][n + m], x, duals);
    }

    private void pivot(double[][] t, int row, int col) {
        double p = t[row][col];
        for (int j = 0; j < t[row].length; j++) {
            t[row][j] /= p;
        }
        for (int i = 0; i < t.length; i++) {
            double f = t[i][col];
            if (i != row && f != 0) {
                for (int j = 0; j < t[i].length; j++) {
                    t[i][j] -= f * t[row][j];
                }
            }
        }
    }
}
