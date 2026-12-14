package com.enddream.atomiclyric;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.Layout;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.graphics.Rect;
import android.view.DisplayCutout;
import android.view.Gravity;
import android.view.WindowInsets;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

import io.github.libxposed.api.XposedModule;

public final class IslandProcessHooks {
    private static final int KARAOKE_COLOR = 0xFFFF8A3D;
    private static final String WALKMAN = "BUSINESS_WALKMAN";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Map<ViewGroup, Slot> LEFT = new WeakHashMap<>();
    private static final Map<ViewGroup, Slot> RIGHT = new WeakHashMap<>();
    private static final Map<View, Float> HIDDEN = new WeakHashMap<>();
    /** 两栏统一的系统字体基准：右栏的厂商标题文字能稳定拿到系统字体，左栏取不到时用它。 */
    private static Typeface systemTf;
    /** 基准字体版本：变化后让所有槽位的样式签名失效，下一轮重新 setTypeface。 */
    private static int fontGen;

    private static boolean installed;
    private static volatile XposedModule MODULE;
    private static volatile MediaController controller;
    private static volatile long lastPosLog;
    private static volatile long lrcStamp = -1L;
    private static volatile boolean refreshing;
    private static volatile long lastDiag;
    private static volatile long lastDiagPos = -1L;
    private static volatile int frozenTicks;
    private static volatile Context APP;

    private static final boolean NATIVE = false;

    /** 上次检测到的挖孔位置（屏幕坐标）与直径。窗口重新挂载后 Insets 可能短暂为空，用旧值兜底。 */
    private static int holeL;
    private static int holeR;
    private static int holeCut;
    /** 每个「岛宽 + 偏移设置」下锚定过的左/右边距（px），避免每帧被动画中间态带跑。 */
    private static final Map<Long, Integer> ANCHOR_L = new HashMap<>();
    private static final Map<Long, Integer> ANCHOR_R = new HashMap<>();

    private static long anchorKey(int gw, int li, int ri, int ot) {
        return ((long) gw << 20) | ((long) (li & 0xFF) << 12)
                | ((long) (ri & 0xFF) << 4) | (ot & 0xF);
    }
    private static final ThreadLocal<Boolean> BUSY = new ThreadLocal<>();

    private static final class Slot {
        final LinearLayout box;
        final TextView top;
        final TextView bottom;
        int width;
        /** 挖孔信息连续取不到的次数；超过几次后再按 2 秒缓存，避免每 300ms 反射。 */
        int geoMiss;
        int logW = -1;
        int logLm = -1;
        /** 上次写 LAYOUT 诊断的时间（elapsedRealtime），用于定期补一条快照。 */
        long logAt;
        /** 刚重新挂到窗口上的那几帧，宿主还没量好兄弟视图；等一次布局完成再显示。 */
        boolean awaitLayout;
        long attachAt;
        String lastTop = "";
        String lastBottom = "";
        int karaokeN = -1;
        int karaokeLine = -1;
        int topSig = Integer.MIN_VALUE;
        int botSig = Integer.MIN_VALUE;
        int fitTopW = -1;
        int fitBotW = -1;
        int fitTopSig = Integer.MIN_VALUE;
        int fitBotSig = Integer.MIN_VALUE;
        long animTopAt;
        long animBotAt;
        long keyAt;
        boolean keyHit;
        long karaokeAt;
        boolean firstApply = true;
        String pendingTop = "";
        String pendingBottom = "";
        boolean pendingScrollTop;
        int scrollTarget = -1;
        Typeface vendorTf;
        boolean tfCaptured;
        int tfWeight = Integer.MIN_VALUE;
        boolean tfItalic;
        Typeface tfBase;
        Typeface tf;
        int geoGw = -1;
        int geoLi = -1;
        int geoOt = -1;
        int geoRi = -1;
        int geoLm;
        int geoRm;
        int geoPending = -1;
        int geoStable;
        long geoAt;
        int hideChildCount = -1;
        long hideAt;
        final int[] loc = new int[2];

        Slot(LinearLayout box, TextView top, TextView bottom) {
            this.box = box;
            this.top = top;
            this.bottom = bottom;
        }
    }

    private IslandProcessHooks() {
    }

    static synchronized void install(XposedModule m, ClassLoader cl) {
        if (installed) {
            return;
        }
        installed = true;
        MODULE = m;
        Logx.i("installing island process hooks");
        hookMedia(m, cl);
        hookWidth(m, cl);
        hookTemplate(m, cl, "com.vivo.island.template.AtomMainIslandLeftTemplate", true);
        hookTemplate(m, cl, "com.vivo.island.template.AtomMainIslandRightTemplate", false);
        hookAttachTemplates(m, cl);
        SuperLyricSource.install();
        MAIN.postDelayed(IslandProcessHooks::tick, 300);
        MAIN.postDelayed(IslandProcessHooks::karaokeTick, 100);
    }

    private static void hookMedia(XposedModule m, ClassLoader cl) {
        try {
            Class<?> mc = Class.forName("android.media.session.MediaController", false, cl);
            Method getMetadata = mc.getDeclaredMethod("getMetadata");
            m.hook(getMetadata).intercept(chain -> {
                if (BUSY.get() != null) {
                    return chain.proceed();
                }
                BUSY.set(Boolean.TRUE);
                try {
                    Object r = chain.proceed();
                    Object self = chain.getThisObject();
                    if (self instanceof MediaController) {
                        consider((MediaController) self);
                        if (self != controller) {
                            return r;
                        }
                    }
                    if (r instanceof MediaMetadata) {
                        onMetadata((MediaMetadata) r);
                    }
                    return r;
                } catch (Throwable t) {
                    Logx.e("island metadata", t);
                    return chain.proceed();
                } finally {
                    BUSY.remove();
                }
            });
            Method getState = mc.getDeclaredMethod("getPlaybackState");
            m.hook(getState).intercept(chain -> {
                if (BUSY.get() != null) {
                    return chain.proceed();
                }
                BUSY.set(Boolean.TRUE);
                try {
                    Object r = chain.proceed();
                    Object self = chain.getThisObject();
                    if (self instanceof MediaController) {
                        consider((MediaController) self);
                    }
                    if (self == controller && r instanceof PlaybackState) {
                        NowPlaying.state((PlaybackState) r);
                    }
                    return r;
                } catch (Throwable t) {
                    Logx.e("island state", t);
                    return chain.proceed();
                } finally {
                    BUSY.remove();
                }
            });
            Logx.i("island media hooks ok");
        } catch (Throwable t) {
            Logx.e("island media hooks failed", t);
        }
    }

    private static String titleOf(MediaController m) {
        try {
            MediaMetadata md = m.getMetadata();
            if (md == null) return "";
            CharSequence cs = md.getText(MediaMetadata.METADATA_KEY_TITLE);
            return cs == null ? "" : cs.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    private static void consider(MediaController m) {
        if (m == controller) {
            return;
        }
        String pkg = "";
        try {
            pkg = m.getPackageName();
        } catch (Throwable ignored) {
        }
        if (!Config.isMusicPackage(pkg)) {
            return;
        }
        if (controller == null) {
            int s0 = stateOf(m);
            if (s0 == PlaybackState.STATE_PLAYING
                    || (s0 == PlaybackState.STATE_PAUSED && !titleOf(m).isEmpty())) {
                adopt(m);
            }
            return;
        }
        String old = "";
        try {
            old = controller.getPackageName();
        } catch (Throwable ignored) {
        }
        if (pkg.equals(old)) {
            return;
        }
        int ns = stateOf(m);
        int os = stateOf(controller);
        if (ns == PlaybackState.STATE_PLAYING
                || (ns == PlaybackState.STATE_PAUSED && os != PlaybackState.STATE_PLAYING && !titleOf(m).isEmpty())) {
            Dump.line("switch ctl " + old + " -> " + pkg + " ns=" + ns + " os=" + os);
            adopt(m);
        }
    }

    private static int stateOf(MediaController c) {
        try {
            PlaybackState p = c.getPlaybackState();
            return p == null ? PlaybackState.STATE_NONE : p.getState();
        } catch (Throwable t) {
            return PlaybackState.STATE_NONE;
        }
    }

    private static void adopt(MediaController c) {
        if (c == controller) {
            return;
        }
        controller = c;
        try {
            Logx.i("controller " + c.getPackageName());
        } catch (Throwable ignored) {
        }
        try {
            c.registerCallback(new MediaController.Callback() {
                @Override
                public void onMetadataChanged(MediaMetadata md) {
                    onMetadata(md);
                }

                @Override
                public void onPlaybackStateChanged(PlaybackState ps) {
                    NowPlaying.state(ps);
                }

                @Override
                public void onSessionDestroyed() {
                    controller = null;
                }
            }, MAIN);
        } catch (Throwable t) {
            Logx.e("island callback failed", t);
        }
    }

    private static void onMetadata(MediaMetadata md) {
        if (md == null) {
            return;
        }
        NowPlaying.metadata(md, controller == null ? null : controller.getPackageName());
    }

    private static void hookWidth(XposedModule m, ClassLoader cl) {
        try {
            Class<?> ccv = Class.forName("com.vivo.island.view.CapsuleContentView", false, cl);
            Method sm = ccv.getDeclaredMethod("setMaxSize", int.class, int.class);
            m.hook(sm).intercept(chain -> {
                int px = widthPx();
                if (px <= 0) {
                    return chain.proceed();
                }
                Object[] a = chain.getArgs().toArray();
                int w = ((Integer) a[1]).intValue();
                if (w > 0 && w != Integer.MAX_VALUE && w < px) {
                    a[1] = px;
                }
                return chain.proceed(a);
            });
            Logx.i("width hook ok");
        } catch (Throwable t) {
            Logx.w("width hook absent " + t);
        }
    }

    private static void hookTemplate(XposedModule m, ClassLoader cl, String cls, boolean left) {
        boolean inflate = false;
        try {
            Class<?> tpl = Class.forName(cls, false, cl);
            Method fi = tpl.getDeclaredMethod("onFinishInflate");
            m.hook(fi).intercept(chain -> {
                Object r = chain.proceed();
                tryInject(chain.getThisObject(), left);
                requestRefresh();
                return r;
            });
            inflate = true;
        } catch (Throwable t) {
            Logx.w("inflate hook absent " + cls + " " + t);
        }
        boolean update = false;
        try {
            Class<?> tpl = Class.forName(cls, false, cl);
            Class<?> bean = Class.forName("com.vivo.island.data.AtomIslandsBean", false, cl);
            Method uv = tpl.getDeclaredMethod("updateView", bean);
            m.hook(uv).intercept(chain -> {
                Object r = chain.proceed();
                tryInject(chain.getThisObject(), left);
                requestRefresh();
                return r;
            });
            update = true;
        } catch (Throwable t) {
            Logx.w("updateView hook absent " + cls + " " + t);
        }
        Dump.line("tpl hook " + (left ? "L" : "R") + " inflate=" + inflate + " update=" + update);
        Logx.i("template hook " + (left ? "left" : "right")
                + " inflate=" + inflate + " update=" + update);
    }

    private static void hookAttachTemplates(XposedModule m, ClassLoader cl) {
        try {
            Class<?> v = Class.forName("android.view.View", false, cl);
            Method attach = v.getDeclaredMethod("onAttachedToWindow");
            m.hook(attach).intercept(chain -> {
                Object r = chain.proceed();
                try {
                    Object self = chain.getThisObject();
                    if (self instanceof ViewGroup) {
                        String n = self.getClass().getName();
                        if (n.startsWith("com.vivo.island.template.AtomMainIsland")) {
                            tryInject(self, n.contains("Left"));
                            requestRefresh();
                        }
                    }
                } catch (Throwable ignored) {
                }
                return r;
            });
            Logx.i("attach template hook ok");
        } catch (Throwable t) {
            Logx.w("attach template hook absent " + t);
        }
    }

    private static void tryInject(Object self, boolean left) {
        try {
            if (self instanceof ViewGroup) {
                invalidateKey((ViewGroup) self);
                inject((ViewGroup) self, left);
            }
        } catch (Throwable t) {
            Dump.line("inject fail " + self.getClass().getSimpleName() + " " + t);
            Logx.e("inject failed", t);
        }
    }

    private static void inject(ViewGroup g, boolean left) {
        Map<ViewGroup, Slot> map = left ? LEFT : RIGHT;
        if (map.containsKey(g)) {
            return;
        }
        if (NATIVE) {
            Context c0 = g.getContext();
            if (c0 != null) {
                APP = c0.getApplicationContext() == null ? c0 : c0.getApplicationContext();
                MetaBus.register(APP);
                Dump.init(APP);
            }
            map.put(g, new Slot(null, null, null));
            Logx.i("native bind " + g.getClass().getSimpleName() + (left ? " left" : " right"));
            return;
        }
        Context ctx = g.getContext();
        if (ctx != null) {
            APP = ctx.getApplicationContext() == null ? ctx : ctx.getApplicationContext();
            MetaBus.register(APP);
            Dump.init(APP);
        }
        if (ctx == null || !(g instanceof LinearLayout)) {
            Dump.line("inject skip " + g.getClass().getSimpleName() + " ctx=" + (ctx != null)
                    + " ll=" + (g instanceof LinearLayout));
            return;
        }
        try {
            LinearLayout box = new LinearLayout(ctx);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setGravity(Gravity.CENTER_VERTICAL);
            box.setClipChildren(false);
            box.setClipToPadding(false);
            box.setVisibility(View.GONE);
            TextView top = makeText(ctx);
            TextView bottom = makeText(ctx);
            box.addView(top, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.topMargin = dp(ctx, 1);
            box.addView(bottom, blp);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT);
            rlp.gravity = Gravity.CENTER_VERTICAL;
            rlp.leftMargin = dp(ctx, 4);
            rlp.rightMargin = dp(ctx, 6);
            g.addView(box, rlp);
            map.put(g, new Slot(box, top, bottom));
            Dump.line("inject ok " + (left ? "L" : "R") + " " + g.getClass().getSimpleName()
                    + " kids=" + g.getChildCount());
            Logx.i("inject text into " + g.getClass().getSimpleName() + (left ? " left" : " right"));
        } catch (Throwable t) {
            Logx.e("inject text", t);
        }
    }

    private static TextView makeText(Context ctx) {
        TextView tv = new TextView(ctx);
        tv.setTextColor(0xFFFFFFFF);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, Config.fontDp());
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tv.setIncludeFontPadding(false);
        tv.setSingleLine(true);
        tv.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        tv.setVisibility(View.GONE);
        return tv;
    }

    private static void fitFixed(TextView tv, int avail) {
        if (avail <= 0) {
            return;
        }
        CharSequence cs = tv.getText();
        if (cs == null || cs.length() == 0) {
            return;
        }
        if (tv.getEllipsize() != TextUtils.TruncateAt.END) {
            tv.setEllipsize(TextUtils.TruncateAt.END);
        }
        if (tv.isSelected()) {
            tv.setSelected(false);
        }
        tv.setHorizontallyScrolling(false);
        if (tv.getScrollX() != 0) {
            tv.scrollTo(0, 0);
        }
        float density = tv.getResources().getDisplayMetrics().density;
        float base = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, Config.fontDp(),
                tv.getResources().getDisplayMetrics());
        float cur = tv.getTextSize();
        if (cur < base - 0.5f) {
            cur = base;
        }
        float min = base * 0.78f;
        // 先在 Paint 上试算，只在结果变化时改一次 TextView，避免每句都触发多次 requestLayout。
        Paint paint = tv.getPaint();
        paint.setTextSize(cur);
        if (paint.measureText(cs.toString()) <= avail) {
            if (Math.abs(tv.getTextSize() - cur) > 0.5f) {
                tv.setTextSize(TypedValue.COMPLEX_UNIT_PX, cur);
            }
            return;
        }
        float best = cur;
        while (best > min) {
            best = Math.max(min, best - density * 0.5f);
            paint.setTextSize(best);
            if (paint.measureText(cs.toString()) <= avail) {
                break;
            }
        }
        if (Math.abs(tv.getTextSize() - best) > 0.5f) {
            tv.setTextSize(TypedValue.COMPLEX_UNIT_PX, best);
        }
    }

    private static void fitText(TextView tv, int avail) {
        if (tv.getWidth() > 0) {
            avail = tv.getWidth();
        }
        if (avail <= 0) {
            return;
        }
        CharSequence cs = tv.getText();
        if (cs == null || cs.length() == 0) {
            return;
        }
        float density = tv.getResources().getDisplayMetrics().density;
        float min = 6f * density;
        float size = tv.getTextSize();
        Paint paint = tv.getPaint();
        paint.setTextSize(size);
        if (paint.measureText(cs.toString()) <= avail) {
            return;
        }
        while (size > min) {
            size = Math.max(min, size - density * 0.5f);
            paint.setTextSize(size);
            if (paint.measureText(cs.toString()) <= avail) {
                break;
            }
        }
        if (Math.abs(tv.getTextSize() - size) > 0.5f) {
            tv.setTextSize(TypedValue.COMPLEX_UNIT_PX, size);
        }
    }

    private static final java.util.regex.Pattern LOOSE = java.util.regex.Pattern.compile(
            "[\\s()（）\\[\\]【】·・,，.。!！?？~～]");

    /** 字体缓存放在 Slot 里：左右栏取到的系统字体可能不同，避免两槽交替重建并反复 setTypeface。 */
    private static Typeface typeface(Slot s, Typeface base) {
        int w = Config.weight();
        boolean it = Config.italic();
        Typeface t = s.tf;
        if (t != null && s.tfWeight == w && s.tfItalic == it && s.tfBase == base) {
            return t;
        }
        if (base != null) {
            // 跟随系统字体：尽量在系统/岛自身字体上套字重与斜体；
            // 自定义字体常常没有独立粗体/斜体字面，styleText 里再用 Paint 合成兜底。
            int style = it ? Typeface.ITALIC : Typeface.NORMAL;
            if (w >= 2) {
                style |= Typeface.BOLD;
            }
            t = style == Typeface.NORMAL ? base : Typeface.create(base, style);
            if (t == null) {
                t = base;
            }
        } else {
            String family = w == 2 ? "sans-serif-black" : w == 1 ? "sans-serif-medium" : "sans-serif";
            t = Typeface.create(family, it ? Typeface.ITALIC : Typeface.NORMAL);
        }
        if (s.tfBase != base) {
            Dump.line("tf base sys=" + Config.sysFont() + " base=" + base + " t=" + t);
        }
        s.tfWeight = w;
        s.tfItalic = it;
        s.tfBase = base;
        s.tf = t;
        return t;
    }

    private static Typeface fontBaseOf(Slot s) {
        if (!Config.sysFont()) {
            return null;
        }
        if (systemTf != null) {
            return systemTf;
        }
        return s.vendorTf != null ? s.vendorTf : Typeface.DEFAULT;
    }

    private static int styleSig(float sizeDp, boolean marquee) {
        int sig = Math.round(sizeDp * 4f) & 0xFF;
        sig |= (Config.weight() & 3) << 8;
        if (Config.italic()) {
            sig |= 1 << 10;
        }
        if (Config.color() != 0) {
            sig |= 1 << 11;
        }
        if (marquee) {
            sig |= 1 << 12;
        }
        if (marquee && Config.fadeEdge()) {
            sig |= 1 << 15;
        }
        if (marquee && Config.karaoke()) {
            sig |= 1 << 14;
        }
        if (Config.sysFont()) {
            sig |= 1 << 13;
        }
        sig ^= (Config.fadeLen() & 0x1F) << 26;
        sig ^= (fontGen & 0xFFFF) << 16;
        return sig;
    }

    private static void styleText(TextView tv, float sizeDp, boolean marquee, Slot s, Typeface base) {
        Typeface tf = typeface(s, base);
        if (tv.getTypeface() != tf) {
            tv.setTypeface(tf);
        }
        int color = Config.color() == 1 ? 0xFFD0D0D0 : 0xFFFFFFFF;
        if (tv.getCurrentTextColor() != color) {
            tv.setTextColor(color);
        }
        float px = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, sizeDp,
                tv.getResources().getDisplayMetrics());
        if (Math.abs(tv.getTextSize() - px) > 0.5f) {
            tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, sizeDp);
        }
        Paint paint = tv.getPaint();
        boolean changed = false;
        // 自定义系统字体没有粗体/斜体字面时，用合成样式保证开关仍然看得见变化。
        int weight = Config.weight();
        boolean custom = base != null;
        boolean fakeBold = custom && weight >= 1;
        Paint.Style wantStyle = custom && weight >= 2 ? Paint.Style.FILL_AND_STROKE : Paint.Style.FILL;
        float wantStroke = custom && weight >= 2 ? 0.8f : 0f;
        if (paint.isFakeBoldText() != fakeBold) {
            paint.setFakeBoldText(fakeBold);
            changed = true;
        }
        if (paint.getStyle() != wantStyle) {
            paint.setStyle(wantStyle);
            changed = true;
        }
        if (Math.abs(paint.getStrokeWidth() - wantStroke) > 0.01f) {
            paint.setStrokeWidth(wantStroke);
            changed = true;
        }
        float skew = 0f;
        if (Config.italic() && (tf.getStyle() & Typeface.ITALIC) == 0) {
            skew = -0.25f;
        }
        if (Math.abs(paint.getTextSkewX() - skew) > 0.001f) {
            paint.setTextSkewX(skew);
            changed = true;
        }
        if (changed) {
            tv.invalidate();
        }
        if (marquee && Config.fadeEdge()) {
            // 滚动歌词左右边缘淡出，避免文字在裁剪边界硬切。
            if (!tv.isHorizontalFadingEdgeEnabled()) {
                tv.setHorizontalFadingEdgeEnabled(true);
            }
            int fade = dp(tv.getContext(), Config.fadeLen());
            if (tv.getHorizontalFadingEdgeLength() != fade) {
                tv.setFadingEdgeLength(fade);
            }
            tv.setHorizontalScrollBarEnabled(false);
        } else if (tv.isHorizontalFadingEdgeEnabled()) {
            tv.setHorizontalFadingEdgeEnabled(false);
        }
        if (marquee && Config.karaoke()) {
            // 逐字模式自己按已读位置滚动，不能让系统 marquee 每 16ms 被 setText 重置。
            if (tv.getEllipsize() != null) {
                tv.setEllipsize(null);
                tv.setText(tv.getText());
            }
            tv.setHorizontallyScrolling(true);
            if (tv.isSelected()) {
                tv.setSelected(false);
            }
        } else if (marquee) {
            // 普通滚动恢复系统 marquee，避免自定义滚动改变原来的手感。
            if (tv.getEllipsize() != TextUtils.TruncateAt.MARQUEE) {
                tv.setEllipsize(TextUtils.TruncateAt.MARQUEE);
                tv.setMarqueeRepeatLimit(-1);
                tv.setHorizontallyScrolling(true);
                tv.setText(tv.getText());
            }
            if (!tv.isSelected()) {
                tv.setSelected(true);
            }
        } else {
            if (tv.isSelected()) {
                tv.setSelected(false);
            }
            if (tv.getEllipsize() != null) {
                tv.setEllipsize(null);
                tv.setHorizontallyScrolling(false);
                tv.setText(tv.getText());
            }
            if (tv.getScrollX() != 0) {
                tv.scrollTo(0, 0);
            }
            if (tv.getTranslationX() != 0f) {
                tv.setTranslationX(0f);
            }
        }
    }

    private static int dp(Context ctx, int v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }

    private static float dpF(Context ctx, float v) {
        return v * ctx.getResources().getDisplayMetrics().density;
    }

    private static String beanKeyOf(ViewGroup g) {
        try {
            Field f = null;
            Class<?> c = g.getClass();
            while (c != null && f == null) {
                try {
                    f = c.getDeclaredField("mAtomIslandMainBean");
                } catch (Throwable ignored) {
                }
                c = c.getSuperclass();
            }
            if (f == null) {
                return "";
            }
            f.setAccessible(true);
            Object bean = f.get(g);
            if (bean == null) {
                return "";
            }
            Object k = bean.getClass().getMethod("getBusinessKey").invoke(bean);
            return k == null ? "" : k.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    private static String join(String a, String b, String sep) {
        if (a == null) {
            a = "";
        }
        if (b == null) {
            b = "";
        }
        if (a.isEmpty()) {
            return b;
        }
        if (b.isEmpty()) {
            return a;
        }
        return a + sep + b;
    }

    private static String[] texts(int mode, String title, String artist, String album,
                                  String line, String next) {
        switch (mode) {
            case 1:
                return new String[]{title, ""};
            case 2:
                return new String[]{artist, ""};
            case 3:
                return new String[]{album, ""};
            case 4:
                return new String[]{join(title, artist, " - "), ""};
            case 5:
                return new String[]{title, artist};
            case 6:
                return new String[]{title, join(artist, album, " - ")};
            case 7:
                if (Config.nextLine() && !next.isEmpty()) {
                    return new String[]{line, next};
                }
                return new String[]{line, ""};
            default:
                return new String[]{"", ""};
        }
    }

    private static boolean walkmanOf(ViewGroup g, Slot s) {
        long now = SystemClock.elapsedRealtime();
        if (s.keyAt > 0L && now - s.keyAt < 1500L) {
            return s.keyHit;
        }
        String key = beanKeyOf(g);
        boolean hit;
        if (WALKMAN.equals(key)) {
            hit = true;
        } else if (!key.isEmpty()) {
            hit = false;
        } else {
            hit = beanSourceOf(g);
        }
        s.keyAt = now;
        s.keyHit = hit;
        return hit;
    }

    private static void invalidateKey(ViewGroup g) {
        Slot s = LEFT.get(g);
        if (s != null) {
            s.keyAt = 0L;
        }
        s = RIGHT.get(g);
        if (s != null) {
            s.keyAt = 0L;
        }
    }

    private static boolean beanSourceOf(ViewGroup g) {
        try {
            Object bean = beanOf(g);
            if (bean == null) {
                return false;
            }
            Class<?> c = bean.getClass();
            for (String name : new String[]{"getSourcePackageName", "getPackageName"}) {
                try {
                    Object v = c.getMethod(name).invoke(bean);
                    if (v instanceof String && Config.isMusicPackage((String) v)) {
                        return true;
                    }
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static Object beanOf(ViewGroup g) {
        try {
            Field f = null;
            Class<?> c = g.getClass();
            while (c != null && f == null) {
                try {
                    f = c.getDeclaredField("mAtomIslandMainBean");
                } catch (Throwable ignored) {
                }
                c = c.getSuperclass();
            }
            if (f == null) {
                return null;
            }
            f.setAccessible(true);
            return f.get(g);
        } catch (Throwable t) {
            return null;
        }
    }

    private static boolean refreshPosted;

    private static void requestRefresh() {
        if (refreshPosted) {
            return;
        }
        refreshPosted = true;
        MAIN.post(() -> {
            refreshPosted = false;
            refresh();
        });
    }

    private static void refresh() {
        if (refreshing) {
            return;
        }
        refreshing = true;
        refreshGen++;
        try {
            refreshInner();
        } finally {
            refreshing = false;
        }
    }

    private static final class Good {
        volatile String title = "";
        volatile String artist = "";
        volatile String pkg = "";
    }

    private static final Good GOOD = new Good();

    private static String lineTrack = "";
    private static String lastProbeWins = "";
    private static Object lineLrc;
    private static boolean lineStale;
    private static long lineStaleUntil;
    private static boolean lyricMissing;
    private static boolean hadLrc;
    private static long trackChangedAt;
    private static long lastSrcLog;
    private static long lastFlushTick;
    private static long lastTfLog;
    private static long lastShowAt;

    private static void refreshInner() {
        if (TextUtils.isEmpty(NowPlaying.title) && TextUtils.isEmpty(NowPlaying.artist)
                && currentLine().isEmpty() && MetaBus.title().isEmpty()) {
            Dump.line("idle skip");
            apply(LEFT, "", "", false, true);
            apply(RIGHT, "", "", false, false);
            return;
        }
        String live = MetaBus.title();
        String probed = SessionProbe.probe(APP, "");
        String title;
        if (!probed.isEmpty() && !probed.equals(live)) {
            if (!live.isEmpty() && !probed.equals(lastProbeWins)) {
                lastProbeWins = probed;
                Dump.line("probe wins [" + probed + "] over [" + live + "]");
            }
            title = probed;
        } else if (!live.isEmpty()) {
            title = live;
        } else {
            title = songTitle();
        }
        if (probed.isEmpty() && !live.isEmpty() && MetaBus.age() > 120000L) {
            Dump.line("stale title drop [" + live + "]");
            title = "";
            live = "";
        }
        String artist = SessionProbe.artist();
        if (artist.isEmpty()) {
            artist = MetaBus.artist();
        }
        if (artist.isEmpty()) {
            artist = songArtist();
        }
        String[] fromArtist = SessionProbe.songFromArtist(artist);
        if (fromArtist != null) {
            artist = fromArtist[0];
            if (!fromArtist[1].equals(title)) {
                title = fromArtist[1];
            }
        }
        String pkg = activePackage();
        if (!pkg.equals(GOOD.pkg)) {
            GOOD.pkg = pkg;
            GOOD.title = "";
            GOOD.artist = "";
        }
        String cur = currentLine();
        if (isLyricText(title, cur, "")) {
            Dump.line("title is lyric, drop [" + shortOf(title) + "]");
            title = "";
        }
        if (title.isEmpty()) {
            title = GOOD.title;
            if (artist.isEmpty()) {
                artist = GOOD.artist;
            }
        } else if (!title.equals(GOOD.title)) {
            GOOD.title = title;
            GOOD.artist = artist;
        }
        String album = NowPlaying.album == null ? "" : NowPlaying.album;
        String docTitle = SuperLyricSource.docTitle();
        // Some hosts put the current lyric line into the document title, so it
        // cannot be trusted for track matching.
        boolean docTitleSuspect = !docTitle.isEmpty() && isLyricText(docTitle, cur, "");
        boolean docMatch = docTitle.isEmpty() || title.isEmpty() || docTitleSuspect
                || loosely(title, docTitle);
        if (!title.isEmpty() && !title.equals(lineTrack)) {
            lineTrack = title;
            trackChangedAt = SystemClock.elapsedRealtime();
            lineStale = true;
            lineStaleUntil = SystemClock.elapsedRealtime() + 1500L;
            Dump.line("track change [" + title + "] hold line");
        }
        if (lineStale && SystemClock.elapsedRealtime() > lineStaleUntil) {
            lineStale = false;
        }
        if (!docMatch && !docTitleSuspect && trackChangedAt > 0
                && SystemClock.elapsedRealtime() - trackChangedAt > 6000L) {
            Dump.line("SL doc mismatch kick [" + shortOf(title) + "] vs [" + shortOf(docTitle) + "]");
            trackChangedAt = 0;
            SuperLyricSource.kick();
        }
        long sinceChange = trackChangedAt > 0
                ? SystemClock.elapsedRealtime() - trackChangedAt : Long.MAX_VALUE;
        boolean blank = lineStale || (!docMatch && sinceChange < 3000L);
        String line = blank ? "" : currentLine();
        String next = blank ? "" : nextLine();
        boolean on = Config.enabled() && (!line.isEmpty() || !title.isEmpty());
        String[] l;
        if (Config.mode() == 1) {
            l = new String[]{line, next};
        } else {
            l = texts(Config.leftMode(), title, artist, album, line, next);
        }
        String[] r = texts(Config.rightMode(), title, artist, album, line, next);
        apply(LEFT, l[0], l[1], on, true);
        apply(RIGHT, r[0], r[1], on, false);
        long now = System.currentTimeMillis();
        if (now - lastPosLog > 5000L) {
            lastPosLog = now;
            Logx.d("pos line=" + shortOf(line) + " next=" + shortOf(next)
                    + " title=" + shortOf(title) + " on=" + on
                    + " l=" + LEFT.size() + " r=" + RIGHT.size());
            Dump.line("refresh on=" + on + " title=[" + shortOf(title) + "] artist=["
                    + shortOf(artist) + "] line=[" + shortOf(line) + "] st="
                    + NowPlaying.stateCode() + " pos=" + linePosition() + "@" + posSrc + " lrc="
                    + (NowPlaying.lrc == null ? 0 : NowPlaying.lrc.lines.length) + " l=" + LEFT.size()
                    + " r=" + RIGHT.size() + " vendorL=" + vendorTexts(LEFT)
                    + " vendorR=" + vendorTexts(RIGHT));
        }
    }

    private static String vendorTexts(Map<ViewGroup, Slot> map) {
        StringBuilder sb = new StringBuilder("[");
        int n = 0;
        for (Map.Entry<ViewGroup, Slot> e : map.entrySet()) {
            ViewGroup g = e.getKey();
            if (g == null) {
                continue;
            }
            sb.append(g.isAttachedToWindow() ? "A:" : "D:");
            collectViews(g, sb, 0);
            Slot sl = e.getValue();
            sb.append("S=").append(sl.top == null ? "-" : shortOf(String.valueOf(sl.top.getText())))
                    .append('/').append(sl.bottom == null ? "-" : shortOf(String.valueOf(sl.bottom.getText())));
            sb.append('|');
            if (++n >= 2) {
                break;
            }
        }
        return sb.append(']').toString();
    }

    private static void collectViews(View v, StringBuilder sb, int depth) {
        if (v == null || depth > 6) {
            return;
        }
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            String s = t == null ? "" : t.toString();
            if (s.length() > 40) {
                s = s.substring(0, 40);
            }
            sb.append('{').append(v.getClass().getSimpleName())
                    .append(v.getVisibility() == View.VISIBLE ? "v" : "h")
                    .append('=').append(s).append('}');
            return;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            int cnt = Math.min(g.getChildCount(), 12);
            for (int i = 0; i < cnt; i++) {
                collectViews(g.getChildAt(i), sb, depth + 1);
            }
        }
    }

    private static void nativeApply(Map<ViewGroup, Slot> map, String top, String bottom, boolean on) {
        if (!on) {
            return;
        }
        for (Map.Entry<ViewGroup, Slot> e : map.entrySet()) {
            ViewGroup g = e.getKey();
            if (g == null || !g.isAttachedToWindow()) {
                continue;
            }
            java.util.List<TextView> vs = new java.util.ArrayList<>(4);
            gatherText(g, vs, 0);
            if (vs.isEmpty()) {
                continue;
            }
            if (top != null && !top.isEmpty()) {
                setNative(vs.get(0), top);
            }
            if (bottom != null && !bottom.isEmpty() && vs.size() > 1) {
                setNative(vs.get(1), bottom);
            }
        }
    }

    private static void gatherText(View v, java.util.List<TextView> out, int d) {
        if (v == null || d > 6 || out.size() >= 3) {
            return;
        }
        if (v instanceof TextView) {
            out.add((TextView) v);
            return;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            int n = Math.min(g.getChildCount(), 12);
            for (int i = 0; i < n; i++) {
                gatherText(g.getChildAt(i), out, d + 1);
            }
        }
    }

    private static void setNative(TextView tv, String s) {
        if (tv.getVisibility() != View.VISIBLE) {
            return;
        }
        CharSequence c = tv.getText();
        if (c != null && c.toString().equals(s)) {
            return;
        }
        tv.setText(s);
    }

    private static void apply(Map<ViewGroup, Slot> map, String top, String bottom, boolean on, boolean fit) {
        if (NATIVE) {
            nativeApply(map, top, bottom, on);
            return;
        }
        boolean enabled = Config.enabled();
        for (Map.Entry<ViewGroup, Slot> e : map.entrySet()) {
            ViewGroup g = e.getKey();
            Slot s = e.getValue();
            if (g == null || s == null) {
                continue;
            }
            // 收起/展开会换掉视图树；旧树上的槽已经不在窗口上，继续给它排版只会算出
            // gLeft=0 之类的垃圾几何，还可能把旧盒子留在那里。直接跳过。
            if (!g.isAttachedToWindow()) {
                continue;
            }
            try {
                boolean show = on && walkmanOf(g, s) && (!top.isEmpty() || !bottom.isEmpty());
                long now = SystemClock.elapsedRealtime();
                if (!show) {
                    long since = now - lastShowAt;
                    if (enabled && s.box.getVisibility() == View.VISIBLE && (on || since < 6000L)) {
                        if (on) {
                            if (s.top.getAlpha() != 0f) {
                                s.top.setAlpha(0f);
                            }
                            if (s.bottom.getAlpha() != 0f) {
                                s.bottom.setAlpha(0f);
                            }
                        }
                        continue;
                    }
                    if (s.box.getVisibility() != View.GONE) {
                        s.box.setVisibility(View.GONE);
                    }
                    restoreVendorText(g);
                    continue;
                }
                lastShowAt = now;
                if (s.box.getParent() == null) {
                    if (!g.isAttachedToWindow()) {
                        continue;
                    }
                    attach(g, s);
                    // 原子岛收起再展开时视图树会重新挂载，此时兄弟视图还没量好，
                    // 立即铺歌词会先按错误宽度/位置显示一下再跳回。等宿主完成布局再显示。
                    s.awaitLayout = true;
                    s.attachAt = now;
                    s.box.setVisibility(View.INVISIBLE);
                }
                if (s.awaitLayout) {
                    if ((g.isLaidOut() && g.getWidth() > 0 && now - s.attachAt > 30L)
                            || now - s.attachAt > 1500L) {
                        s.awaitLayout = false;
                        s.box.setVisibility(View.VISIBLE);
                    } else {
                        MAIN.postDelayed(IslandProcessHooks::requestRefresh, 48L);
                        continue;
                    }
                }
                layoutBox(g, s);
                // 逐字模式下必须允许横向滚动：省略号会让长句永远滚不动（部分机型/宽度下
                // 会退化成纯省略）。其余模式仍尊重「滚动歌词」与「自适应」开关。
                boolean scrollLine = scrollAllowed() && (Config.karaoke() || top.equals(currentLine()));
                int topSig = styleSig(Config.fontDp(), scrollLine);
                int botSig = styleSig(Config.fontDp() * Config.lineScale(), false);
                boolean sameTop = s.lastTop.equals(top);
                boolean sameBottom = s.lastBottom.equals(bottom);
                if (s.topSig != topSig) {
                    styleText(s.top, Config.fontDp(), scrollLine, s, fontBaseOf(s));
                    s.topSig = topSig;
                    s.fitTopSig = Integer.MIN_VALUE;
                }
                if (s.botSig != botSig) {
                    styleText(s.bottom, Config.fontDp() * Config.lineScale(), false, s, fontBaseOf(s));
                    s.botSig = botSig;
                    s.fitBotSig = Integer.MIN_VALUE;
                }
                applyRoleColors(s, isLeft(g));
                boolean first = s.firstApply;
                s.firstApply = false;
                if (!sameTop) {
                    boolean fade = Config.anim() == 4 && !first
                            && !top.isEmpty() && !s.lastTop.isEmpty();
                    if (fade) {
                        s.pendingTop = top;
                        s.pendingScrollTop = scrollLine && !Config.karaoke();
                        s.lastTop = top;
                        s.animTopAt = now;
                        fadeSwap(s, true);
                    } else {
                        if (s.top.isSelected()) {
                            s.top.setSelected(false);
                        }
                        if (s.top.getScrollX() != 0) {
                            s.top.scrollTo(0, 0);
                        }
                        s.top.setText(decorateAt(top, true, linePosition(), s.top.getCurrentTextColor()));
                        if (first) {
                            syncKaraoke(s, top);
                            s.top.animate().cancel();
                            s.top.setAlpha(1f);
                            s.top.setTranslationY(0f);
                            s.top.setScaleX(1f);
                            s.top.setScaleY(1f);
                        } else if (Config.karaoke()) {
                            s.scrollTarget = -1;
                            s.top.scrollTo(0, 0);
                        }
                        s.top.setSelected(scrollLine && !Config.karaoke());
                        s.lastTop = top;
                        if (!first) {
                            s.karaokeN = -1;
                            s.karaokeAt = 0L;
                        }
                        s.animTopAt = now;
                        if (!first) {
                            animate(s.top);
                        }
                    }
                } else if (!Config.karaoke() && s.karaokeN != -1) {
                    s.top.setText(top);
                    s.karaokeN = -1;
                } else if (now - s.animTopAt > 320L && s.top.getAlpha() != 1f
                        && s.top.getVisibility() == View.VISIBLE) {
                    s.top.setAlpha(1f);
                }
                if (!sameBottom) {
                    boolean fade = Config.anim() == 4 && !first
                            && !bottom.isEmpty() && !s.lastBottom.isEmpty();
                    if (fade) {
                        s.pendingBottom = bottom;
                        s.lastBottom = bottom;
                        s.bottom.setSelected(false);
                        s.animBotAt = now;
                        fadeSwap(s, false);
                    } else {
                        s.bottom.setText(decorateAt(bottom, false, linePosition(), s.bottom.getCurrentTextColor()));
                        s.lastBottom = bottom;
                        s.bottom.setSelected(false);
                        s.animBotAt = now;
                        if (first) {
                            s.bottom.animate().cancel();
                            s.bottom.setAlpha(1f);
                            s.bottom.setTranslationY(0f);
                            s.bottom.setScaleX(1f);
                            s.bottom.setScaleY(1f);
                        } else {
                            animate(s.bottom);
                        }
                    }
                } else if (now - s.animBotAt > 320L && s.bottom.getAlpha() != 1f
                        && s.bottom.getVisibility() == View.VISIBLE) {
                    s.bottom.setAlpha(1f);
                }
                if (isLeft(g) && Config.sysFont() && systemTf != null
                        && now - lastTfLog > 3000L) {
                    lastTfLog = now;
                    Dump.line("tf L eq=" + (s.top.getTypeface() == s.bottom.getTypeface())
                            + " top=" + s.top.getTypeface() + " bot=" + s.bottom.getTypeface()
                            + " base=" + systemTf);
                }
                if (isLeft(g)) {
                    if (fit && (!sameBottom || s.fitBotW != s.width || s.fitBotSig != botSig)) {
                        fitText(s.bottom, s.width);
                        s.fitBotW = s.width;
                        s.fitBotSig = botSig;
                    }
                } else {
                    if (!scrollLine && (!sameTop || s.fitTopW != s.width || s.fitTopSig != topSig)) {
                        fitFixed(s.top, s.width);
                        s.fitTopW = s.width;
                        s.fitTopSig = topSig;
                    }
                    if (!sameBottom || s.fitBotW != s.width || s.fitBotSig != botSig) {
                        fitFixed(s.bottom, s.width);
                        s.fitBotW = s.width;
                        s.fitBotSig = botSig;
                    }
                }
                s.top.setVisibility(top.isEmpty() ? View.GONE : View.VISIBLE);
                s.bottom.setVisibility(bottom.isEmpty() ? View.GONE : View.VISIBLE);
                if (s.box.getVisibility() != View.VISIBLE) {
                    s.box.setVisibility(View.VISIBLE);
                }
                hideVendorText(g, s);
                ensureOnTop(g, s);
                placeWave(g, s);
            } catch (Throwable ignored) {
            }
        }
    }

    private static void layoutBox(ViewGroup g, Slot s) {
        ViewGroup.LayoutParams raw = s.box.getLayoutParams();
        if (!(raw instanceof LinearLayout.LayoutParams)) {
            return;
        }
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) raw;
        Context ctx = g.getContext();
        int gw = g.getWidth();
        long now = SystemClock.elapsedRealtime();
        int li = Config.leftInset();
        int ri = Config.rightInset();
        int ot = Config.offsetTarget();
        // 挖孔信息较贵（反射 + 遍历 Insets），按尺寸/设置变化缓存；位置很便宜，每轮都重测。
        // 收起/展开时 gw 常常不变、只是整组平移，若把 lm/rm 一起缓存，算出的旧边距会
        // 一直生效到下一次刷新（最多 2 秒），歌词盒就被推到挖孔右边、宽度被挤窄。
        if (s.geoAt == 0L || s.geoGw != gw || s.geoLi != li || s.geoRi != ri
                || s.geoOt != ot || now - s.geoAt > 2000L) {
            boolean geoKnown = false;
            try {
                int holeLeft = 0;
                int holeRight = 0;
                WindowInsets wi = g.getRootWindowInsets();
                DisplayCutout dc = wi == null ? null : wi.getDisplayCutout();
                if (dc != null && !dc.getBoundingRects().isEmpty()) {
                    Rect r = dc.getBoundingRects().get(0);
                    if (r.right > r.left) {
                        holeLeft = r.left;
                        holeRight = r.right;
                    }
                }
                int cut = centerCutout(g);
                if (cut > 0 || holeRight > holeLeft) {
                    holeL = holeLeft;
                    holeR = holeRight;
                    holeCut = cut;
                    geoKnown = true;
                } else if (holeCut > 0 || holeR > holeL) {
                    // 收起再展开 / 窗口重新挂载时 Insets 可能暂时为空：沿用上次挖孔。
                    geoKnown = true;
                }
            } catch (Throwable ignored) {
            }
            s.geoGw = gw;
            s.geoLi = li;
            s.geoRi = ri;
            s.geoOt = ot;
            if (geoKnown) {
                s.geoMiss = 0;
                s.geoAt = now;
            } else if (s.geoMiss < 5) {
                s.geoMiss++;
                s.geoAt = now - 1900L;
            } else {
                s.geoAt = now;
            }
        }
        int lm = dp(ctx, 4);
        int rm = dp(ctx, 6);
        if (holeCut > 0 || holeR > holeL) {
            try {
                g.getLocationOnScreen(s.loc);
                int gLeft = s.loc[0];
                int gRight = gLeft + gw;
                int cx = holeR > holeL
                        ? (holeL + holeR) / 2
                        : g.getResources().getDisplayMetrics().widthPixels / 2;
                int squareLeft = cx - holeCut / 2;
                int squareRight = cx + holeCut / 2;
                if (holeL > 0) {
                    squareLeft = Math.min(squareLeft, holeL);
                }
                if (holeR > holeL) {
                    squareRight = Math.max(squareRight, holeR);
                }
                int clm = dp(ctx, 4);
                int crm = dp(ctx, 6);
                if (isLeft(g)) {
                    crm = Math.max(dp(ctx, 2), gRight - squareLeft + dp(ctx, 2));
                } else {
                    clm = Math.max(dp(ctx, 2), squareRight - gLeft + dp(ctx, ri));
                    // 位置读数有 ±20 多 px 的噪声：读数偏低时 lm 会掉到 6px，歌词就贴到
                    // 摄像头边上了。内边距本身表示“离挖孔右边至少留多少”，读到的间隙
                    // 不该比它更小。
                    clm = Math.max(clm, dp(ctx, Math.max(2, ri)));
                }
                boolean trusted = clm >= 0 && clm < gw && crm >= 0 && crm < gw;
                if (trusted) {
                    // 边距把盒子挤到不足岛宽三分之一，说明这一帧位置读数是动画中间态。
                    int probe = boxWidthPx(g, s, clm, crm);
                    if (gw >= dp(ctx, 80) && probe < Math.max(1, gw / 3)) {
                        Dump.line("REJ " + (isLeft(g) ? "L" : "R") + " gw=" + gw
                                + " lm=" + clm + " rm=" + crm + " w=" + probe);
                        trusted = false;
                    }
                }
                if (!trusted) {
                    if (s.geoLm > 0 && s.geoRm > 0) {
                        lm = s.geoLm;
                        rm = s.geoRm;
                    }
                } else {
                    // 岛在收起/展开、呼吸动画里会来回挪几 px～几十 px，每帧直接采纳会把
                    // 歌词一路拖向摄像头。这里做锚定：同一岛宽/设置下复用锚点；只有连续
                    // 三次读到同一个新位置，才认为岛真的挪了。
                    int m = isLeft(g) ? crm : clm;
                    Map<Long, Integer> memo = isLeft(g) ? ANCHOR_L : ANCHOR_R;
                    long key = anchorKey(gw, li, ri, ot);
                    Integer anchor = memo.get(key);
                    if (anchor != null && Math.abs(m - anchor) <= dp(ctx, 1)) {
                        memo.put(key, m);
                        anchor = m;
                        s.geoPending = -1;
                        s.geoStable = 0;
                    } else if (anchor == null || m == s.geoPending) {
                        if (m == s.geoPending) {
                            if (++s.geoStable >= 3) {
                                memo.put(key, m);
                                anchor = m;
                                s.geoPending = -1;
                                s.geoStable = 0;
                            }
                        } else {
                            s.geoPending = m;
                            s.geoStable = 1;
                        }
                    } else {
                        s.geoPending = m;
                        s.geoStable = 1;
                    }
                    int use = anchor != null ? anchor : m;
                    if (isLeft(g)) {
                        lm = clm;
                        rm = use;
                    } else {
                        lm = use;
                        rm = crm;
                    }
                    s.geoLm = lm;
                    s.geoRm = rm;
                }
            } catch (Throwable ignored) {
                if (s.geoLm > 0 && s.geoRm > 0) {
                    lm = s.geoLm;
                    rm = s.geoRm;
                }
            }
        } else if (s.geoLm > 0 && s.geoRm > 0) {
            lm = s.geoLm;
            rm = s.geoRm;
        }
        if (ot == 0) {
            // 首字偏移默认调左栏；打开开关后调右栏。
            if (isLeft(g)) {
                lm += dp(ctx, li);
            }
        } else if (!isLeft(g)) {
            lm += dp(ctx, li);
        }
        boolean wrap = isLeft(g) && !Config.scroll();
        int rawW = wrap ? ViewGroup.LayoutParams.WRAP_CONTENT : boxWidthPx(g, s, lm, rm);
        int boxW = rawW > 0 ? rawW : 0;
        s.width = boxW > 0 ? boxW : Math.max(0, gw - lm - rm);
        boolean widthChanged = boxW > 0 && lp.width != boxW;
        if (lp.leftMargin != lm || lp.rightMargin != rm || widthChanged) {
            lp.leftMargin = lm;
            lp.rightMargin = rm;
            if (boxW > 0) {
                lp.width = boxW;
            }
            s.box.setLayoutParams(lp);
        }
        if (!wrap && boxW > 0
                && (s.logW != boxW || s.logLm != lm || now - s.logAt > 60000L)) {
            s.logW = boxW;
            s.logLm = lm;
            s.logAt = now;
            Dump.line("LAYOUT " + (isLeft(g) ? "L" : "R") + " gw=" + gw
                    + " raw=" + rawW + " w=" + boxW
                    + " lm=" + lm + " rm=" + rm + " fit=" + (int) s.top.getTextSize()
                    + " at=" + (g.isAttachedToWindow() ? 1 : 0)
                    + " kids=" + kidsSummary(g, s));
        }
        // 上下两行间距。
        ViewGroup.LayoutParams glp = s.bottom.getLayoutParams();
        if (glp instanceof LinearLayout.LayoutParams) {
            LinearLayout.LayoutParams blp = (LinearLayout.LayoutParams) glp;
            int gap = dp(ctx, Config.lineGap());
            if (blp.topMargin != gap) {
                blp.topMargin = gap;
                s.bottom.setLayoutParams(blp);
            }
        }
    }

    private static int centerCutout(ViewGroup g) {
        try {
            Object cur = g;
            for (int depth = 0; depth < 12 && cur != null; depth++) {
                int v = cutoutField(cur);
                if (v > 0) {
                    return v;
                }
                if (!(cur instanceof View)) {
                    break;
                }
                android.view.ViewParent p = ((View) cur).getParent();
                cur = p instanceof View ? p : null;
            }
        } catch (Throwable ignored) {
        }
        return 0;
    }

    private static int cutoutField(Object target) {
        try {
            Field f = null;
            Class<?> c = target.getClass();
            while (c != null && f == null) {
                try {
                    f = c.getDeclaredField("mCenterCutout");
                } catch (Throwable ignored) {
                }
                c = c.getSuperclass();
            }
            if (f == null) {
                return 0;
            }
            f.setAccessible(true);
            Object v = f.get(target);
            return v instanceof Integer ? (Integer) v : 0;
        } catch (Throwable t) {
            return 0;
        }
    }

    private static void attach(ViewGroup g, Slot s) {
        try {
            Context ctx = g.getContext();
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT);
            lp.gravity = Gravity.CENTER_VERTICAL;
            lp.leftMargin = dp(ctx, 4);
            lp.rightMargin = dp(ctx, 6);
            s.box.setClipChildren(false);
            s.box.setClipToPadding(false);
            g.addView(s.box, lp);
            Logx.i("reattach text " + g.getClass().getSimpleName());
        } catch (Throwable t) {
            Logx.e("reattach text failed", t);
        }
    }

    private static void ensureOnTop(ViewGroup g, Slot s) {
        try {
            int n = g.getChildCount();
            if (n <= 0) {
                return;
            }
            if (g.getChildAt(n - 1) == s.box) {
                return;
            }
            if (n >= 2 && g.getChildAt(n - 2) == s.box && isWave(g.getChildAt(n - 1))) {
                return;
            }
            g.removeView(s.box);
            attach(g, s);
        } catch (Throwable ignored) {
        }
    }


    /** 诊断用：列出宿主子视图的宽/透明度，定位盒宽被谁挤掉。 */
    private static String kidsSummary(ViewGroup g, Slot s) {
        StringBuilder b = new StringBuilder();
        int n = Math.min(g.getChildCount(), 6);
        for (int i = 0; i < n; i++) {
            View c = g.getChildAt(i);
            if (c == null) {
                continue;
            }
            if (b.length() > 0) {
                b.append(',');
            }
            if (c == s.box) {
                b.append("BOX:");
            } else {
                b.append(nameOf(c).replace("Island", "").replace("View", ""));
            }
            b.append(c.getWidth()).append('/').append(c.getAlpha() == 0f ? 0 : 1);
            ViewGroup.LayoutParams p = c.getLayoutParams();
            if (p instanceof LinearLayout.LayoutParams) {
                float wt = ((LinearLayout.LayoutParams) p).weight;
                if (wt > 0) {
                    b.append("w").append(wt);
                }
            }
        }
        return b.toString();
    }

    private static final Map<View, String> NAMES = new WeakHashMap<>();

    private static String nameOf(View v) {
        String n = NAMES.get(v);
        if (n == null) {
            n = v.getClass().getSimpleName();
            NAMES.put(v, n);
        }
        return n;
    }

    private static boolean isWave(View v) {
        return v != null && nameOf(v).contains("MusicWaveView");
    }

    private static View findWave(ViewGroup g) {
        for (int i = 0; i < g.getChildCount(); i++) {
            View c = g.getChildAt(i);
            if (isWave(c)) {
                return c;
            }
        }
        return null;
    }

    private static void placeWave(ViewGroup g, Slot s) {
        try {
            if (!Config.wave()) {
                return;
            }
            View wave = findWave(g);
            if (wave == null) {
                return;
            }
            int n = g.getChildCount();
            if (g.getChildAt(n - 1) != wave) {
                ViewGroup.LayoutParams lp = wave.getLayoutParams();
                g.removeView(wave);
                if (lp != null) {
                    g.addView(wave, lp);
                } else {
                    g.addView(wave);
                }
            }
            int wi = g.indexOfChild(wave);
            if (wi > 0 && g.getChildAt(wi - 1) != s.box) {
                ViewGroup.LayoutParams blp = s.box.getLayoutParams();
                g.removeView(s.box);
                if (blp != null) {
                    g.addView(s.box, wi, blp);
                } else {
                    g.addView(s.box, wi);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static boolean isLeft(ViewGroup g) {
        return LEFT.containsKey(g);
    }

    private static int textColor(int configured) {
        if (configured != 0) return configured;
        return Config.color() == 1 ? 0xFFD0D0D0 : 0xFFFFFFFF;
    }

    private static int karaokeColor() {
        return Config.karaokeColor() != 0 ? Config.karaokeColor() : KARAOKE_COLOR;
    }

    private static void applyRoleColors(Slot s, boolean left) {
        int top;
        int bottom;
        if (left) {
            boolean lyric = Config.leftMode() == 7;
            top = textColor(lyric ? Config.lyricColor() : Config.titleColor());
            bottom = textColor(lyric ? Config.lyricColor() : Config.artistColor());
        } else {
            top = textColor(Config.lyricColor());
            bottom = textColor(Config.lyricColor());
        }
        if (s.top.getCurrentTextColor() != top) s.top.setTextColor(top);
        if (s.bottom.getCurrentTextColor() != bottom) s.bottom.setTextColor(bottom);
    }

    private static int boxWidthPx(ViewGroup g, Slot s, int lm, int rm) {
        int gw = g.getWidth();
        if (gw <= 0) {
            return 0;
        }
        int used = 0;
        for (int i = 0; i < g.getChildCount(); i++) {
            View c = g.getChildAt(i);
            if (c == null || c == s.box || c.getVisibility() == View.GONE) {
                continue;
            }
            // 宿主歌词文本只是 alpha=0，仍然占着宽度。它们的宽度和我们的盒宽是
            // 互相挤占的（weight 分配）：一旦某帧把盒算窄，兄弟文本就变宽，
            // 下一帧依旧算窄，盒宽会被永久锁死，歌词就偏到右边去了。
            // 它们不可见，不再计入占位，盒宽改由挖孔边距 + 波形宽度决定。
            if (c.getAlpha() == 0f) {
                continue;
            }
            used += c.getWidth();
            ViewGroup.LayoutParams p = c.getLayoutParams();
            if (p instanceof LinearLayout.LayoutParams) {
                used += ((LinearLayout.LayoutParams) p).leftMargin
                        + ((LinearLayout.LayoutParams) p).rightMargin;
            }
        }
        int w = gw - used - lm - rm;
        return Math.max(dp(g.getContext(), 32), w);
    }

    private static int karaokeIndex(String text, boolean top) {
        return karaokeIndex(text, top, linePosition());
    }

    private static int karaokeIndex(String text, boolean top, long pos) {
        if (text == null || !Config.karaoke() || !top) {
            return -1;
        }
        Lrc lrc = NowPlaying.lrc;
        if (lrc == null || pos <= 0) {
            return -1;
        }
        int i = lrc.indexAt(pos);
        if (i < 0 || i >= lrc.lines.length) {
            return -1;
        }
        Lrc.Line cur = lrc.lines[i];
        if (cur.text == null || !cur.text.equals(text)) {
            return -1;
        }
        return i;
    }

    private static CharSequence decorate(String text, boolean top) {
        return decorateAt(text, top, linePosition(), 0xFFFFFFFF);
    }

    /**
     * 逐字染色：已唱完的字直接变橙，正在唱的字按进度从原色渐变成橙色。
     * 这样长音字不会等到词尾才突然上色，颜色变化也是连续的。
     */
    private static CharSequence decorateAt(String text, boolean top, long pos, int baseColor) {
        if (text == null) {
            return "";
        }
        int i = karaokeIndex(text, top, pos);
        if (i < 0) {
            return text;
        }
        Lrc.Line cur = NowPlaying.lrc.lines[i];
        int kc = karaokeColor();
        SpannableString sp = new SpannableString(text);
        if (cur.words != null && cur.words.length > 0) {
            long lastEnd = wordEnd(cur);
            if (pos >= lastEnd) {
                // 最后一个词都唱完了还停在词尾的话，剩下的字（词与词之间的空隙、
                // 没被逐字数据覆盖的句尾）永远染不上；这里整句补满。
                sp.setSpan(new ForegroundColorSpan(kc), 0, text.length(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                return sp;
            }
            for (Lrc.Word w : cur.words) {
                int start = Math.max(0, w.startChar);
                int end = Math.min(text.length(), w.endChar);
                if (start >= end) {
                    continue;
                }
                if (pos >= w.end) {
                    sp.setSpan(new ForegroundColorSpan(kc), start, end,
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                } else if (pos >= w.start) {
                    long dur = w.end - w.start;
                    float r = dur <= 0L ? 1f : Math.max(0f, Math.min(1f,
                            (pos - w.start) / (float) dur));
                    int len = end - start;
                    for (int k = 0; k < len; k++) {
                        float cp = r * len - k;
                        if (cp <= 0f) {
                            break;
                        }
                        int color = cp >= 1f ? kc : blend(baseColor, kc, cp);
                        sp.setSpan(new ForegroundColorSpan(color), start + k, start + k + 1,
                                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    }
                    break;
                } else {
                    break;
                }
            }
            return sp;
        }

        long start = cur.time;
        long end = linePaintEnd(NowPlaying.lrc, i, text);
        float ratio = (pos - start) / (float) (end - start);
        if (ratio < 0f) {
            ratio = 0f;
        }
        if (ratio > 1f) {
            ratio = 1f;
        }
        float fp = text.length() * ratio;
        int full = (int) fp;
        if (full > 0) {
            sp.setSpan(new ForegroundColorSpan(kc), 0, Math.min(full, text.length()),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        if (full < text.length()) {
            float cp = fp - full;
            if (cp > 0f) {
                int color = blend(baseColor, kc, cp);
                sp.setSpan(new ForegroundColorSpan(color), full, full + 1,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
        return sp;
    }

    private static int blend(int from, int to, float t) {
        if (t <= 0f) {
            return from;
        }
        if (t >= 1f) {
            return to;
        }
        int a = (int) (Color.alpha(from) + (Color.alpha(to) - Color.alpha(from)) * t);
        int r = (int) (Color.red(from) + (Color.red(to) - Color.red(from)) * t);
        int g = (int) (Color.green(from) + (Color.green(to) - Color.green(from)) * t);
        int b = (int) (Color.blue(from) + (Color.blue(to) - Color.blue(from)) * t);
        return Color.argb(a, r, g, b);
    }

    /** 一句里最后一个逐字词的结束时间；没有逐字数据时返回 0。 */
    private static long wordEnd(Lrc.Line line) {
        long end = 0L;
        if (line != null && line.words != null) {
            for (Lrc.Word w : line.words) {
                if (w.end > end) {
                    end = w.end;
                }
            }
        }
        return end;
    }

    /**
     * 没有逐字数据时，一句的填色窗口。不能把「到下一句之前」整段都当成演唱时长：
     * 长间奏里字会一格一格慢慢染，唱完很久还在变色。这里按字数估一个合理时长，
     * 再被下一句的时间截断。
     */
    private static long linePaintEnd(Lrc lrc, int i, String text) {
        long start = lrc.lines[i].time;
        long gap = i + 1 < lrc.lines.length ? lrc.lines[i + 1].time - start : 4000L;
        if (gap <= 0L) {
            gap = 4000L;
        }
        int len = text == null ? 1 : text.length();
        long want = Math.max(1200L, 320L * len);
        return start + Math.min(gap, want);
    }

    private static int highlightCount(int lineIndex, String text, long pos) {
        Lrc lrc = NowPlaying.lrc;
        if (lrc == null || lineIndex < 0 || lineIndex >= lrc.lines.length) {
            return 0;
        }
        Lrc.Line cur = lrc.lines[lineIndex];
        if (cur.words != null) {
            long lastEnd = wordEnd(cur);
            if (pos >= lastEnd) {
                return text == null ? 0 : text.length();
            }
            int n = 0;
            for (Lrc.Word w : cur.words) {
                if (pos < w.start) {
                    break;
                }
                if (pos < w.end) {
                    int len = w.endChar - w.startChar;
                    long dur = w.end - w.start;
                    if (len <= 0 || dur <= 0L) {
                        n = w.endChar;
                    } else {
                        n = w.startChar + (int) (len * (pos - w.start) / (float) dur);
                    }
                    break;
                }
                n = w.endChar;
            }
            return Math.max(0, Math.min(n, text.length()));
        }
        long start = cur.time;
        long end = linePaintEnd(lrc, lineIndex, text);
        float ratio = (pos - start) / (float) (end - start);
        if (ratio < 0f) {
            ratio = 0f;
        }
        if (ratio > 1f) {
            ratio = 1f;
        }
        return (int) (text.length() * ratio);
    }

    private static void karaokeTick() {
        try {
            karaokeRefresh();
        } catch (Throwable ignored) {
        }
        MAIN.postDelayed(IslandProcessHooks::karaokeTick, Config.karaoke() ? 16L : 500L);
    }

    private static long lastKaraokeLog;

    /** 逐字滚动诊断：右栏文本宽度/控件宽度/当前滚动/省略模式，判断是不是被挤成省略号。 */
    private static String scrollState() {
        for (Slot s : RIGHT.values()) {
            if (s.top == null || s.top.getVisibility() != View.VISIBLE) {
                continue;
            }
            Layout lay = s.top.getLayout();
            int tw = lay == null ? 0 : (int) lay.getLineWidth(0);
            return "scroll=" + (Config.scroll() ? 1 : 0) + " fit=" + (Config.fit() ? 1 : 0)
                    + " tw=" + tw + " sw=" + s.top.getWidth() + " sx=" + s.top.getScrollX()
                    + " ell=" + s.top.getEllipsize();
        }
        return "scroll=" + (Config.scroll() ? 1 : 0) + " fit=" + (Config.fit() ? 1 : 0)
                + " tv=none";
    }

    private static void karaokeRefresh() {
        long now = SystemClock.elapsedRealtime();
        if (!Config.karaoke()) {
            if (now - lastKaraokeLog > 5000L) {
                lastKaraokeLog = now;
                Dump.line("KARAOKE off");
            }
            return;
        }
        if (NowPlaying.stateCode() != PlaybackState.STATE_PLAYING) {
            if (now - lastKaraokeLog > 5000L) {
                lastKaraokeLog = now;
                Dump.line("KARAOKE wait state=" + NowPlaying.stateCode());
            }
            return;
        }
        Lrc lrc = NowPlaying.lrc;
        if (lrc == null) {
            return;
        }
        long pos = computeLinePosition();
        if (pos <= 0L) {
            return;
        }
        int i = lrc.indexAt(pos);
        if (i < 0 || i >= lrc.lines.length) {
            return;
        }
        Lrc.Line cur = lrc.lines[i];
        if (cur.text == null || cur.text.isEmpty()) {
            return;
        }
        int n = highlightCount(i, cur.text, pos);
        boolean smooth = true;
        if (now - lastKaraokeLog > 5000L) {
            lastKaraokeLog = now;
            Dump.line("KARAOKE on pos=" + pos + " i=" + i + " n=" + n
                    + " words=" + (cur.words == null ? 0 : cur.words.length)
                    + " " + scrollState());
        }
        updateKaraoke(LEFT, cur.text, pos, n, smooth, i);
        updateKaraoke(RIGHT, cur.text, pos, n, smooth, i);
        stepScrolls();
    }

    /** 逐字首帧只负责把当前句文本/唱词状态铺好，滚动从行首开始，不做位置对齐。 */
    private static void syncKaraoke(Slot s, String text) {
        if (!Config.karaoke() || s == null || s.top == null || text == null || text.isEmpty()) {
            return;
        }
        Lrc lrc = NowPlaying.lrc;
        if (lrc == null) {
            return;
        }
        long pos = linePosition();
        int i = lrc.indexAt(pos);
        if (i < 0 || i >= lrc.lines.length) {
            return;
        }
        int n = highlightCount(i, text, pos);
        s.karaokeLine = i;
        s.karaokeN = n;
        s.karaokeAt = SystemClock.elapsedRealtime();
        s.top.setText(decorateAt(text, true, pos, s.top.getCurrentTextColor()));
        if (scrollAllowed()) {
            s.scrollTarget = -1;
            s.top.post(() -> s.top.scrollTo(0, 0));
        }
    }

    private static void updateKaraoke(Map<ViewGroup, Slot> map, String text, long pos,
                                      int n, boolean smooth, int lineIndex) {
        long now = SystemClock.elapsedRealtime();
        for (Slot s : map.values()) {
            if (s.top == null || s.top.getVisibility() != View.VISIBLE
                    || !text.equals(s.top.getText().toString())) {
                continue;
            }
            if (smooth) {
                // 长音字在词内慢慢染色，不能只在整数下标变化时才刷新。
                // 16ms 一帧，慢歌长音也是连续渐变，不再一格一格跳。
                if (now - s.karaokeAt < 16L) {
                    continue;
                }
            } else if (s.karaokeN == n) {
                continue;
            }
            // 换行时必须从行首开始，否则新歌词会继承上一行的横向滚动位置，
            // 表现为先往回滚、再染色、再往前滚。只有同一行内才保留滚动位置。
            boolean newLine = s.karaokeLine != lineIndex;
            s.karaokeLine = lineIndex;
            int oldN = newLine ? -1 : s.karaokeN;
            s.karaokeAt = now;
            s.karaokeN = n;
            int keepScroll = newLine ? 0 : s.top.getScrollX();
            if (newLine) {
                s.scrollTarget = -1;
            }
            s.top.setText(decorateAt(text, true, pos, s.top.getCurrentTextColor()));
            s.top.scrollTo(keepScroll, 0);
            // 只有逐字颜色真正前进时才滚动，避免未染色就提前跟着时间跑。
            if (n > oldN) {
                scrollKaraoke(s, n, text);
            }
        }
    }

    /** 逐字模式强制滚动（否则长句只能省略）；其他模式按开关+自适应决定。 */
    private static boolean scrollAllowed() {
        return Config.karaoke() || (Config.scroll() && !Config.fit());
    }

    private static void scrollKaraoke(Slot s, int n, String text) {
        scrollKaraoke(s, n, text, false);
    }

    private static void scrollKaraoke(Slot s, int n, String text, boolean instant) {
        if (!scrollAllowed() || s.top == null || text == null) {
            return;
        }
        final int active = Math.max(0, Math.min(n, text.length()));
        s.top.post(() -> {
            try {
                Layout layout = s.top.getLayout();
                if (layout == null) {
                    return;
                }
                int width = s.top.getWidth();
                if (width <= 0) {
                    return;
                }
                int max = Math.max(0, (int) layout.getLineWidth(0) - width);
                int target = 0;
                if (max > 0) {
                    float x = active < text.length()
                            ? layout.getPrimaryHorizontal(active)
                            : layout.getLineRight(0);
                    target = Math.max(0, Math.min(max, (int) (x - width * 0.4f)));
                }
                // 同一行内只向前滚，绝不因为目标位置计算变小而回滚。
                int current = s.top.getScrollX();
                if (target < current) target = current;
                if (instant) {
                    s.scrollTarget = -1;
                    s.top.scrollTo(target, 0);
                } else {
                    s.scrollTarget = target;
                }
            } catch (Throwable ignored) {
            }
        });
    }

    /** 每帧朝目标位置做阻尼跟随，避免每唱一个字就取消/重开一个 120ms 动画。 */
    private static void stepScroll(Slot s) {
        if (s == null || s.top == null || s.scrollTarget < 0) {
            return;
        }
        if (!scrollAllowed()) {
            s.scrollTarget = -1;
            return;
        }
        int current = s.top.getScrollX();
        int diff = s.scrollTarget - current;
        if (diff == 0) {
            s.scrollTarget = -1;
            return;
        }
        int step = (int) (diff * 0.25f);
        if (step == 0) step = diff > 0 ? 1 : -1;
        s.top.scrollTo(current + step, 0);
    }

    private static void stepScrolls() {
        for (Slot s : LEFT.values()) stepScroll(s);
        for (Slot s : RIGHT.values()) stepScroll(s);
    }


    /** 淡出旧行，再淡入新行。换行时不直接 setText，避免旧行硬切。 */
    private static void fadeSwap(Slot s, boolean top) {
        TextView tv = top ? s.top : s.bottom;
        if (tv == null) {
            return;
        }
        tv.animate().cancel();
        tv.setTranslationY(0f);
        tv.setScaleX(1f);
        tv.setScaleY(1f);
        tv.animate().alpha(0f).setDuration(90L).withEndAction(() -> {
            String pending = top ? s.pendingTop : s.pendingBottom;
            if (top) {
                s.pendingTop = "";
            } else {
                s.pendingBottom = "";
            }
            if (tv.isSelected()) {
                tv.setSelected(false);
            }
            if (tv.getScrollX() != 0) {
                tv.scrollTo(0, 0);
            }
            tv.setText(decorateAt(pending, top, linePosition(), tv.getCurrentTextColor()));
            if (top) {
                s.karaokeN = -1;
                s.karaokeAt = 0L;
                if (Config.karaoke()) {
                    s.scrollTarget = -1;
                tv.scrollTo(0, 0);
                }
                tv.setSelected(false);
            }
            tv.setAlpha(0f);
            tv.animate().alpha(1f).setDuration(180L).start();
        }).start();
    }

    private static void animate(TextView tv) {
        int anim = Config.anim();
        tv.animate().cancel();
        if (anim == 0) {
            tv.setAlpha(1f);
            tv.setTranslationY(0f);
            tv.setScaleX(1f);
            tv.setScaleY(1f);
            return;
        }
        if (anim == 4) {
            tv.setTranslationY(0f);
            tv.setScaleX(1f);
            tv.setScaleY(1f);
            tv.setAlpha(0f);
            tv.animate().alpha(1f).setDuration(220L).start();
            return;
        }
        float dy = 0f;
        float scale = 1f;
        long dur;
        if (anim == 1) {
            dy = 6f;
            dur = 110L;
        } else if (anim == 2) {
            dy = 12f;
            dur = 180L;
        } else {
            scale = 0.94f;
            dur = 280L;
        }
        tv.setAlpha(0f);
        tv.setTranslationY(dy);
        tv.setScaleX(scale);
        tv.setScaleY(scale);
        tv.animate().alpha(1f).translationY(0f).scaleX(1f).scaleY(1f)
                .setDuration(dur).start();
    }

    private static void hideVendorText(ViewGroup g, Slot mine) {
        long now = SystemClock.elapsedRealtime();
        int count = g.getChildCount();
        // 视图树没变就不重复递归遍历；新挂载/换树时再隐藏一次。
        boolean need = mine.hideChildCount != count || now - mine.hideAt > 2000L;
        boolean leftSlot = isLeft(g);
        if (need) {
            mine.hideChildCount = count;
            mine.hideAt = now;
            for (int i = 0; i < count; i++) {
                View c = g.getChildAt(i);
                if (c == null || c == mine.box) {
                    continue;
                }
                hideTextDeep(c, mine, leftSlot);
            }
        }
        if (need && Config.sysFont() && systemTf == null && !mine.tfCaptured) {
            // 标题/歌手可能嵌在普通容器里，直接子级只有空文本的 IslandTextView，
            // 这时再往整棵树里找一次带文字的普通 TextView。
            TextView deep = findDeepText(g, mine.box, 7, true);
            if (deep == null) {
                deep = findDeepText(g, mine.box, 7, false);
            }
            if (deep != null) {
                adoptFont(deep.getTypeface(), mine, leftSlot);
            }
        }
    }

    /** 递归隐藏原生文本：vivo 会把标题/歌手嵌在容器里，只处理直接子级会漏掉歌手行。 */
    private static void hideTextDeep(View c, Slot mine, boolean leftSlot) {
        if (c == null || c == mine.box) {
            return;
        }
        String n = nameOf(c);
        boolean isText = n.contains("TextView") || n.contains("TextSwitcher");
        boolean isWave = n.contains("MusicWaveView");
        if (isText) {
            if (Config.sysFont()) {
                TextView src = findFontSource(c, 3);
                if (src != null) {
                    adoptFont(src.getTypeface(), mine, leftSlot);
                }
            }
            if (c.getAlpha() != 0f) {
                HIDDEN.put(c, c.getAlpha());
                c.setAlpha(0f);
            }
            return;
        }
        if (isWave) {
            if (Config.wave()) {
                Float old = HIDDEN.remove(c);
                if (old != null) {
                    c.setAlpha(old);
                }
            } else if (c.getAlpha() != 0f) {
                HIDDEN.put(c, c.getAlpha());
                c.setAlpha(0f);
            }
            return;
        }
        if (c instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) c;
            int count = vg.getChildCount();
            for (int j = 0; j < count; j++) {
                hideTextDeep(vg.getChildAt(j), mine, leftSlot);
            }
        }
    }

    /** 记录槽位字体；右栏捕获到的字体作为两栏统一基准。 */
    private static void adoptFont(Typeface tf, Slot mine, boolean leftSlot) {
        if (tf == null) {
            return;
        }
        if (!leftSlot || systemTf == null) {
            if (systemTf != tf) {
                systemTf = tf;
                fontGen++;
                Dump.line("font base from " + (leftSlot ? "L" : "R"));
            }
        }
        if (!mine.tfCaptured || mine.vendorTf != tf) {
            mine.vendorTf = tf;
            mine.tfCaptured = true;
            mine.topSig = Integer.MIN_VALUE;
            mine.botSig = Integer.MIN_VALUE;
        }
    }

    private static TextView findDeepText(View v, View skip, int depth, boolean plainOnly) {
        if (v == null || v == skip) {
            return null;
        }
        if (v instanceof TextView) {
            TextView tv = (TextView) v;
            if (plainOnly) {
                String n = nameOf(tv);
                if (!n.equals("TextView") && !n.equals("android.widget.TextView")) {
                    return null;
                }
            }
            CharSequence cs = tv.getText();
            if (cs != null && cs.length() > 0 && tv.getTypeface() != null) {
                return tv;
            }
            return null;
        }
        if (depth > 0 && v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            for (int i = 0; i < vg.getChildCount(); i++) {
                TextView t = findDeepText(vg.getChildAt(i), skip, depth - 1, plainOnly);
                if (t != null) {
                    return t;
                }
            }
        }
        return null;
    }

    /** 找厂商文字控件的字体来源；不要求文字非空，空标题时也能先捕获字体。 */
    private static TextView findFontSource(View v, int depth) {
        if (v instanceof TextView) {
            return (TextView) v;
        }
        if (depth > 0 && v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            for (int i = 0; i < vg.getChildCount(); i++) {
                TextView t = findFontSource(vg.getChildAt(i), depth - 1);
                if (t != null) {
                    return t;
                }
            }
        }
        return null;
    }

    private static void restoreVendorText(ViewGroup g) {
        for (int i = 0; i < g.getChildCount(); i++) {
            restoreTextDeep(g.getChildAt(i));
        }
    }

    /** 递归恢复被隐藏的原生文本，包括嵌在容器里的标题/歌手。 */
    private static void restoreTextDeep(View v) {
        if (v == null) {
            return;
        }
        Float old = HIDDEN.remove(v);
        if (old != null) {
            v.setAlpha(old);
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            int count = g.getChildCount();
            for (int i = 0; i < count; i++) {
                restoreTextDeep(g.getChildAt(i));
            }
        }
    }

    private static int widthPx() {
        int dp = Config.width();
        if (dp <= 0) {
            return 0;
        }
        try {
            return Math.round(dp * Resources.getSystem().getDisplayMetrics().density);
        } catch (Throwable t) {
            return 0;
        }
    }

    private static String songTitle() {
        if (NowPlaying.title != null && !NowPlaying.title.isEmpty()) {
            return NowPlaying.title;
        }
        String t = Bridge.read(Bridge.K_W_TITLE);
        return t == null ? "" : t;
    }

    private static String songArtist() {
        if (NowPlaying.artist != null && !NowPlaying.artist.isEmpty()) {
            return NowPlaying.artist;
        }
        String a = Bridge.read(Bridge.K_W_ARTIST);
        return a == null ? "" : a;
    }

    private static String activePackage() {
        MediaController c = controller;
        if (c != null) {
            try {
                String p = c.getPackageName();
                if (p != null && !p.isEmpty()) {
                    return p;
                }
            } catch (Throwable ignored) {
            }
        }
        return NowPlaying.pkg == null ? "" : NowPlaying.pkg;
    }

    private static boolean isLyricText(String t, String line, String next) {
        if (t == null || t.isEmpty()) {
            return false;
        }
        String s = t.trim();
        if (s.isEmpty()) {
            return false;
        }
        if (s.equals(line.trim()) || s.equals(next.trim())) {
            return true;
        }
        Lrc lrc = NowPlaying.lrc;
        if (lrc == null || lrc.lines == null) {
            return false;
        }
        java.util.HashSet<String> set = lyricSet;
        if (set == null || lyricSetLrc != lrc) {
            set = new java.util.HashSet<>(Math.max(16, lrc.lines.length * 2));
            for (Lrc.Line l : lrc.lines) {
                if (l != null && l.text != null) {
                    String x = l.text.trim();
                    if (!x.isEmpty()) {
                        set.add(x);
                    }
                }
            }
            lyricSet = set;
            lyricSetLrc = lrc;
        }
        return set.contains(s);
    }

    private static long widgetPosition() {
        long pos = Bridge.readLong(Bridge.K_W_POS);
        long at = Bridge.readLong(Bridge.K_W_POS_AT);
        boolean playing = Bridge.readLong(Bridge.K_W_PLAYING) == 1L;
        if (pos < 0 || at <= 0) {
            return -1L;
        }
        long age = System.currentTimeMillis() - at;
        if (age < 0 || age > 15000L) {
            return -1L;
        }
        return playing ? pos + age : pos;
    }

    private static String posSrc = "";

    private static Lrc lyricSetLrc;
    private static java.util.HashSet<String> lyricSet;
    private static long refreshGen;
    private static long clGen = -1L;
    private static long nlGen = -1L;
    private static long posGen = -1L;
    private static long posVal;
    private static String clVal = "";
    private static String nlVal = "";

    private static long linePosition() {
        long g0 = refreshGen;
        if (g0 > 0 && posGen == g0) {
            return posVal;
        }
        long v = computeLinePosition();
        if (g0 > 0) {
            posGen = g0;
            posVal = v;
        }
        return v;
    }

    private static long computeLinePosition() {
        long inApp = MetaBus.position(NowPlaying.pkg);
        if (inApp >= 0L) {
            posSrc = "app";
            return inApp;
        }
        if (SuperLyricSource.active()) {
            long p = NowPlaying.position();
            if (p > 0) {
                posSrc = "sl";
                return p;
            }
        }
        if (NowPlaying.known() && frozenTicks < 8) {
            posSrc = "ms";
            return NowPlaying.position();
        }
        long pos = widgetPosition();
        posSrc = pos >= 0 ? "widget" : "ms2";
        if (pos < 0) {
            pos = NowPlaying.position();
        }
        return pos;
    }

    private static String looseA = "\u0001";
    private static String looseB = "\u0001";
    private static boolean looseResult;

    private static String looseOf(String s) {
        return LOOSE.matcher(s).replaceAll("").toLowerCase();
    }

    private static boolean loosely(String a, String b) {
        String x0 = a == null ? "" : a;
        String y0 = b == null ? "" : b;
        if (looseA.equals(x0) && looseB.equals(y0)) {
            return looseResult;
        }
        String x = looseOf(x0);
        String y = looseOf(y0);
        boolean r = !x.isEmpty() && !y.isEmpty() && (x.contains(y) || y.contains(x));
        looseA = x0;
        looseB = y0;
        looseResult = r;
        return r;
    }

    private static String currentLine() {
        long g0 = refreshGen;
        if (g0 > 0 && clGen == g0) {
            return clVal;
        }
        String v = computeCurrentLine();
        if (g0 > 0) {
            clGen = g0;
            clVal = v;
        }
        return v;
    }

    private static String computeCurrentLine() {
        Lrc lrc = NowPlaying.lrc;
        long pos = linePosition();
        if (lrc != null && pos >= 0) {
            Lrc.Line line = lrc.at(pos);
            if (line != null && line.text != null && !line.text.isEmpty()) {
                return line.text;
            }
        }
        String live = WidgetLrc.line();
        if (!live.isEmpty()) {
            return live;
        }
        long at = Bridge.readLong(Bridge.K_WLINE_STAMP);
        if (at > 0 && System.currentTimeMillis() - at < 8000L) {
            String v = Bridge.read(Bridge.K_WLINE);
            return v == null ? "" : v;
        }
        return "";
    }

    private static String nextLine() {
        long g0 = refreshGen;
        if (g0 > 0 && nlGen == g0) {
            return nlVal;
        }
        String v = computeNextLine();
        if (g0 > 0) {
            nlGen = g0;
            nlVal = v;
        }
        return v;
    }

    private static String computeNextLine() {
        Lrc lrc = NowPlaying.lrc;
        long pos = linePosition();
        if (lrc == null || pos <= 0) {
            return "";
        }
        int i = lrc.indexAt(pos);
        if (i < 0 || i + 1 >= lrc.lines.length) {
            return "";
        }
        String s = lrc.lines[i + 1].text;
        return s == null ? "" : s;
    }

    private static void tick() {
        try {
            MediaController c = controller;
            if (c != null) {
                try {
                    PlaybackState ps = c.getPlaybackState();
                    if (ps != null) {
                        NowPlaying.state(ps);
                    }
                } catch (Throwable ignored) {
                }
            }
            boolean superLyric = SuperLyricSource.active();
            boolean srcSl = superLyric;
            if (!superLyric) {
                superLyric = SuperLyricSource.poll();
            }
            if (superLyric && NowPlaying.lrc == null) {
                Lrc cached = SuperLyricSource.cachedLrc();
                if (cached != null) {
                    NowPlaying.lrc = cached;
                }
            }
            if (!superLyric) {
                long stamp = Bridge.readLong(Bridge.K_LRC_STAMP);
                long mtime = Bridge.lrcFileTime();
                if (mtime > lrcStamp) {
                    stamp = Math.max(stamp, mtime);
                }
                if (NowPlaying.lrc == null || stamp > lrcStamp) {
                    String raw = Bridge.read(Bridge.K_LRC);
                    if (raw.isEmpty()) {
                        raw = Bridge.readLrcFile();
                    }
                    if (!raw.isEmpty()) {
                        Lrc l = WidgetLrc.parse(raw);
                        if (l != null) {
                            NowPlaying.lrc = l;
                            lrcStamp = stamp;
                        }
                    }
                }
            }
            long sNow = System.currentTimeMillis();
            if (sNow - lastSrcLog > 30000L) {
                lastSrcLog = sNow;
                Lrc cur = NowPlaying.lrc;
                Dump.line("LRC src=" + (srcSl ? "sl" : "widget") + " n=" + (cur == null ? 0 : cur.lines.length)
                    + " title=[" + shortOf(NowPlaying.title) + "]");
            }
            refresh();
            diag();
            if (SystemClock.elapsedRealtime() - lastFlushTick > 2000L) {
                lastFlushTick = SystemClock.elapsedRealtime();
                Logx.flush();
            }
        } catch (Throwable t) {
            Logx.e("island tick failed", t);
            String st = android.util.Log.getStackTraceString(t);
            if (st.length() > 700) {
                st = st.substring(0, 700);
            }
            Dump.line("TICK FAIL " + st.replace("\n", " < "));
        }
        MAIN.postDelayed(IslandProcessHooks::tick, 300);
    }

    private static void diag() {
        long now = System.currentTimeMillis();
        long pos = NowPlaying.position();
        if (NowPlaying.stateCode() == PlaybackState.STATE_PLAYING) {
            if (pos == lastDiagPos) {
                frozenTicks++;
            } else {
                frozenTicks = 0;
            }
        }
        lastDiagPos = pos;
        if (now - lastDiag < 10000L) {
            return;
        }
        lastDiag = now;
        String ctl = "";
        try {
            MediaController c = controller;
            ctl = c == null ? "none" : c.getPackageName();
        } catch (Throwable ignored) {
        }
        Lrc lrc = NowPlaying.lrc;
        Logx.i("diag pos=" + pos + " state=" + NowPlaying.stateCode() + " frozen=" + frozenTicks
                + " lrc=" + (lrc == null ? 0 : lrc.lines.length)
                + " line=" + shortOf(currentLine()) + " title=" + shortOf(NowPlaying.title)
                + " ctl=" + ctl + " slots=" + LEFT.size() + "/" + RIGHT.size());
    }

    private static String shortOf(String s) {
        if (s == null) {
            return "";
        }
        return s.length() > 32 ? s.substring(0, 32) : s;
    }
}
