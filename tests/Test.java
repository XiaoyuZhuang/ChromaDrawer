package app.ink.chromadrawer;

import java.util.*;

class Test {
  public static void main(String[] args) {
    Match m = new Match("xian yu");
    for (String s : new String[] {"XY", "XANY", "XOANY", "XIANYU", "99", "942698", "96269"}) {
      int score = m.rank(s, Character.isDigit(s.charAt(0)));
      System.out.println(s + " " + score);
      if (score >= 99) throw new AssertionError();
    }
    if (m.rank("QQ", false) != 99) throw new AssertionError();
    int[] a = new int[100];
    Arrays.fill(a, -1);
    for (int i = 0; i < 10; i++) a[33 + i % 5 + i / 5 * 10] = 0xffffcc00;
    for (int i = 0; i < 4; i++) {
      int c = Tone.color(a, 10, i);
      double k = Tone.key(c, 0, 90, 12, 15, false);
      System.out.printf("%d %08x %.2f%n", i, c, k);
      if (i < 2 ? k < 400 : k > 65 || k < 40) throw new AssertionError();
    }
    System.out.println("OK");
  }
}
