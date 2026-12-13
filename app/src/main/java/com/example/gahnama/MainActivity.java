package com.example.gahnama;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.icu.util.Calendar;
import android.icu.util.ULocale;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final String[] CALS = {"persian", "gregorian", "islamic-umalqura"};
    private static final String[] LANGS = {"فارسی", "English", "العربية"};
    private static final int[] COLORS = {0xFF6366F1, 0xFF06B6D4, 0xFF10B981, 0xFFF43F5E, 0xFFF59E0B};

    private static final String[][][] MONTHS = {
        { // fa
            "فروردین,اردیبهشت,خرداد,تیر,مرداد,شهریور,مهر,آبان,آذر,دی,بهمن,اسفند".split(","),
            "ژانویه,فوریه,مارس,آوریل,مه,ژوئن,ژوئیه,اوت,سپتامبر,اکتبر,نوامبر,دسامبر".split(","),
            "محرم,صفر,ربیع‌الاول,ربیع‌الثانی,جمادی‌الاول,جمادی‌الثانی,رجب,شعبان,رمضان,شوال,ذی‌القعده,ذی‌الحجه".split(",")
        },
        { // en
            "Farvardin,Ordibehesht,Khordad,Tir,Mordad,Shahrivar,Mehr,Aban,Azar,Dey,Bahman,Esfand".split(","),
            "January,February,March,April,May,June,July,August,September,October,November,December".split(","),
            "Muharram,Safar,Rabi I,Rabi II,Jumada I,Jumada II,Rajab,Shaban,Ramadan,Shawwal,Dhu al-Qadah,Dhu al-Hijjah".split(",")
        },
        { // ar
            "فروردين,أرديبهشت,خرداد,تير,مرداد,شهريور,مهر,آبان,آذر,دي,بهمن,إسفند".split(","),
            "يناير,فبراير,مارس,أبريل,مايو,يونيو,يوليو,أغسطس,سبتمبر,أكتوبر,نوفمبر,ديسمبر".split(","),
            "محرم,صفر,ربيع الأول,ربيع الآخر,جمادى الأولى,جمادى الآخرة,رجب,شعبان,رمضان,شوال,ذو القعدة,ذو الحجة".split(",")
        }
    };
    // Sunday first
    private static final String[][] WEEK = {
        {"ی", "د", "س", "چ", "پ", "ج", "ش"},
        {"Su", "Mo", "Tu", "We", "Th", "Fr", "Sa"},
        {"أح", "إث", "ثل", "أر", "خم", "جم", "سب"}
    };
    private static final String[][] T = {
        {"تنظیمات", "امروز", "حالت تیره", "حالت روشن", "رنگ", "زبان", "تقویم", "شمسی", "میلادی", "قمری", "اصلاح قمری"},
        {"Settings", "Today", "Dark", "Light", "Color", "Language", "Calendar", "Solar Hijri", "Gregorian", "Lunar Hijri", "Lunar adjust"},
        {"الإعدادات", "اليوم", "داكن", "فاتح", "اللون", "اللغة", "التقويم", "شمسي", "ميلادي", "قمري", "تعديل الهجري"}
    };

    private SharedPreferences prefs;
    private int lang, cal, color, hijri, monthOffset = 0, anim = 2; // 1 next, -1 prev, 2 enter, 3 select
    private boolean dark, settings = false;
    private long selected = System.currentTimeMillis();

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("s", MODE_PRIVATE);
        lang = prefs.getInt("lang", 0);
        cal = prefs.getInt("cal", 0);
        color = prefs.getInt("color", 0);
        hijri = prefs.getInt("hijri", 0);
        dark = prefs.getBoolean("dark", true);
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void save() {
        prefs.edit().putInt("lang", lang).putInt("cal", cal).putInt("color", color)
                .putInt("hijri", hijri).putBoolean("dark", dark).apply();
        render();
    }

    /** ICU calendar of the given system for an instant; lunar offset applied to islamic. */
    private Calendar make(int system, long time) {
        Calendar c = Calendar.getInstance(new ULocale("en_US@calendar=" + CALS[system]));
        c.setTimeInMillis(time);
        if (system == 2) c.add(Calendar.DATE, hijri);
        return c;
    }

    private String num(int n) {
        String s = String.valueOf(n);
        if (lang == 1) return s;
        char zero = lang == 0 ? '۰' : '٠';
        StringBuilder b = new StringBuilder();
        for (char ch : s.toCharArray()) b.append((char) (zero + ch - '0'));
        return b.toString();
    }

    private String full(int system, long time) {
        Calendar c = make(system, time);
        return num(c.get(Calendar.DAY_OF_MONTH)) + " " + MONTHS[lang][system][c.get(Calendar.MONTH)]
                + " " + num(c.get(Calendar.YEAR));
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private int fg() {
        return dark ? Color.WHITE : 0xFF111827;
    }

    private GradientDrawable glass(int top, int bottom, int radius) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{top, bottom});
        g.setCornerRadius(dp(radius));
        g.setStroke(dp(1), dark ? 0x55FFFFFF : 0xEEFFFFFF);
        return g;
    }

    private GradientDrawable panel() {
        return glass(dark ? 0x38FFFFFF : 0xCCFFFFFF, dark ? 0x10FFFFFF : 0x66FFFFFF, 28);
    }

    private TextView text(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(fg());
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private LinearLayout box(int orientation) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(orientation);
        return l;
    }

    private void chip(LinearLayout row, String label, boolean on, int fill, Runnable action) {
        TextView t = text(label, 14);
        int c = fill != 0 ? fill : on ? COLORS[color] : (dark ? 0x22FFFFFF : 0x88FFFFFF);
        t.setBackground(glass(c, c, 18));
        if (on && fill == 0) t.setTextColor(Color.WHITE);
        t.setOnClickListener(v -> action.run());
        springy(t);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(44), 1);
        lp.setMargins(dp(3), dp(3), dp(3), dp(3));
        row.addView(t, lp);
    }

    private LinearLayout row(LinearLayout parent) {
        LinearLayout r = box(LinearLayout.HORIZONTAL);
        parent.addView(r);
        return r;
    }

    private void add(LinearLayout parent, View v) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(6), 0, dp(6));
        parent.addView(v, lp);
        if (anim == 2 || anim == 1 || anim == -1) {
            boolean rtl = lang != 1;
            v.setAlpha(0f);
            if (anim == 2) {
                v.setTranslationY(dp(60));
                v.setRotationX(12f);
            } else {
                v.setTranslationX(dp(120) * anim * (rtl ? -1 : 1));
            }
            v.animate().alpha(1f).translationX(0).translationY(0).rotationX(0)
                    .setStartDelay(parent.getChildCount() * 60L).setDuration(420)
                    .setInterpolator(new DecelerateInterpolator(2f)).start();
        }
    }

    private void render() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setFitsSystemWindows(true);
        int base = dark ? 0xFF090B14 : 0xFFF1F4FB;
        int tint = (COLORS[color] & 0x00FFFFFF) | (dark ? 0x77000000 : 0x55000000);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(base);
        root.addView(new Aurora(blend(base, tint)), new FrameLayout.LayoutParams(-1, -1));
        root.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        getWindow().setStatusBarColor(base);
        getWindow().setNavigationBarColor(base);
        getWindow().getDecorView().setSystemUiVisibility(dark ? 0
                : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);

        LinearLayout page = box(LinearLayout.VERTICAL);
        page.setLayoutDirection(lang == 1 ? View.LAYOUT_DIRECTION_LTR : View.LAYOUT_DIRECTION_RTL);
        page.setPadding(dp(14), dp(14), dp(14), dp(14));
        scroll.addView(page);

        LinearLayout top = row(page);
        chip(top, T[lang][1], false, 0, () -> {
            selected = System.currentTimeMillis();
            monthOffset = 0;
            anim = 2;
            render();
        });
        chip(top, "⚙ " + T[lang][0], settings, 0, () -> {
            settings = !settings;
            anim = 2;
            render();
        });
        if (settings) addSettings(page);
        else addCalendar(page);
        setContentView(root);
        anim = 0;
    }

    private int blend(int base, int over) {
        float a = Color.alpha(over) / 255f;
        return Color.rgb((int) (Color.red(base) * (1 - a) + Color.red(over) * a),
                (int) (Color.green(base) * (1 - a) + Color.green(over) * a),
                (int) (Color.blue(base) * (1 - a) + Color.blue(over) * a));
    }

    private void addCalendar(LinearLayout page) {
        // first day of the shown month
        Calendar c = make(cal, System.currentTimeMillis());
        c.set(Calendar.DAY_OF_MONTH, 1);
        c.add(Calendar.MONTH, monthOffset);
        int days = c.getActualMaximum(Calendar.DAY_OF_MONTH);
        int weekStart = lang == 1 && cal == 1 ? 0 : 6; // Sunday or Saturday
        int lead = (c.get(Calendar.DAY_OF_WEEK) - 1 - weekStart + 7) % 7;
        // back to real time (undo lunar offset)
        long first = c.getTimeInMillis() - (cal == 2 ? hijri * 86400000L : 0);

        LinearLayout card = swipeBox();
        card.setBackground(panel());
        card.setPadding(dp(8), dp(10), dp(8), dp(10));

        LinearLayout head = row(card);
        chip(head, "‹", false, 0, () -> move(-1));
        TextView title = text(MONTHS[lang][cal][c.get(Calendar.MONTH)] + " " + num(c.get(Calendar.YEAR)), 20);
        head.addView(title, new LinearLayout.LayoutParams(0, dp(50), 4));
        chip(head, "›", false, 0, () -> move(1));

        LinearLayout names = row(card);
        for (int i = 0; i < 7; i++) {
            TextView t = text(WEEK[lang][(weekStart + i) % 7], 13);
            t.setAlpha(0.6f);
            names.addView(t, new LinearLayout.LayoutParams(0, dp(32), 1));
        }

        String today = full(1, System.currentTimeMillis());
        String chosen = full(1, selected);
        LinearLayout week = null;
        for (int i = 0; i < (lead + days + 6) / 7 * 7; i++) {
            if (i % 7 == 0) week = row(card);
            int d = i - lead;
            boolean valid = d >= 0 && d < days;
            TextView t = text(valid ? num(d + 1) : "", 16);
            if (valid) {
                Calendar day = Calendar.getInstance();
                day.setTimeInMillis(first);
                day.add(Calendar.DATE, d);
                long time = day.getTimeInMillis();
                String key = full(1, time);
                if (key.equals(chosen)) {
                    t.setBackground(glass(COLORS[color], COLORS[color] & 0xBBFFFFFF, 16));
                    t.setTextColor(Color.WHITE);
                } else if (key.equals(today)) {
                    t.setBackground(glass(0x22FFFFFF, COLORS[color] & 0x55FFFFFF, 16));
                }
                t.setOnClickListener(v -> { selected = time; anim = 3; render(); });
                springy(t);
                if (anim == 3 && key.equals(chosen)) pop(t, 0, 0.6f);
                else if (anim != 0 && anim != 3) pop(t, 12L * i, 0.3f);
            }
            week.addView(t, new LinearLayout.LayoutParams(0, dp(46), 1));
        }
        add(page, card);

        LinearLayout info = box(LinearLayout.VERTICAL);
        info.setBackground(panel());
        info.setPadding(dp(12), dp(12), dp(12), dp(12));
        for (int s = 0; s < 3; s++) info.addView(text(T[lang][7 + s] + ":  " + full(s, selected), 16));
        add(page, info);
    }

    private void addSettings(LinearLayout page) {
        LinearLayout card = box(LinearLayout.VERTICAL);
        card.setBackground(panel());
        card.setPadding(dp(10), dp(12), dp(10), dp(14));

        LinearLayout mode = row(card);
        chip(mode, T[lang][2], dark, 0, () -> { dark = true; save(); });
        chip(mode, T[lang][3], !dark, 0, () -> { dark = false; save(); });

        card.addView(text(T[lang][4], 15));
        LinearLayout colors = row(card);
        for (int i = 0; i < COLORS.length; i++) {
            final int n = i;
            chip(colors, color == i ? "✓" : "", false, COLORS[i], () -> { color = n; save(); });
        }

        card.addView(text(T[lang][5], 15));
        LinearLayout languages = row(card);
        for (int i = 0; i < 3; i++) {
            final int n = i;
            chip(languages, LANGS[i], lang == i, 0, () -> { lang = n; save(); });
        }

        card.addView(text(T[lang][6], 15));
        LinearLayout systems = row(card);
        for (int i = 0; i < 3; i++) {
            final int n = i;
            chip(systems, T[lang][7 + i], cal == i, 0, () -> { cal = n; monthOffset = 0; save(); });
        }

        card.addView(text(T[lang][10], 15));
        LinearLayout adjust = row(card);
        for (int i = -2; i <= 2; i++) {
            final int n = i;
            chip(adjust, (i > 0 ? "+" : i < 0 ? "−" : "") + num(Math.abs(i)), hijri == i, 0,
                    () -> { hijri = n; save(); });
        }
        add(page, card);
    }

    private void move(int step) {
        monthOffset += step;
        anim = step;
        render();
    }

    private void springy(View view) {
        view.setOnTouchListener((v, e) -> {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                v.animate().scaleX(0.86f).scaleY(0.86f).setStartDelay(0).setDuration(90).start();
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                v.animate().scaleX(1f).scaleY(1f).setStartDelay(0).setDuration(300)
                        .setInterpolator(new OvershootInterpolator(4f)).start();
            }
            return false;
        });
    }

    private void pop(View v, long delay, float from) {
        v.setScaleX(from);
        v.setScaleY(from);
        v.setAlpha(0f);
        v.animate().scaleX(1f).scaleY(1f).alpha(1f).setStartDelay(delay).setDuration(380)
                .setInterpolator(new OvershootInterpolator(2.5f)).start();
    }

    /** Card that changes month on a horizontal swipe. */
    private LinearLayout swipeBox() {
        LinearLayout l = new LinearLayout(this) {
            float x, y;

            @Override
            public boolean onInterceptTouchEvent(MotionEvent e) {
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    x = e.getX();
                    y = e.getY();
                } else if (e.getActionMasked() == MotionEvent.ACTION_MOVE
                        && Math.abs(e.getX() - x) > dp(30)
                        && Math.abs(e.getX() - x) > Math.abs(e.getY() - y)) {
                    getParent().requestDisallowInterceptTouchEvent(true);
                    return true;
                }
                return false;
            }

            @Override
            public boolean onTouchEvent(MotionEvent e) {
                if (e.getActionMasked() == MotionEvent.ACTION_UP && Math.abs(e.getX() - x) > dp(60)) {
                    boolean toLeft = e.getX() < x;
                    move(toLeft == (lang == 1) ? 1 : -1);
                }
                return true;
            }
        };
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    /** Slowly floating light blobs behind the glass. */
    private class Aurora extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int tone;

        Aurora(int tone) {
            super(MainActivity.this);
            this.tone = tone;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            double t = SystemClock.uptimeMillis() / 3500.0;
            float w = getWidth(), h = getHeight();
            for (int i = 0; i < 4; i++) {
                float cx = w * (float) (0.5 + 0.42 * Math.sin(t * (0.6 + i * 0.17) + i * 2));
                float cy = h * (float) (0.5 + 0.42 * Math.cos(t * (0.4 + i * 0.13) + i));
                float r = w * (0.55f + 0.1f * (float) Math.sin(t + i));
                int c = i % 2 == 0 ? COLORS[color] : tone;
                paint.setShader(new RadialGradient(cx, cy, r,
                        (c & 0x00FFFFFF) | 0x77000000, c & 0x00FFFFFF, Shader.TileMode.CLAMP));
                canvas.drawCircle(cx, cy, r, paint);
            }
            postInvalidateDelayed(32);
        }
    }
}
