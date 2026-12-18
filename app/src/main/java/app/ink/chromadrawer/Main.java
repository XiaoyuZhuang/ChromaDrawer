package app.ink.chromadrawer;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.icu.text.Transliterator;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;

public class Main extends Activity {
  int W, G, P, K, ink, background;
  boolean light;
  Bitmap photo;
  EditText input;

  boolean system() {
    return get("system", 0) == 1;
  }

  int contrast(int rgb) {
    return Color.luminance(rgb) > .179 ? Color.BLACK : Color.WHITE;
  }

  int inverse(int rgb) {
    return rgb ^ 0x00ffffff;
  }

  int textInk(int rgb) {
    switch (get("textMode", 0)) {
      case 1:
        return Color.WHITE;
      case 2:
        return 0xff111114;
      case 3:
        return get("fontRGB", Color.WHITE);
      case 4:
        return inverse(rgb);
      default:
        return contrast(rgb);
    }
  }

  void appearance(boolean prefs) {
    int theme = get("theme", 1);
    light = theme == 2 || theme == 0 && (getResources().getConfiguration().uiMode & 48) == 16;
    W = light ? 0xff151519 : -1;
    K = light ? -1 : Color.BLACK;
    G = light ? 0xff575762 : 0xffaaaab2;
    P = light ? 0xffeeeef3 : 0xff19191d;
    int mode = prefs ? 0 : get("bg", 0);
    background = mode == 1 ? get("rgb", K) : K;
    if (mode == 2 && photo != null) {
      root.setBackground(
          new Drawable() {
            Paint p = new Paint(3);

            public void draw(Canvas canvas) {
              Rect b = getBounds();
              float s =
                  Math.max(
                      b.width() / (float) photo.getWidth(), b.height() / (float) photo.getHeight());
              float w = photo.getWidth() * s, h = photo.getHeight() * s;
              canvas.drawBitmap(
                  photo,
                  null,
                  new RectF(
                      (b.width() - w) / 2,
                      (b.height() - h) / 2,
                      (b.width() + w) / 2,
                      (b.height() + h) / 2),
                  p);
            }

            public int getOpacity() {
              return PixelFormat.OPAQUE;
            }

            public void setAlpha(int a) {}

            public void setColorFilter(ColorFilter f) {}
          });
      background = photo.getPixel(photo.getWidth() / 2, photo.getHeight() / 8);
    } else root.setBackgroundColor(background);
    ink = prefs ? W : textInk(background);
    getWindow().setStatusBarColor(K);
    getWindow().setNavigationBarColor(K);
    getWindow()
        .getDecorView()
        .setSystemUiVisibility(
            light
                ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
                : 0);
  }

  int localInk(View v, float x, float y) {
    if (photo == null || get("bg", 0) != 2) return ink;
    int[] pos = new int[2], origin = new int[2];
    v.getLocationInWindow(pos);
    root.getLocationInWindow(origin);
    int w = photo.getWidth(), h = photo.getHeight();
    float scale = Math.max(root.getWidth() / (float) w, root.getHeight() / (float) h);
    int u = (int) (w * .5 + (pos[0] - origin[0] + x - root.getWidth() * .5) / scale),
        z = (int) (h * .5 + (pos[1] - origin[1] + y - root.getHeight() * .5) / scale);
    return textInk(
        photo.getPixel(Math.max(0, Math.min(w - 1, u)), Math.max(0, Math.min(h - 1, z))));
  }

  void lettering(Canvas c, Paint p, String s, float x, float y, int color) {
    if (get("outline", 0) == 1) {
      p.setStyle(Paint.Style.STROKE);
      p.setStrokeJoin(Paint.Join.ROUND);
      p.setStrokeWidth(dp(2));
      p.setColor(contrast(color));
      c.drawText(s, x, y, p);
      p.setStyle(Paint.Style.FILL);
    }
    p.setColor(color);
    c.drawText(s, x, y, p);
  }

  App[] controls;

  App shortcut(int type) {
    App a = new App();
    a.action = type;
    a.name = new String[] {"常用", "搜索", "添加", "设置"}[type];
    a.icon = Bitmap.createBitmap(160, 160, Bitmap.Config.ARGB_8888);
    Canvas c = new Canvas(a.icon);
    c.drawColor(light ? 0xffe8e9ee : 0xff28282e);
    c.translate(80, 80);
    c.scale(4, 4);
    Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    p.setColor(W);
    p.setStrokeCap(Paint.Cap.ROUND);
    p.setStrokeJoin(Paint.Join.ROUND);
    p.setStrokeWidth(2.15f);
    p.setStyle(Paint.Style.STROKE);
    if (type == 0 || type == 3) {
      Path shape = new Path();
      int count = type == 0 ? 10 : 32;
      for (int i = 0; i < count; i++) {
        double angle = 2 * Math.PI * i / count - Math.PI / 2;
        float radius =
            type == 0 ? (i % 2 == 0 ? 11 : 5.4f) : ((i % 4 == 0 || i % 4 == 1) ? 10.4f : 8.2f);
        float x = (float) Math.cos(angle) * radius, y = (float) Math.sin(angle) * radius;
        if (i == 0) shape.moveTo(x, y);
        else shape.lineTo(x, y);
      }
      shape.close();
      if (type == 0) p.setStyle(Paint.Style.FILL_AND_STROKE);
      c.drawPath(shape, p);
      if (type == 3) c.drawCircle(0, 0, 3.3f, p);
    }
    if (type == 1) {
      c.drawCircle(-1.7f, -1.7f, 7, p);
      c.drawLine(3.4f, 3.4f, 9, 9, p);
    }
    if (type == 2) {
      c.drawLine(-9, 0, 9, 0, p);
      c.drawLine(0, -9, 0, 9, p);
    }
    return a;
  }

  App at(int pos) {
    return pos < controls.length ? controls[pos] : shown.get(pos - controls.length);
  }

  void photoPicker() {
    for (String action : new String[] {Intent.ACTION_PICK, "android.provider.action.PICK_IMAGES"}) {
      try {
        startActivityForResult(new Intent(action).setType("image/*"), 61);
        return;
      } catch (ActivityNotFoundException | SecurityException ignored) {
      }
    }
    toast("未找到可用的系统相册");
  }

  java.io.File picture() {
    return new java.io.File(getFilesDir(), "wall.png");
  }

  protected void onActivityResult(int request, int result, Intent data) {
    super.onActivityResult(request, result, data);
    if (request != 61 || result != RESULT_OK || data == null || data.getData() == null) return;
    android.net.Uri uri = data.getData();
    toast("正在应用背景…");
    worker.execute(
        () -> {
          try {
            Bitmap b =
                ImageDecoder.decodeBitmap(
                    ImageDecoder.createSource(getContentResolver(), uri),
                    (decoder, info, src) -> {
                      decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                      int w = info.getSize().getWidth(), h = info.getSize().getHeight();
                      double scale = Math.min(1, 2048.0 / Math.max(w, h));
                      decoder.setTargetSize(
                          Math.max(1, (int) (w * scale)), Math.max(1, (int) (h * scale)));
                    });
            java.io.File temp = new java.io.File(getFilesDir(), "new.png");
            try (java.io.FileOutputStream out = new java.io.FileOutputStream(temp)) {
              if (!b.compress(Bitmap.CompressFormat.PNG, 100, out)) throw new java.io.IOException();
            }
            if (!temp.renameTo(picture())) throw new java.io.IOException();
            runOnUiThread(
                () -> {
                  photo = b;
                  put("bg", 2);
                  if (!isDestroyed()) {
                    settings = false;
                    draw();
                  }
                });
          } catch (Exception ex) {
            runOnUiThread(() -> toast("无法读取图片，请重新选择"));
          }
        });
  }

  void imeOff() {
    if (input != null) {
      ((android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE))
          .hideSoftInputFromWindow(input.getWindowToken(), 0);
      input = null;
    }
  }

  void showIme() {
    if (input == null) return;
    input.requestFocus();
    input.post(
        () -> {
          if (input != null && input.hasWindowFocus())
            ((android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE))
                .showSoftInput(input, 0);
        });
  }

  public void onWindowFocusChanged(boolean focus) {
    super.onWindowFocusChanged(focus);
    if (focus && input != null && input.isFocused()) showIme();
  }

  void searchField(LinearLayout host) {
    LinearLayout box = row();
    round(box, P, 15);
    add(host, box, 0, dp(36));
    EditText e = input = new EditText(this);
    e.setBackground(null);
    e.setSingleLine();
    e.setTextColor(W);
    e.setContentDescription("搜索应用");
    e.setTextSize(15);
    e.setPadding(dp(16), 0, 0, 0);
    e.setText(query);
    e.setSelection(query.length());
    e.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
    e.setFilters(new InputFilter[] {new InputFilter.LengthFilter(48)});
    add(box, e, 0, -1);
    TextView clear =
        btn(
            box,
            "×",
            21,
            34,
            36,
            G,
            () -> {
              e.setText("");
              showIme();
            });
    clear.setVisibility(query.isEmpty() ? 8 : 0);
    e.addTextChangedListener(
        new TextWatcher() {
          public void beforeTextChanged(CharSequence s, int a, int b, int c) {}

          public void onTextChanged(CharSequence s, int a, int b, int c) {}

          public void afterTextChanged(Editable s) {
            if (input == e) {
              query = s.toString();
              clear.setVisibility(query.isEmpty() ? 8 : 0);
              refresh();
            }
          }
        });
    e.setOnEditorActionListener(
        (v, id, event) -> {
          if (!shown.isEmpty()) launch(shown.get(0));
          return true;
        });
    showIme();
  }

  void pack(int count) {
    if (getResources().getConfiguration().screenWidthDp < 310
        || getResources().getConfiguration().fontScale > 1.35f) return;
    int index = list.getChildCount() - count;
    LinearLayout group = row();
    for (int i = 0; i < count; i++) {
      View child = list.getChildAt(index);
      int h = child.getLayoutParams().height;
      list.removeViewAt(index);
      if (i > 0) add(group, new Space(this), dp(5), 1);
      add(group, child, 0, h);
    }
    add(list, group, -1, -2);
    ((LinearLayout.LayoutParams) group.getLayoutParams()).bottomMargin = dp(4);
  }

  void toggle(String name, String k) {
    LinearLayout line = row();
    add(list, line, -1, dp(46));
    round(line, P, 13);
    ((LinearLayout.LayoutParams) line.getLayoutParams()).bottomMargin = dp(4);
    TextView t = btn(line, name, 13, 0, 46, W, null);
    t.setGravity(Gravity.CENTER_VERTICAL);
    t.setPadding(dp(9), 0, 0, 0);
    t.setEllipsize(TextUtils.TruncateAt.END);
    Switch sw = new Switch(this);
    sw.setChecked(get(k, k.equals("names") || k.equals("touch") ? 1 : 0) == 1);
    sw.setContentDescription(name);
    add(line, sw, -2, dp(46));
    add(line, new Space(this), dp(7), 1);
    sw.setOnCheckedChangeListener(
        (v, on) -> {
          tick(v);
          put(k, on ? 1 : 0);
        });
    line.setOnClickListener(v -> sw.toggle());
  }

  void colorPanel(boolean font, boolean gray) {
    Sheet sheet = new Sheet(font ? "文字颜色" : gray ? "背景亮度" : "纯色背景");
    int old = get(font ? "fontRGB" : "rgb", font ? W : K);
    int[] channels = {Color.red(old), Color.green(old), Color.blue(old)};
    TextView sample = btn(sheet.content, "", 18, -1, 86, W, null);
    Runnable display =
        () -> {
          int rgb = Color.rgb(channels[0], channels[1], channels[2]);
          round(sample, font ? (get("bg", 0) == 1 ? get("rgb", K) : K) : rgb, 18);
          sample.setTextColor(font ? rgb : textInk(rgb));
          sample.setText(
              "常用    搜索    "
                  + (gray
                      ? Math.round(channels[0] * 100 / 255f) + "%"
                      : String.format("#%06X", rgb & 0xffffff)));
        };
    SeekBar[] bars = new SeekBar[gray ? 1 : 3];
    for (int i = 0; i < bars.length; i++) {
      int j = i;
      LinearLayout l = row();
      add(sheet.content, l, -1, dp(54));
      btn(l, gray ? "亮度" : new String[] {"红", "绿", "蓝"}[i], 14, 42, 48, W, null);
      SeekBar bar = bars[i] = new SeekBar(this);
      add(l, bar, 0, dp(48));
      bar.setMax(255);
      bar.setProgress(channels[i]);
      int shade = gray ? W : new int[] {0xffff6060, 0xff31bd79, 0xff528cff}[i];
      bar.setProgressTintList(android.content.res.ColorStateList.valueOf(shade));
      bar.setThumbTintList(android.content.res.ColorStateList.valueOf(shade));
      bar.setOnSeekBarChangeListener(
          new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int x, boolean user) {
              channels[j] = x;
              if (gray) Arrays.fill(channels, x);
              display.run();
            }

            public void onStartTrackingTouch(SeekBar s) {}

            public void onStopTrackingTouch(SeekBar s) {
              tick(s);
            }
          });
    }
    if (gray) Arrays.fill(channels, channels[0]);
    display.run();
    LinearLayout swatches = row();
    add(sheet.content, swatches, -1, dp(58));
    for (int c :
        gray
            ? new int[] {Color.BLACK, 0xff444444, 0xff888888, 0xffcccccc, Color.WHITE}
            : new int[] {
              Color.BLACK, Color.WHITE, 0xffef6565, 0xffffbc4d, 0xff69d6af, 0xff649aff, 0xffb48af9
            }) {
      LinearLayout slot = row();
      slot.setGravity(Gravity.CENTER);
      add(swatches, slot, 0, -1);
      View dot = new View(this);
      add(slot, dot, dp(28), dp(28));
      round(dot, c, 16);
      ((GradientDrawable) dot.getBackground()).setStroke(dp(1), 0x70999999);
      click(
          slot,
          () -> {
            bars[0].setProgress(Color.red(c));
            if (!gray) {
              bars[1].setProgress(Color.green(c));
              bars[2].setProgress(Color.blue(c));
            }
          });
    }
    LinearLayout actions = row();
    add(sheet.content, actions, -1, dp(58));
    btn(actions, "取消", 16, 0, 48, G, sheet::dismiss);
    round(
        btn(
            actions,
            "应用",
            16,
            0,
            48,
            K,
            () -> {
              put(font ? "fontRGB" : "rgb", Color.rgb(channels[0], channels[1], channels[2]));
              put(font ? "textMode" : "bg", font ? 3 : 1);
              sheet.dismiss();
              options();
            }),
        W,
        22);
    sheet.open();
  }

  void styleOptions() {
    section("外观");
    String[] walls = {"跟随主题", "背景亮度", "自定义纯色", "选择图片"};
    item(
        "主页背景",
        new String[] {"跟随主题", String.format("#%06X", get("rgb", 0) & 0xffffff), "自定义图片"}
            [get("bg", 0)],
        () ->
            menu(
                "主页背景",
                walls,
                get("bg", 0) == 0 ? 0 : get("bg", 0) == 2 ? 3 : 2,
                i -> {
                  if (i == 0) {
                    put("bg", 0);
                    options();
                  } else if (i == 3) photoPicker();
                  else colorPanel(false, i == 1);
                }));
    String[] letters = {"自动黑白", "白色", "深色", "自定义颜色", "背景反色"};
    item(
        "文字颜色",
        letters[get("textMode", 0)],
        () ->
            menu(
                "文字颜色",
                letters,
                get("textMode", 0),
                i -> {
                  if (i == 3) colorPanel(true, false);
                  else {
                    put("textMode", i);
                    options();
                  }
                }));
    pack(2);
    toggle("显示应用名称", "names");
    toggle("文字描边", "outline");
    pack(2);
  }

  SharedPreferences pref;
  LinearLayout root;
  GridView grid;
  TextView status;
  LinearLayout rail;
  int page = 0, cols;
  boolean picking, typing, settings, loaded;
  String query = "";
  Set<String> fav, selected;
  ExecutorService worker = Executors.newSingleThreadExecutor();
  String[] modes = {"全图平均", "面积最大色", "忽略底色", "鲜艳色优先"},
      shapes = {"正方形", "圆角", "圆形"},
      colors = {"红", "橙", "黄", "绿", "青", "蓝", "紫"},
      tabs = {"常用", "搜索"};
  int[] angles = {0, 30, 60, 120, 180, 240, 280};

  static class App {
    int action = -1;
    String name, id;
    ComponentName comp;
    Bitmap icon;
    int[] tones = new int[4];
    Match match;
    double key;
    int score;

    String letter() {
      String s = match.full;
      return s.length() > 0 && s.charAt(0) >= 'A' && s.charAt(0) <= 'Z' ? s.substring(0, 1) : "#";
    }
  }

  ArrayList<App> apps = new ArrayList<>(), shown = new ArrayList<>();

  int get(String k, int v) {
    return pref.getInt(k, v);
  }

  void put(String k, int v) {
    pref.edit().putInt(k, v).apply();
  }

  int dp(int n) {
    return Math.round(getResources().getDisplayMetrics().density * n);
  }

  LinearLayout row() {
    LinearLayout l = new LinearLayout(this);
    l.setGravity(Gravity.CENTER_VERTICAL);
    return l;
  }

  LinearLayout stack() {
    LinearLayout l = row();
    l.setOrientation(1);
    l.setGravity(Gravity.TOP);
    return l;
  }

  void add(ViewGroup p, View v, int w, int h) {
    p.addView(v, new LinearLayout.LayoutParams(w, h, w == 0 || h == 0 ? 1 : 0));
  }

  void round(View v, int c, int rad) {
    GradientDrawable d = new GradientDrawable();
    d.setCornerRadius(dp(rad));
    d.setColor(c);
    v.setBackground(d);
  }

  void tick(View v) {
    if (get("touch", 1) == 1) v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
  }

  void click(View v, Runnable r) {
    v.setOnClickListener(
        x -> {
          tick(x);
          r.run();
        });
  }

  int home() {
    int h = get("home", 1);
    return h == 0 ? (get("last", 0) == 0 ? 0 : 2) : h == 1 ? 0 : 2;
  }

  protected void onRestart() {
    super.onRestart();
    if (!settings && !picking) go(home());
  }

  TextView label(String s, int size, int c) {
    TextView t = new TextView(this);
    t.setText(s);
    t.setTextSize(size);
    t.setTextColor(c);
    t.setGravity(Gravity.CENTER);
    t.setSingleLine();
    t.setIncludeFontPadding(false);
    return t;
  }

  TextView btn(LinearLayout l, String s, int size, int w, int h, int color, Runnable r) {
    TextView t = label(s, size, color);
    add(l, t, w > 0 ? dp(w) : w, dp(h));
    if (r != null) click(t, r);
    return t;
  }

  void toast(String s) {
    Toast.makeText(this, s, 0).show();
  }

  public void onCreate(Bundle b) {
    super.onCreate(b);
    getWindow().setStatusBarColor(K);
    getWindow().setNavigationBarColor(K);
    pref = getSharedPreferences("drawer", 0);
    fav = new HashSet<>(pref.getStringSet("fav", Collections.emptySet()));
    if (get("home", 1) == 3) put("home", 2);
    if (picture().isFile()) photo = BitmapFactory.decodeFile(picture().getAbsolutePath());
    root = stack();
    appearance(false);
    root.setPadding(dp(9), dp(5), dp(9), dp(4));
    setContentView(root);
    if (!pref.contains("fav")) pick();
    else go(home());
    load();
  }

  void load() {
    worker.execute(
        () -> {
          ArrayList<App> data = new ArrayList<>();
          Transliterator tr = null;
          try {
            tr = Transliterator.getInstance("Han-Latin");
          } catch (RuntimeException e) {
            runOnUiThread(() -> toast("此系统不支持拼音转换"));
          }
          Map<Character, String> syllables = new HashMap<>();
          PackageManager pm = getPackageManager();
          Set<String> ids = new HashSet<>();
          for (ResolveInfo ri :
              pm.queryIntentActivities(
                  new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)) {
            if (isDestroyed()) return;
            try {
              App a = new App();
              ActivityInfo info = ri.activityInfo;
              if (!info.exported || info.packageName.equals(getPackageName())) continue;
              a.comp = new ComponentName(info.packageName, info.name);
              a.id = a.comp.flattenToString();
              if (!ids.add(a.id)) continue;
              a.name = ri.loadLabel(pm).toString().trim();
              StringBuilder words = new StringBuilder();
              for (int i = 0; i < a.name.length(); i++) {
                char ch = a.name.charAt(i);
                if (tr != null && Character.UnicodeScript.of(ch) == Character.UnicodeScript.HAN) {
                  if (!syllables.containsKey(ch))
                    syllables.put(
                        ch,
                        java.text.Normalizer.normalize(
                                tr.transliterate(String.valueOf(ch)), java.text.Normalizer.Form.NFD)
                            .replaceAll("\\p{M}+", ""));
                  words.append(' ').append(syllables.get(ch)).append(' ');
                } else words.append(ch);
              }
              a.match = new Match(words.toString());
              Drawable icon = ri.loadIcon(pm);
              int size = Math.min(128, dp(64));
              a.icon = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
              Canvas cv = new Canvas(a.icon);
              if (icon instanceof AdaptiveIconDrawable) {
                AdaptiveIconDrawable ad = (AdaptiveIconDrawable) icon;
                int pad = size / 4;
                for (Drawable layer : new Drawable[] {ad.getBackground(), ad.getForeground()})
                  if (layer != null) {
                    layer.setBounds(-pad, -pad, size + pad, size + pad);
                    layer.draw(cv);
                  }
              } else {
                icon.setBounds(0, 0, size, size);
                icon.draw(cv);
              }
              Bitmap sm = Bitmap.createScaledBitmap(a.icon, 32, 32, true);
              int[] px = new int[1024];
              sm.getPixels(px, 0, 32, 0, 0, 32, 32);
              for (int j = 0; j < 4; j++) a.tones[j] = Tone.color(px, 32, j);
              data.add(a);
            } catch (RuntimeException ex) {
              android.util.Log.w("Drawer", "Icon skipped", ex);
            }
          }
          runOnUiThread(
              () -> {
                if (isDestroyed()) return;
                apps = data;
                loaded = true;
                if (!settings) refresh();
              });
        });
  }

  protected void onDestroy() {
    worker.shutdownNow();
    super.onDestroy();
  }

  protected void onNewIntent(Intent i) {
    super.onNewIntent(i);
    if (!picking && !settings) go(home());
  }

  void go(int p) {
    if (!picking) put("last", p);
    page = p;
    typing = false;
    query = "";
    draw();
  }

  void pick() {
    selected = new HashSet<>(fav);
    picking = true;
    go(0);
  }

  void finishPick() {
    fav = selected;
    pref.edit().putStringSet("fav", new HashSet<>(fav)).apply();
    picking = false;
    go(fav.isEmpty() ? 2 : 0);
  }

  public void onBackPressed() {
    if (settings) {
      settings = false;
      draw();
    } else if (!query.isEmpty()) {
      query = "";
      if (input != null) input.setText("");
      refresh();
    } else if (typing) {
      typing = false;
      draw();
    } else if (picking) {
      picking = false;
      go(fav.isEmpty() ? 2 : 0);
    } else finish();
  }

  boolean keyboard() {
    return typing || page == 2;
  }

  String order() {
    return picking ? "pickSort" : "sort" + page;
  }

  boolean az() {
    return get(order(), 0) == 1;
  }

  boolean nine() {
    return get("nine", 0) == 1;
  }

  void draw() {
    imeOff();
    appearance(false);
    if (grid != null) grid.setAdapter(null);
    root.removeAllViews();
    controls =
        picking
            ? new App[0]
            : page == 0
                ? new App[] {shortcut(2), shortcut(1), shortcut(3)}
                : new App[] {shortcut(0), shortcut(3)};
    if (picking) {
      LinearLayout top = row();
      add(root, top, -1, dp(48));
      round(top, P, 16);
      btn(top, "‹", 32, 40, 48, W, this::onBackPressed);
      if (typing && system()) searchField(top);
      else btn(top, "选择应用", 19, 0, 48, W, null).setGravity(Gravity.CENTER_VERTICAL);
      btn(
          top,
          typing ? "收起" : "搜索",
          14,
          56,
          48,
          G,
          () -> {
            typing = !typing;
            query = "";
            draw();
          });
      btn(top, "完成", 16, 62, 48, W, this::finishPick);
    }
    cols = get("cols", 5);
    status = btn(root, "", 15, -1, 42, keyboard() ? G : ink, null);
    if (keyboard()) {
      round(status, P, 16);
      status.setEllipsize(TextUtils.TruncateAt.START);
    }
    LinearLayout body = row();
    add(root, body, -1, 0);
    grid = new GridView(this);
    grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
    grid.setColumnWidth(1);
    grid.setNumColumns(
        Math.min(cols, Math.max(1, getResources().getDisplayMetrics().widthPixels - dp(42))));
    grid.setSelector(new ColorDrawable(0));
    grid.setAdapter(adapter);
    grid.setOnItemClickListener(
        (p, v, i, id) -> {
          tick(v);
          launch(at(i));
        });
    grid.setOnItemLongClickListener(
        (p, v, i, id) -> {
          App a = at(i);
          if (a.action >= 0) return false;
          override(a);
          return true;
        });
    add(body, grid, 0, -1);
    rail = stack();
    add(body, rail, dp(23), -1);
    if (picking) {
      LinearLayout bar = row();
      add(root, bar, -1, dp(43));
      round(bar, P, 14);
      btn(bar, "全选当前结果", 14, 0, 40, W, () -> select(true));
      btn(bar, "取消当前选择", 14, 0, 40, G, () -> select(false));
    }
    if (!picking && keyboard() && system()) {
      LinearLayout bar = row();
      add(root, bar, -1, dp(40));
      searchField(bar);
    }
    if (keyboard() && !system()) keys();
    refresh();
  }

  void select(boolean yes) {
    for (App a : shown)
      if (yes) selected.add(a.id);
      else selected.remove(a.id);
    refresh();
  }

  void launch(App a) {
    switch (a.action) {
      case 0:
        go(0);
        return;
      case 1:
        go(2);
        return;
      case 2:
        pick();
        return;
      case 3:
        options();
        return;
    }
    if (picking) {
      if (!selected.add(a.id)) selected.remove(a.id);
      adapter.notifyDataSetChanged();
      summary();
      return;
    }
    try {
      // Use launcher semantics so the target never sits above the drawer in its back stack.
      Intent target = Intent.makeMainActivity(a.comp);
      target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
      startActivity(target);
      if (page == 2) {
        query = "";
        refresh();
      }
    } catch (Exception e) {
      toast("应用不可用，正在刷新");
      load();
    }
  }

  void summary() {
    String msg = picking && loaded && shown.isEmpty() ? "没有匹配的应用" : "";
    if (keyboard() && system()) {
      status.setVisibility(loaded && shown.isEmpty() ? 0 : 8);
      status.setText("没有匹配的应用");
      return;
    }
    if (keyboard())
      msg = query.isEmpty() ? "" : query + (shown.isEmpty() && loaded ? "   ·   无匹配" : "");
    status.setVisibility(msg.isEmpty() ? View.GONE : View.VISIBLE);
    status.setText(msg);
  }

  void refresh() {
    shown.clear();
    int mode = get("mode", 0),
        start = angles[get("start", 0)],
        white = get("white", 90),
        black = get("black", 12),
        gray = get("gray", 15);
    for (App a : apps) {
      if (!picking && page == 0 && !fav.contains(a.id)) continue;
      String q = query.trim().toUpperCase(Locale.ROOT);
      a.score =
          a.name.toUpperCase(Locale.ROOT).contains(q) ? 0 : a.match.rank(q, !system() && nine());
      if (a.score == 99) continue;
      int manual = get(a.id, -1);
      a.key =
          manual < 0
              ? Tone.key(a.tones[mode], start, white, black, gray, get("first", 0) == 1)
              : manual < 7
                  ? (angles[manual] + 360 - start) % 360
                  : (get("first", 0) == 1 ? -10 : 400) + manual - 7;
      shown.add(a);
    }
    boolean alpha = az();
    shown.sort(
        (a, b) -> {
          int c = Integer.compare(a.score, b.score);
          if (c == 0 && !alpha) c = Double.compare(a.key, b.key);
          if (c == 0)
            c =
                (a.letter().equals("#") ? "~" : a.letter())
                    .compareTo(b.letter().equals("#") ? "~" : b.letter());
          if (c == 0) c = a.match.full.compareTo(b.match.full);
          return c != 0 ? c : a.name.compareTo(b.name);
        });
    rail.removeAllViews();
    rail.setVisibility(alpha && query.isEmpty() ? 0 : 8);
    if (rail.getVisibility() == 0) {
      String last = "";
      for (int i = 0; i < shown.size(); i++) {
        String s = shown.get(i).letter();
        if (s.equals(last)) continue;
        last = s;
        int pos = i + controls.length;
        TextView v = label(s, 10, ink);
        rail.addView(v, new LinearLayout.LayoutParams(-1, 0, 1));
        click(v, () -> grid.setSelection(pos));
      }
    }
    summary();
    adapter.notifyDataSetChanged();
    grid.setSelection(0);
  }

  BaseAdapter adapter =
      new BaseAdapter() {
        public int getCount() {
          return shown.size() + controls.length;
        }

        public Object getItem(int i) {
          return at(i);
        }

        public long getItemId(int i) {
          return i;
        }

        public View getView(int i, View v, ViewGroup p) {
          Cell c = v == null ? new Cell() : (Cell) v;
          c.a = at(i);
          c.setContentDescription(c.a.name);
          c.requestLayout();
          c.invalidate();
          return c;
        }
      };

  static int iconSide(int width, int cap, int spacing) {
    float fraction = spacing / 1000f;
    float limit =
        spacing <= 210
            ? cap + Math.max(0, width - cap) * (1 - spacing / 210f)
            : cap * (1 - fraction) / .79f;
    return Math.max(1, Math.round(Math.min(width * (1 - fraction), limit)));
  }

  class Cell extends View {
    App a;
    Paint paint = new Paint(3);
    RectF rect = new RectF();
    Path path = new Path();
    int side, gap;

    Cell() {
      super(Main.this);
    }

    protected void onMeasure(int spec, int h) {
      int w = Math.max(1, MeasureSpec.getSize(spec));
      int spacing = get("spacing", 210);
      side = iconSide(w, dp(get("size", 54)), spacing);
      gap = Math.round(w * (spacing / 1000f));
      setMeasuredDimension(w, side + gap + (get("names", 1) == 1 ? dp(20) : 0));
    }

    protected void onDraw(Canvas c) {
      float x = getWidth() / 2f, y = gap / 2f, r = side / 2f;
      rect.set(x - r, y, x + r, y + side);
      float rad = new float[] {0, side * .23f, r}[get("shape", 1)];
      paint.setColor(W);
      path.reset();
      path.addRoundRect(rect, rad, rad, Path.Direction.CW);
      c.save();
      c.clipPath(path);
      c.drawBitmap(a.icon, null, rect, paint);
      c.restore();
      if (get("names", 1) == 1) {
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(dp(11));
        paint.setColor(0xffdddddf);
        String s =
            TextUtils.ellipsize(
                    a.name, new TextPaint(paint), getWidth() - 1, TextUtils.TruncateAt.END)
                .toString();
        lettering(c, paint, s, x, y + side + dp(15), localInk(this, x, y + side + dp(11)));
      }
      if (picking) {
        boolean yes = selected.contains(a.id);
        float u = x + .79f * r, v = y + .22f * r, k = r * .38f;
        paint.setColor(yes ? K : G);
        c.drawCircle(u, v, k * 1.13f, paint);
        paint.setColor(yes ? W : P);
        c.drawCircle(u, v, k, paint);
        if (yes) {
          paint.setColor(K);
          paint.setStrokeWidth(k * .2f);
          c.drawLine(u - k * .5f, v, u - k * .12f, v + k * .4f, paint);
          c.drawLine(u - k * .12f, v + k * .4f, u + k * .55f, v - k * .42f, paint);
        }
      }
    }
  }

  void keys() {
    int height =
        Math.min(54, Math.max(27, (int) (getResources().getConfiguration().screenHeightDp * .065)));
    String[][] rows =
        nine()
            ? new String[][] {
              {"1", "2 ABC", "3 DEF"}, {"4 GHI", "5 JKL", "6 MNO"}, {"7 PQRS", "8 TUV", "9 WXYZ"}
            }
            : new String[][] {
              "Q W E R T Y U I O P".split(" "),
              "A S D F G H J K L".split(" "),
              "Z X C V B N M".split(" ")
            };
    for (String[] keys : rows) {
      LinearLayout l = row();
      add(root, l, -1, dp(height));
      float gap = nine() ? 0 : (10 - keys.length) * .5f;
      if (gap > 0) l.addView(new Space(this), new LinearLayout.LayoutParams(0, 1, gap));
      for (String s : keys)
        key(
            l,
            s,
            height,
            () -> {
              if (query.length() < 48) query += s.charAt(0);
              refresh();
            });
      if (gap > 0) l.addView(new Space(this), new LinearLayout.LayoutParams(0, 1, gap));
    }
    LinearLayout l = row();
    add(root, l, -1, dp(height));
    key(
        l,
        nine() ? "26 键" : "九宫格",
        height,
        () -> {
          put("nine", nine() ? 0 : 1);
          query = "";
          draw();
        });
    if (nine())
      key(
          l,
          "0",
          height,
          () -> {
            if (query.length() < 48) query += "0";
            refresh();
          });
    key(
        l,
        "清空",
        height,
        () -> {
          query = "";
          refresh();
        });
    key(
        l,
        "退格",
        height,
        () -> {
          if (!query.isEmpty()) query = query.substring(0, query.length() - 1);
          refresh();
        });
  }

  void key(LinearLayout l, String s, int h, Runnable r) {
    LinearLayout cell = row();
    add(l, cell, 0, -1);
    cell.setPadding(dp(2), 0, dp(2), 0);
    TextView v = btn(cell, s, s.length() == 1 ? 17 : 14, -1, h - 6, W, null);
    GradientDrawable tile = new GradientDrawable();
    tile.setColor(light ? 0xffe2e2e8 : s.length() == 1 ? 0xff303035 : 0xff222226);
    tile.setCornerRadius(dp(8));
    v.setBackground(
        new RippleDrawable(android.content.res.ColorStateList.valueOf(0x55ffffff), tile, null));
    click(cell, r);
    cell.setAddStatesFromChildren(false);
    v.setDuplicateParentStateEnabled(true);
  }

  void override(App a) {
    String[] items = {"自动取色", "红色", "橙色", "黄色", "绿色", "青色", "蓝色", "紫色", "白色", "灰色", "黑色"};
    menu(
        a.name + " · 指定颜色",
        items,
        get(a.id, -1) + 1,
        i -> {
          put(a.id, i - 1);
          refresh();
        });
  }

  class Sheet extends Dialog {
    LinearLayout content;

    Sheet(String title) {
      super(Main.this, android.R.style.Theme_Material_Dialog_NoActionBar);
      Window win = getWindow();
      win.setBackgroundDrawable(new ColorDrawable(0));
      win.setGravity(Gravity.BOTTOM);
      win.setDimAmount(.68f);
      win.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
      LinearLayout base = stack();
      base.setPadding(dp(18), dp(12), dp(18), dp(18));
      round(base, light ? 0xfff7f7fa : 0xff151518, 26);
      LinearLayout grip = row();
      grip.setGravity(Gravity.CENTER);
      add(base, grip, -1, dp(8));
      View mark = new View(Main.this);
      add(grip, mark, dp(36), dp(4));
      round(mark, 0xff55555a, 3);
      TextView head = btn(base, title, 18, -1, 58, W, null);
      head.setTypeface(Typeface.DEFAULT_BOLD);
      head.setEllipsize(TextUtils.TruncateAt.END);
      ScrollView sv = new ScrollView(Main.this);
      add(base, sv, -1, -2);
      content = stack();
      sv.addView(content);
      setContentView(base);
      setCanceledOnTouchOutside(true);
    }

    void open() {
      show();
      getWindow()
          .setLayout(
              Math.min(dp(480), getResources().getDisplayMetrics().widthPixels - dp(16)), -2);
    }
  }

  void menu(String title, String[] values, int current, java.util.function.IntConsumer fn) {
    Sheet sheet = new Sheet(title);
    int[] dots = {
      0xffff565c,
      0xffff9025,
      0xffffcc22,
      0xff43cf80,
      0xff30dbdd,
      0xff509cff,
      0xffa881ff,
      -1,
      0xff888888,
      Color.BLACK
    };
    for (int j = 0; j < values.length; j++) {
      int i = j;
      boolean on = i == current;
      LinearLayout l = row();
      add(sheet.content, l, -1, dp(53));
      l.setPadding(dp(16), 0, dp(16), 0);
      round(l, on ? (light ? 0xffdedee6 : 0xff303035) : 0x00000000, 15);
      if (title.equals("图标形状") || title.equals("色相起点") || title.endsWith("指定颜色") && i > 0) {
        View sw = new View(this);
        int index = title.endsWith("指定颜色") ? i - 1 : i;
        add(l, sw, dp(22), dp(22));
        round(
            sw,
            title.equals("图标形状") ? W : dots[index],
            title.equals("图标形状") ? new int[] {0, 5, 11}[i] : 11);
        ((LinearLayout.LayoutParams) sw.getLayoutParams()).rightMargin = dp(14);
      }
      TextView name = btn(l, values[i], 16, 0, 50, on ? W : G, null);
      name.setGravity(Gravity.CENTER_VERTICAL);
      if (on) {
        name.setTypeface(Typeface.DEFAULT_BOLD);
        TextView mark = btn(l, "✓", 15, 24, 24, K, null);
        round(mark, W, 12);
      }
      click(
          l,
          () -> {
            sheet.dismiss();
            fn.accept(i);
          });
    }
    btn(sheet.content, "取消", 15, -1, 52, G, sheet::dismiss);
    sheet.open();
  }

  void columns(String k) {
    Sheet sheet = new Sheet("自定义列数");
    LinearLayout field = row();
    add(sheet.content, field, -1, dp(72));
    round(field, light ? 0xffe5e5ea : 0xff242429, 18);
    EditText e = new EditText(this);
    e.setInputType(InputType.TYPE_CLASS_NUMBER);
    e.setBackground(null);
    e.setTextColor(W);
    e.setTextSize(26);
    e.setSingleLine(true);
    e.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
    e.setGravity(Gravity.CENTER);
    e.setIncludeFontPadding(false);
    e.setPadding(0, 0, 0, 0);
    e.setText("" + get(k, 5));
    e.setSelectAllOnFocus(true);
    click(e, () -> {});
    btn(field, "−", 26, 56, 64, W, () -> step(e, -1));
    add(field, e, 0, -1);
    btn(field, "＋", 23, 56, 64, W, () -> step(e, 1));
    TextView hint = btn(sheet.content, "输入正整数，列数越多图标越小", 13, -1, 48, G, null);
    Runnable save =
        () -> {
          try {
            int n = Integer.parseInt(e.getText().toString());
            if (n < 1) throw new NumberFormatException();
            put(k, n);
            sheet.dismiss();
            update();
          } catch (NumberFormatException x) {
            hint.setText("请输入有效正整数");
            hint.setTextColor(0xffff8888);
          }
        };
    LinearLayout actions = row();
    add(sheet.content, actions, -1, dp(54));
    round(btn(actions, "取消", 16, 0, 48, W, sheet::dismiss), P, 22);
    add(actions, new Space(this), dp(12), 1);
    round(btn(actions, "保存", 16, 0, 48, K, save), W, 22);
    e.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
    e.setOnEditorActionListener(
        (v, id, ev) -> {
          tick(v);
          save.run();
          return true;
        });
    sheet.open();
  }

  void step(EditText e, int change) {
    int n = 1;
    try {
      n = Integer.parseInt(e.getText().toString());
    } catch (Exception ignored) {
    }
    e.setText("" + Math.max(1, Math.min(Integer.MAX_VALUE, (long) n + change)));
    e.setSelection(e.length());
  }

  LinearLayout list;
  ScrollView scroll;

  void update() {
    if (settings) options();
    else draw();
  }

  void section(String s) {
    TextView t = btn(list, "  " + s, 13, -1, 33, G, null);
    t.setGravity(Gravity.BOTTOM);
    t.setPadding(0, 0, 0, dp(6));
  }

  void item(String s, String val, Runnable r) {
    LinearLayout l = stack();
    add(list, l, -1, dp(52));
    round(l, P, 13);
    ((LinearLayout.LayoutParams) l.getLayoutParams()).bottomMargin = dp(4);
    click(l, r);
    l.setGravity(Gravity.CENTER);
    btn(l, s, 12, -1, 20, G, null);
    TextView v = btn(l, val + "  ›", 14, -1, 23, W, null);
    v.setEllipsize(TextUtils.TruncateAt.END);
  }

  void choice(String title, String k, int def, String... values) {
    item(
        title,
        values[get(k, def)],
        () ->
            menu(
                title,
                values,
                get(k, def),
                i -> {
                  put(k, i);
                  options();
                }));
  }

  void spacingControl() {
    LinearLayout group = row();
    add(list, group, -1, dp(44));
    TextView title = btn(group, "", 13, 154, 44, W, null);
    View demo =
        new View(this) {
          Paint p = new Paint(3);

          protected void onDraw(Canvas c) {
            int w = Math.min(getWidth() / 5, dp(46)), size = iconSide(w, w, get("spacing", 210));
            int[] hues = {0xfffa525d, 0xffffa134, 0xff4dcc88, 0xff428ffa, 0xffa17aff};
            for (int i = 0; i < 5; i++) {
              float x = (getWidth() - 5 * w) / 2f + i * w + (w - size) / 2f,
                  y = (getHeight() - size) / 2f;
              float r = new float[] {0, size * .23f, size * .5f}[get("shape", 1)];
              p.setColor(hues[i]);
              c.drawRoundRect(x, y, x + size, y + size, r, r, p);
            }
          }
        };
    add(list, demo, -1, dp(50));
    SeekBar s = new SeekBar(this);
    s.setMax(650);
    s.setProgressTintList(android.content.res.ColorStateList.valueOf(W));
    s.setThumbTintList(android.content.res.ColorStateList.valueOf(W));
    add(group, s, 0, dp(44));
    s.setOnSeekBarChangeListener(
        new SeekBar.OnSeekBarChangeListener() {
          public void onStartTrackingTouch(SeekBar bar) {}

          public void onProgressChanged(SeekBar bar, int value, boolean user) {
            title.setText(String.format(Locale.ROOT, "图标间距    %.1f%%", value / 10f));
            if (user) put("spacing", value);
            demo.invalidate();
          }

          public void onStopTrackingTouch(SeekBar bar) {
            tick(bar);
          }
        });
    s.setProgress(get("spacing", 210));
    if (s.getProgress() == 0) title.setText("图标间距    0.0%");
  }

  void slider(String name, String k, int def, int low, int high, String unit) {
    int n = get(k, def);
    LinearLayout line = row();
    add(list, line, -1, dp(44));
    TextView t = btn(line, name + "  " + n + unit, 13, 154, 44, W, null);
    SeekBar s = new SeekBar(this);
    s.setProgressTintList(android.content.res.ColorStateList.valueOf(W));
    s.setThumbTintList(android.content.res.ColorStateList.valueOf(W));
    s.setMax(high - low);
    s.setProgress(n - low);
    add(line, s, 0, dp(44));
    s.setOnSeekBarChangeListener(
        new SeekBar.OnSeekBarChangeListener() {
          public void onStartTrackingTouch(SeekBar x) {}

          public void onProgressChanged(SeekBar x, int v, boolean u) {
            t.setText(name + "  " + (low + v) + unit);
          }

          public void onStopTrackingTouch(SeekBar x) {
            tick(x);
            put(k, x.getProgress() + low);
            preview();
          }
        });
  }

  TextView example;

  void preview() {
    int[] samples = new int[100];
    Arrays.fill(samples, W);
    for (int i = 33; i < 37; i++) {
      samples[i] = samples[i + 10] = samples[i + 20] = 0xffffcc00;
    }
    int c = Tone.color(samples, 10, get("mode", 0));
    double key = Tone.key(c, 0, get("white", 90), get("black", 12), get("gray", 15), false);
    String s = key >= 402 ? "黑色" : key >= 401 ? "灰色" : key >= 400 ? "白色" : "黄色";
    example.setText("白底黄点  →  " + s);
    example.setTextColor(c);
    round(example, Color.BLACK, 12);
  }

  void options() {
    imeOff();
    appearance(true);
    int offset = settings ? scroll.getScrollY() : 0;
    settings = true;
    root.removeAllViews();
    LinearLayout top = row();
    add(root, top, -1, dp(50));
    btn(top, "‹", 32, 42, 46, W, this::onBackPressed);
    btn(top, "设置", 20, 0, 48, W, null).setGravity(Gravity.CENTER_VERTICAL);
    scroll = new ScrollView(this);
    add(root, scroll, -1, 0);
    list = stack();
    scroll.addView(list);
    section("使用偏好");
    choice("默认启动页", "home", 1, "上次使用的页面", "常用", "搜索");
    choice("主题", "theme", 1, "跟随系统", "深色", "浅色");
    pack(2);
    toggle("系统键盘", "system");
    toggle("触感反馈", "touch");
    pack(2);
    styleOptions();
    section("网格布局");
    item("统一列数", "" + get("cols", 5), () -> columns("cols"));
    choice("图标形状", "shape", 1, shapes);
    pack(2);
    spacingControl();
    slider("图标参考尺寸", "size", 54, 16, 110, " dp");
    section("排序方式 · 各页分别记忆");
    for (int i = 0; i < 2; i++) choice(tabs[i], "sort" + (i * 2), 0, "颜色", "A–Z");
    choice("选择应用", "pickSort", 0, "颜色", "A–Z");
    pack(3);
    section("颜色排序 · 长按图标可单独指定颜色");
    choice("取色规则", "mode", 0, modes);
    choice("色相起点", "start", 0, colors);
    choice("黑白灰位置", "first", 0, "末尾", "开头");
    pack(3);
    String[] desc = {"按面积平均，保留白底和黑底", "取像素数量最多的相近色组", "排除与边缘相连的相似底色后取平均", "按色彩鲜艳程度加权平均"};
    btn(list, desc[get("mode", 0)], 13, -1, 38, G, null);
    example = btn(list, "", 15, -1, 42, W, null);
    preview();
    section("中性色判定");
    slider("白色最低亮度", "white", 90, 60, 100, "%");
    slider("黑色最高亮度", "black", 12, 0, 40, "%");
    slider("中性色最高饱和度", "gray", 15, 0, 60, "%");
    btn(
        list,
        "恢复默认取色参数",
        15,
        -1,
        54,
        W,
        () -> {
          for (String k : new String[] {"white", "black", "gray", "mode", "start", "first"})
            pref.edit().remove(k).apply();
          options();
        });
    btn(
        list,
        "刷新应用列表",
        15,
        -1,
        58,
        W,
        () -> {
          settings = false;
          loaded = false;
          draw();
          load();
        });
    pack(2);
    scroll.post(() -> scroll.scrollTo(0, offset));
  }
}
