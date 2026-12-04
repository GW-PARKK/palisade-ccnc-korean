package dev.ccnc.navi;

/**
 * 두벌식 한글 조합. 글자는 늘 끝에만 붙으므로 조합 중인 글자는 항상 마지막 글자다.
 * 안드로이드 기능을 쓰지 않아 PC에서 시험할 수 있다.
 */
final class Hangul {
    private Hangul() {}

    private static final String LEAD = "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ", VOWEL = "ㅏㅐㅑㅒㅓㅔㅕㅖㅗㅘㅙㅚㅛㅜㅝㅞㅟㅠㅡㅢㅣ",
            TAIL = " ㄱㄲㄳㄴㄵㄶㄷㄹㄺㄻㄼㄽㄾㄿㅀㅁㅂㅄㅅㅆㅇㅈㅊㅋㅌㅍㅎ";   // 첫 칸은 받침 없음
    /** 두 낱자와 그것을 합친 낱자. */
    private static final String[] PAIRS = {"ㅗㅏㅘ", "ㅗㅐㅙ", "ㅗㅣㅚ", "ㅜㅓㅝ", "ㅜㅔㅞ", "ㅜㅣㅟ", "ㅡㅣㅢ",
            "ㄱㅅㄳ", "ㄴㅈㄵ", "ㄴㅎㄶ", "ㄹㄱㄺ", "ㄹㅁㄻ", "ㄹㅂㄼ", "ㄹㅅㄽ", "ㄹㅌㄾ", "ㄹㅍㄿ", "ㄹㅎㅀ", "ㅂㅅㅄ"};

    /** 글 q 끝에 낱자 j를 친다. composing: 마지막 글자가 아직 조합 중이다. */
    static String add(String q, char j, boolean composing) {
        if (!composing || q.isEmpty()) return q + j;
        char last = q.charAt(q.length() - 1);
        String head = q.substring(0, q.length() - 1);
        boolean vowel = VOWEL.indexOf(j) >= 0;
        if (last >= 0xAC00 && last <= 0xD7A3) {
            int n = last - 0xAC00, l = n / 588, v = n % 588 / 28, t = n % 28;
            if (!vowel) {
                char tail = t == 0 ? j : join(TAIL.charAt(t), j);
                return tail != 0 && TAIL.indexOf(tail) > 0 ? head + block(l, v, TAIL.indexOf(tail)) : q + j;
            }
            if (t == 0) {
                char both = join(VOWEL.charAt(v), j);
                return both != 0 ? head + block(l, VOWEL.indexOf(both), 0) : q + j;
            }
            // 받침 뒤의 모음: 받침(겹받침이면 뒤의 것만)이 다음 글자의 첫소리가 된다.
            String two = split(TAIL.charAt(t));
            int stay = two == null ? 0 : TAIL.indexOf(two.charAt(0));
            char move = two == null ? TAIL.charAt(t) : two.charAt(1);
            return head + block(l, v, stay) + block(LEAD.indexOf(move), VOWEL.indexOf(j), 0);
        }
        if (vowel && LEAD.indexOf(last) >= 0) return head + block(LEAD.indexOf(last), VOWEL.indexOf(j), 0);
        if (vowel && VOWEL.indexOf(last) >= 0 && join(last, j) != 0) return head + join(last, j);
        return q + j;
    }

    /** 하나 지운다. 조합 중인 글자는 낱자 하나씩, 나머지는 한 글자씩. 길이가 줄었으면 조합이 끝난 것이다. */
    static String delete(String q, boolean composing) {
        if (q.isEmpty()) return q;
        char last = q.charAt(q.length() - 1);
        String head = q.substring(0, q.length() - 1);
        if (!composing) return head;
        if (last >= 0xAC00 && last <= 0xD7A3) {
            int n = last - 0xAC00, l = n / 588, v = n % 588 / 28, t = n % 28;
            if (t > 0) {
                String two = split(TAIL.charAt(t));
                return head + block(l, v, two == null ? 0 : TAIL.indexOf(two.charAt(0)));
            }
            String two = split(VOWEL.charAt(v));
            return head + (two == null ? LEAD.charAt(l) : block(l, VOWEL.indexOf(two.charAt(0)), 0));
        }
        String two = split(last);
        return two == null ? head : head + two.charAt(0);
    }

    private static char block(int l, int v, int t) { return (char) (0xAC00 + l * 588 + v * 28 + t); }

    private static char join(char a, char b) {
        for (String p : PAIRS) if (p.charAt(0) == a && p.charAt(1) == b) return p.charAt(2);
        return 0;
    }

    private static String split(char c) {
        for (String p : PAIRS) if (p.charAt(2) == c) return p;
        return null;
    }
}
