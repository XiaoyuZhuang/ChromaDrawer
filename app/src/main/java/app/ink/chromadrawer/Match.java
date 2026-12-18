package app.ink.chromadrawer;

import java.util.*;

public class Match {
  String full, initial, num, ni;

  static String digits(String s) {
    StringBuilder b = new StringBuilder();
    for (char c : s.toCharArray())
      b.append(c >= 'A' && c <= 'Z' ? "22233344455566677778889999".charAt(c - 65) : c);
    return b.toString();
  }

  Match(String words) {
    StringBuilder a = new StringBuilder(), b = new StringBuilder();
    for (String w : words.toUpperCase(Locale.ROOT).split("[^A-Z0-9]+"))
      if (!w.isEmpty()) {
        a.append(w);
        b.append(w.charAt(0));
      }
    full = a.toString();
    initial = b.toString();
    num = digits(full);
    ni = digits(initial);
  }

  static boolean near(String a, String b) {
    int m = a.length(), n = b.length();
    if (m < 3 || n < m - 1) return false;
    int[] prev = new int[n + 1], curr = new int[n + 1];
    for (int i = 1; i <= m; i++) {
      curr[0] = i;
      for (int j = 1; j <= n; j++)
        curr[j] =
            Math.min(
                Math.min(prev[j], curr[j - 1]) + 1,
                prev[j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1));
      int[] tmp = prev;
      prev = curr;
      curr = tmp;
    }
    for (int i : prev) if (i <= (m >= 7 ? 2 : 1)) return true;
    return false;
  }

  int rank(String q, boolean nine) {
    if (q.isEmpty()) return 0;
    String a = nine ? num : full, b = nine ? ni : initial;
    if (a.equals(q) || b.equals(q)) return 0;
    if (a.startsWith(q) || b.startsWith(q)) return 1;
    if (a.contains(q) || b.contains(q)) return 2;
    int j = 0;
    for (int i = 0; i < a.length(); i++)
      if (a.charAt(i) == q.charAt(j) && ++j == q.length()) return 3;
    return near(q, a) || near(q, b) ? 4 : 99;
  }
}
