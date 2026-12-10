package com.enddream.atomiclyric;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Lrc {
    private static final Pattern TAG = Pattern.compile("\\[(\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,3}))?]");

    public static final class Word {
        public final String text;
        public final long start;
        public final long end;
        public final int startChar;
        public final int endChar;

        public Word(String text, long start, long end) {
            this(text, start, end, -1, -1);
        }

        Word(String text, long start, long end, int startChar, int endChar) {
            this.text = text == null ? "" : text;
            this.start = start;
            this.end = end;
            this.startChar = startChar;
            this.endChar = endChar;
        }
    }

    public static final class Line {
        public final long time;
        public final String text;
        public final String trans;
        public final Word[] words;

        Line(long time, String text, String trans) {
            this(time, text, trans, null);
        }

        Line(long time, String text, String trans, Word[] words) {
            this.time = time;
            this.text = text == null ? "" : text;
            this.trans = trans;
            this.words = offsetWords(this.text, words);
        }
    }

    public final String rawLrc;
    public final String rawTrans;
    public final Line[] lines;

    private Lrc(String rawLrc, String rawTrans, Line[] lines) {
        this.rawLrc = rawLrc;
        this.rawTrans = rawTrans;
        this.lines = lines;
    }

    public static Lrc parse(String lrc, String trans) {
        if (lrc == null || lrc.isEmpty()) {
            return null;
        }
        Map<Long, String> main = parseMap(lrc);
        Map<Long, String> tr = trans == null ? new TreeMap<>() : parseMap(trans);
        if (main.isEmpty()) {
            return null;
        }
        List<Line> out = new ArrayList<>();
        for (Map.Entry<Long, String> e : main.entrySet()) {
            out.add(new Line(e.getKey(), e.getValue(), tr.get(e.getKey())));
        }
        return new Lrc(lrc, trans, out.toArray(new Line[0]));
    }

    public static Lrc fromLines(long[] times, String[] texts, String[] trans) {
        return fromLines(times, texts, trans, null);
    }

    public static Lrc fromLines(long[] times, String[] texts, String[] trans, Word[][] words) {
        if (times == null || texts == null || times.length == 0) {
            return null;
        }
        int n = Math.min(times.length, texts.length);
        Line[] lines = new Line[n];
        for (int i = 0; i < n; i++) {
            String t = trans != null && i < trans.length ? trans[i] : null;
            Word[] ws = words != null && i < words.length ? words[i] : null;
            lines[i] = new Line(times[i], texts[i] == null ? "" : texts[i], t, ws);
        }
        return new Lrc("", null, lines);
    }

    private static Word[] offsetWords(String text, Word[] raw) {
        if (raw == null || raw.length == 0 || text == null || text.isEmpty()) {
            return null;
        }
        List<Word> out = new ArrayList<>();
        int total = 0;
        for (Word w : raw) {
            if (w != null) {
                total += Math.max(1, w.text.length());
            }
        }
        if (total <= 0) {
            return null;
        }
        int cursor = 0;
        int consumed = 0;
        int len = text.length();
        for (Word w : raw) {
            if (w == null) {
                continue;
            }
            String wt = w.text;
            int idx = wt.isEmpty() ? -1 : text.indexOf(wt, cursor);
            int start;
            int end;
            if (idx >= 0) {
                start = idx;
                end = Math.min(len, idx + wt.length());
            } else {
                // 歌词源给的词文本可能和行文本不完全一致（空格/译文/大小写），
                // 按词长比例给一个保守的字范围，逐字染色仍能连续推进。
                start = Math.max(cursor, (int) ((long) len * consumed / total));
                int wl = Math.max(1, wt.length());
                end = Math.min(len, start + Math.max(1, (int) ((long) len * wl / total)));
                if (end <= start) {
                    end = Math.min(len, start + 1);
                }
            }
            if (start >= len || end <= start) {
                consumed += Math.max(1, wt.length());
                continue;
            }
            out.add(new Word(wt, w.start, w.end, start, end));
            cursor = end;
            consumed += Math.max(1, wt.length());
        }
        if (out.isEmpty()) {
            return null;
        }
        return out.toArray(new Word[0]);
    }

    private static Map<Long, String> parseMap(String text) {
        Map<Long, String> map = new TreeMap<>();
        for (String line : text.split("\\r?\\n")) {
            Matcher m = TAG.matcher(line);
            List<Long> times = new ArrayList<>();
            int end = 0;
            while (m.find()) {
                long min = Long.parseLong(m.group(1));
                long sec = Long.parseLong(m.group(2));
                long ms = 0;
                if (m.group(3) != null) {
                    String f = m.group(3);
                    ms = Long.parseLong(f.length() == 1 ? f + "00" : f.length() == 2 ? f + "0" : f);
                }
                times.add(min * 60000L + sec * 1000L + ms);
                end = m.end();
            }
            if (times.isEmpty()) {
                continue;
            }
            String body = line.substring(end).trim();
            for (Long t : times) {
                map.put(t, body);
            }
        }
        return map;
    }

    public int indexAt(long positionMs) {
        if (lines.length == 0) {
            return -1;
        }
        int lo = 0;
        int hi = lines.length - 1;
        int found = 0;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            if (lines[mid].time <= positionMs) {
                found = mid;
                lo = mid + 1;
            } else {
                hi = mid - 1;
            }
        }
        return found;
    }

    public Line at(long positionMs) {
        if (lines.length == 0) {
            return null;
        }
        int lo = 0;
        int hi = lines.length - 1;
        int found = 0;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            if (lines[mid].time <= positionMs) {
                found = mid;
                lo = mid + 1;
            } else {
                hi = mid - 1;
            }
        }
        return lines[found];
    }
}
