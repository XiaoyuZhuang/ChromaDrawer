package app.ink.chromadrawer;

import java.util.*;

class Tone {
  static int delta(int a, int b) {
    return Math.max(
        Math.abs((a & 255) - (b & 255)),
        Math.max(
            Math.abs((a >> 8 & 255) - (b >> 8 & 255)),
            Math.abs((a >> 16 & 255) - (b >> 16 & 255))));
  }

  static boolean[] edge(int[] p, int n) {
    boolean[] bg = new boolean[p.length];
    int[] q = new int[p.length];
    int size = 0;
    int base = 0, best = 0;
    for (int i = 0; i < p.length; i++) {
      if (i % n != 0 && i % n != n - 1 && i >= n && i < p.length - n) continue;
      if ((p[i] >>> 24) < 100) continue;
      q[size++] = i;
    }
    for (int i = 0; i < size; i++) {
      int count = 0;
      for (int j = 0; j < size; j++) if (delta(p[q[i]], p[q[j]]) < 33) count++;
      if (count > best) {
        base = p[q[i]];
        best = count;
      }
    }
    if (best == 0 || best * 2 < size) return bg;
    int tail = 0;
    for (int i = 0; i < size; i++) {
      int k = q[i];
      if (delta(p[k], base) < 33) {
        bg[k] = true;
        q[tail++] = k;
      }
    }
    int[] off = {-1, 1, n, -n};
    for (int i = 0; i < tail; i++)
      for (int o : off) {
        int k = q[i] + o;
        if (k < 0
            || k >= p.length
            || Math.abs(k % n - q[i] % n) > 1
            || bg[k]
            || delta(base, p[k]) >= 33) continue;
        bg[k] = true;
        q[tail++] = k;
      }
    return bg;
  }

  static int color(int[] p, int n, int mode) {
    boolean[] skip = mode == 2 ? edge(p, n) : null;
    double[][] bins = new double[mode == 1 ? 512 : 1][4];
    double[] top = bins[0];
    for (int i = 0; i < p.length; i++) {
      int c = p[i];
      if ((c >>> 24) == 0 || (skip != null && skip[i])) continue;
      int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
      double[] v = bins[mode == 1 ? (r / 32) * 64 + g / 32 * 8 + b / 32 : 0];
      double chroma = (Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b))) / 255.;
      double w = (c >>> 24) * (mode == 3 ? .005 + chroma * chroma : 1);
      v[0] += w;
      v[1] += w * r;
      v[2] += w * g;
      v[3] += w * b;
      if (v[0] > top[0]) top = v;
    }
    if (top[0] == 0) return mode == 2 ? color(p, n, 0) : 0xff000000;
    return 0xff000000
        | ((int) Math.round(top[1] / top[0]) << 16)
        | ((int) Math.round(top[2] / top[0]) << 8)
        | (int) Math.round(top[3] / top[0]);
  }

  static double key(int c, int start, int white, int black, int gray, boolean first) {
    double r = c >> 16 & 255,
        g = c >> 8 & 255,
        b = c & 255,
        m = Math.max(r, Math.max(g, b)),
        d = m - Math.min(r, Math.min(g, b));
    if (m * 100 <= black * 255 || d * 100 <= gray * m)
      return (first ? -10 : 400)
          + (m * 100 <= black * 255 ? 2 : m * 100 >= white * 255 ? 0 : 1)
          + 1
          - m / 255;
    double h = 60 * (m == r ? (g - b) / d : m == g ? 2 + (b - r) / d : 4 + (r - g) / d);
    return (h + 720 - start) % 360;
  }
}
