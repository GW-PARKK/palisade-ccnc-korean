package dev.ccnc.navi;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

import dev.ccnc.common.Fonts;
import dev.ccnc.common.Palette;

/**
 * ccNC's on-screen keyboard for the navigation search. The unit's own IME (PinyinIME / DioInputMethodService) and the
 * map's built-in keyboard are both stock-styled, so the search draws its own: Korean (two-set, shown first), letters,
 * digits, a symbol layer, space, Delete (hold: clear) and Search. Keys are ccNC cards in design pixels; the board fills whatever space it gets.
 */
final class Keyboard extends Board {
    interface Listener {
        void onText(String s);
        /** 한글 낱자 하나. 조합은 받는 쪽에서 한다({@link Hangul}). */
        void onJamo(char j);
        void onDelete(boolean all);
        void onSearch();
    }

    /** 두벌식. SHIFT 칸은 쌍자음 키다. */
    private static final String SHIFT = "shift";
    private static final String[][] KOREAN = {
            {"1", "2", "3", "4", "5", "6", "7", "8", "9", "0"},
            {"ㅂ", "ㅈ", "ㄷ", "ㄱ", "ㅅ", "ㅛ", "ㅕ", "ㅑ", "ㅐ", "ㅔ"},
            {"ㅁ", "ㄴ", "ㅇ", "ㄹ", "ㅎ", "ㅗ", "ㅓ", "ㅏ", "ㅣ", "-"},
            {SHIFT, "ㅋ", "ㅌ", "ㅊ", "ㅍ", "ㅠ", "ㅜ", "ㅡ", ",", "."}};
    private static final String PLAIN = "ㅂㅈㄷㄱㅅㅐㅔ", SHIFTED = "ㅃㅉㄸㄲㅆㅒㅖ";
    private static final String[][] LETTERS = {
            {"1", "2", "3", "4", "5", "6", "7", "8", "9", "0"},
            {"Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"},
            {"A", "S", "D", "F", "G", "H", "J", "K", "L", "'"},
            {"Z", "X", "C", "V", "B", "N", "M", ",", ".", "-"}};
    private static final String[][] SYMBOLS = {
            {"1", "2", "3", "4", "5", "6", "7", "8", "9", "0"},
            {"#", "&", "/", "(", ")", ":", ";", "@", "\"", "+"},
            {"°", "N", "S", "E", "W", "!", "?", "*", "_", "'"},
            {"$", "%", "=", "<", ">", "[", "]", ",", ".", "-"}};

    private final Listener listener;
    private boolean korean = true, shift, symbols;

    Keyboard(Context c, Listener l) {
        super(c);
        listener = l;
    }

    @Override protected void paint(Canvas c) {
        float w = W(), h = H(), gap = 10f;
        int rows = 5;
        float kh = (h - gap * (rows - 1)) / rows, kw = (w - gap * 9) / 10f;
        String[][] keys = symbols ? SYMBOLS : korean ? KOREAN : LETTERS;
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 10; col++) {
                float l = col * (kw + gap), t = row * (kh + gap);
                if (keys[row][col] == SHIFT) { shiftKey(c, l, t, kw, kh); continue; }
                int up = shift && !symbols ? PLAIN.indexOf(keys[row][col]) : -1;
                final String s = up >= 0 ? SHIFTED.substring(up, up + 1) : keys[row][col];
                if (s.charAt(0) >= 'ㄱ' && s.charAt(0) <= 'ㅣ') {
                    key(c, l, t, kw, kh, s, 34, Palette.CARD, new Runnable() { @Override public void run() {
                        shift = false;   // 한 글자에만 쓴다
                        invalidate();
                        listener.onJamo(s.charAt(0));
                    } }, null);
                    continue;
                }
                key(c, l, t, kw, kh, s, 34, Palette.CARD, new Runnable() { @Override public void run() { listener.onText(s); } }, null);
            }
        }
        // Bottom row: 한/영 | symbols | space | delete | search, as on any keyboard (not mirrored for right-hand drive).
        float t = 4 * (kh + gap);
        float symW = kw * 1.5f + gap * 0.5f, delW = kw * 1.5f + gap * 0.5f, goW = kw * 2.5f + gap * 1.5f;
        float langW = symW, spaceW = w - langW - symW - delW - goW - gap * 4;
        float x = 0;
        key(c, x, t, langW, kh, "한/영", 28, Palette.CARD_HIGHLIGHT,
                new Runnable() { @Override public void run() { korean = !korean; shift = symbols = false; invalidate(); } }, null);
        x += langW + gap;
        key(c, x, t, symW, kh, symbols ? korean ? "가나다" : "ABC" : "#+=", 28, Palette.CARD_HIGHLIGHT,
                new Runnable() { @Override public void run() { symbols = !symbols; shift = false; invalidate(); } }, null);
        x += symW + gap;
        key(c, x, t, spaceW, kh, "Space", 28, Palette.CARD, new Runnable() { @Override public void run() { listener.onText(" "); } }, null);
        x += spaceW + gap;
        key(c, x, t, delW, kh, "Delete", 28, Palette.CARD_HIGHLIGHT,
                new Runnable() { @Override public void run() { listener.onDelete(false); } },
                new Runnable() { @Override public void run() { listener.onDelete(true); } });
        x += delW + gap;
        int i = box(x, t, goW, kh, new Runnable() { @Override public void run() { listener.onSearch(); } }, null);
        card(c, x, t, goW, kh, 16, isDown(i), Palette.alpha(Palette.ACCENT, 0xCC));
        txtMid(c, "Search", x + goW / 2f, t + kh / 2f, 30, Palette.LIGHT ? Palette.TEXT : dev.ccnc.common.Tint.onAccent(), Fonts.SEMIBOLD, Paint.Align.CENTER, goW - 16);
    }

    /** 쌍자음 키: 화살표를 그린다(글꼴에 없을 수 있다). 켜져 있으면 강조색. */
    private void shiftKey(Canvas c, float l, float t, float w, float h) {
        int i = box(l, t, w, h, new Runnable() { @Override public void run() { shift = !shift; invalidate(); } }, null);
        card(c, l, t, w, h, 16, isDown(i), shift ? Palette.alpha(Palette.ACCENT, 0x66) : Palette.CARD_HIGHLIGHT);
        float x = l + w / 2f, y = t + h / 2f;
        Path p = new Path();
        p.moveTo(X(x), X(y - 17));
        p.lineTo(X(x + 18), X(y + 2));
        p.lineTo(X(x + 8), X(y + 2));
        p.lineTo(X(x + 8), X(y + 16));
        p.lineTo(X(x - 8), X(y + 16));
        p.lineTo(X(x - 8), X(y + 2));
        p.lineTo(X(x - 18), X(y + 2));
        p.close();
        fill.setColor(Palette.TEXT);
        c.drawPath(p, fill);
    }

    private void key(Canvas c, float l, float t, float w, float h, String label, float size, int color, Runnable tap, Runnable hold) {
        int i = box(l, t, w, h, tap, hold);
        card(c, l, t, w, h, 16, isDown(i), color);
        txtMid(c, label, l + w / 2f, t + h / 2f, size, Palette.TEXT, Fonts.SEMIBOLD, Paint.Align.CENTER, w - 8);
    }
}
