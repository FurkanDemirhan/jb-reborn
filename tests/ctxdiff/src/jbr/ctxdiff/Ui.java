package jbr.ctxdiff;

import android.content.Context;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.text.*;
import android.text.InputFilter;
import android.text.style.ForegroundColorSpan;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

final class Ui {
    static int ms(int size, int mode) { return View.MeasureSpec.makeMeasureSpec(size, mode); }
    static final int EX = View.MeasureSpec.EXACTLY, AT = View.MeasureSpec.AT_MOST, UN = View.MeasureSpec.UNSPECIFIED;
    static String wh(View v) { return v.getMeasuredWidth() + "x" + v.getMeasuredHeight(); }

    /** records the specs it gets */
    static final class Spy extends View {
        final StringBuilder seen = new StringBuilder();
        Spy(Context c) { super(c); }
        @Override protected void onMeasure(int w, int h) {
            seen.append("(" + "UEA".charAt(View.MeasureSpec.getMode(w) == UN ? 0 : View.MeasureSpec.getMode(w) == EX ? 1 : 2) + View.MeasureSpec.getSize(w) + "," + "UEA".charAt(View.MeasureSpec.getMode(h) == UN ? 0 : View.MeasureSpec.getMode(h) == EX ? 1 : 2) + View.MeasureSpec.getSize(h) + ")");
            setMeasuredDimension(10, 10);
        }
    }

    private static String measure(ViewGroup p, int w, int h) { p.measure(w, h); p.layout(0, 0, p.getMeasuredWidth(), p.getMeasuredHeight()); return wh(p); }

    static void views(final Main act) throws Throwable {
        final Context c = Ctx.fixed(act, "en");
        final String[] widgets = { "View", "TextView", "EditText", "Button", "ImageView", "CheckBox", "RadioButton", "Switch", "ToggleButton", "SeekBar", "ProgressBar", "RatingBar", "Spinner", "ListView", "GridView", "ScrollView", "HorizontalScrollView", "LinearLayout", "RelativeLayout", "FrameLayout", "Toolbar", "SearchView", "NumberPicker", "DatePicker", "TimePicker", "CalendarView", "AutoCompleteTextView", "Space", "TextClock", "Chronometer", "ImageButton", "RadioGroup", "TabHost", "ViewFlipper", "ActionMenuView", "SurfaceView", "TextureView", "VideoView", "ViewAnimator", "Magnifier" };
        for (final String w : widgets) {
            if (w.equals("Magnifier")) continue;
            final String n = (w.equals("View") || w.equals("SurfaceView") || w.equals("TextureView") ? "android.view." : "android.widget.") + w;
            L.m("new " + w, new L.C() { public Object get() throws Exception {
                View v = (View) Class.forName(n).getConstructor(Context.class).newInstance(c);
                v.measure(ms(300, AT), ms(400, AT));
                return "ok focusable=" + v.isFocusable() + " clickable=" + v.isClickable() + " bg=" + (v.getBackground() != null) + " a11y=" + v.getImportantForAccessibility() + " autofill=" + v.getAutofillType() + " name=" + v.getAccessibilityClassName().toString().replace("android.widget.", "").replace("android.view.", "") + " focusHl=" + v.getDefaultFocusHighlightEnabled() + " forceDark=" + v.isForceDarkAllowed(); } });
        }
        L.m("generateViewId", new L.C() { public Object get() { return View.generateViewId() != View.generateViewId(); } });
        L.m("LinearLayout weights", new L.C() { public Object get() { LinearLayout l = new LinearLayout(c); View a = new View(c), b = new View(c); l.addView(a, new LinearLayout.LayoutParams(0, 10, 1)); l.addView(b, new LinearLayout.LayoutParams(0, 10, 2)); return measure(l, ms(301, EX), ms(50, EX)) + " " + wh(a) + " " + wh(b); } });
        L.m("weights negative space", new L.C() { public Object get() { LinearLayout l = new LinearLayout(c); View a = new View(c), b = new View(c); l.addView(a, new LinearLayout.LayoutParams(200, 10, 1)); l.addView(b, new LinearLayout.LayoutParams(200, 10, 1)); return measure(l, ms(300, EX), ms(50, EX)) + " " + wh(a) + " " + wh(b); } });
        L.m("vertical weight in wrap", new L.C() { public Object get() { LinearLayout l = new LinearLayout(c); l.setOrientation(1); View a = new View(c); l.addView(a, new LinearLayout.LayoutParams(10, 0, 1)); return measure(l, ms(300, AT), ms(500, AT)) + " " + wh(a); } });
        L.m("match_parent in wrap LinearLayout", new L.C() { public Object get() { LinearLayout l = new LinearLayout(c); l.setOrientation(1); Spy s = new Spy(c); l.addView(s, -1, -1); Spy t = new Spy(c); l.addView(t, 20, 30); return measure(l, ms(300, AT), ms(500, AT)) + " " + s.seen + " " + t.seen; } });
        L.m("FrameLayout wrap specs", new L.C() { public Object get() { FrameLayout l = new FrameLayout(c); Spy s = new Spy(c); l.addView(s, -2, -2); Spy t = new Spy(c); l.addView(t, -1, -1); l.setPadding(1, 2, 3, 4); return measure(l, ms(300, AT), ms(500, AT)) + " " + s.seen + " " + t.seen; } });
        L.m("ScrollView child spec", new L.C() { public Object get() { ScrollView l = new ScrollView(c); Spy s = new Spy(c); l.addView(s, -1, -2); return measure(l, ms(300, EX), ms(500, EX)) + " " + s.seen; } });
        L.m("ScrollView fillViewport", new L.C() { public Object get() { ScrollView l = new ScrollView(c); l.setFillViewport(true); View s = new View(c); l.addView(s, new FrameLayout.LayoutParams(-1, -2)); return measure(l, ms(300, EX), ms(500, EX)) + " " + wh(s); } });
        L.m("RelativeLayout rules", new L.C() { public Object get() { RelativeLayout l = new RelativeLayout(c); View a = new View(c); a.setId(1); View b = new View(c); RelativeLayout.LayoutParams p = new RelativeLayout.LayoutParams(20, 20); p.addRule(RelativeLayout.ALIGN_PARENT_END); p.setMarginEnd(5); l.addView(a, p); RelativeLayout.LayoutParams q = new RelativeLayout.LayoutParams(-1, 10); q.addRule(RelativeLayout.BELOW, 1); q.addRule(RelativeLayout.START_OF, 1); l.addView(b, q); return measure(l, ms(300, EX), ms(500, AT)) + " a=" + a.getLeft() + "," + a.getTop() + " b=" + b.getLeft() + "," + b.getTop() + " " + wh(b); } });
        L.m("RelativeLayout wrap centerInParent", new L.C() { public Object get() { RelativeLayout l = new RelativeLayout(c); View a = new View(c); RelativeLayout.LayoutParams p = new RelativeLayout.LayoutParams(20, 20); p.addRule(RelativeLayout.CENTER_IN_PARENT); l.addView(a, p); return measure(l, ms(300, AT), ms(500, AT)) + " " + a.getLeft() + "," + a.getTop(); } });
        L.m("GridLayout", new L.C() { public Object get() { GridLayout l = new GridLayout(c); l.setColumnCount(2); View a = new View(c), b = new View(c), d = new View(c); l.addView(a, new GridLayout.LayoutParams(GridLayout.spec(0), GridLayout.spec(0, 1f))); l.addView(b, new GridLayout.LayoutParams(GridLayout.spec(0), GridLayout.spec(1, 2f))); GridLayout.LayoutParams p = new GridLayout.LayoutParams(); p.width = 50; p.height = 20; l.addView(d, p); return measure(l, ms(300, EX), ms(500, AT)) + " " + a.getWidth() + " " + b.getWidth() + " " + d.getTop(); } });
        L.m("generateLayoutParams", new L.C() { public Object get() { LinearLayout l = new LinearLayout(c); View v = new View(c); l.addView(v, new ViewGroup.LayoutParams(5, 6)); FrameLayout f = new FrameLayout(c); View w = new View(c); f.addView(w, new LinearLayout.LayoutParams(5, 6)); View x = new View(c); f.addView(x); return L.cls(v.getLayoutParams()).replaceAll(".*\\.", "") + " " + L.cls(w.getLayoutParams()).replaceAll(".*\\.", "") + " " + x.getLayoutParams().width; } });
        L.m("addView with parent", new L.C() { public Object get() { FrameLayout f = new FrameLayout(c), g = new FrameLayout(c); View v = new View(c); f.addView(v); g.addView(v); return "ok"; } });
        L.m("resolveSizeAndState", new L.C() { public Object get() { return View.resolveSizeAndState(100, ms(50, AT), 0) + " " + View.resolveSize(100, ms(50, UN)) + " " + ViewGroup.getChildMeasureSpec(ms(100, UN), 0, -1) + " " + ViewGroup.getChildMeasureSpec(ms(100, UN), 10, -2); } });
        L.m("elevation/translationZ/outline", new L.C() { public Object get() { View v = new View(c); v.setElevation(3); v.setTranslationZ(1); v.setClipToOutline(true); return v.getZ() + " " + v.getClipToOutline() + " " + (v.getOutlineProvider() == ViewOutlineProvider.BACKGROUND); } });
        L.m("state after detach", new L.C() { public Object get() { View v = new View(c); return v.isAttachedToWindow() + " " + v.isLaidOut() + " " + v.isInLayout() + " " + v.getRootWindowInsets(); } });
        L.m("insets dispatch", new L.C() { public Object get() {
            final StringBuilder b = new StringBuilder();
            FrameLayout root = new FrameLayout(c); final View a = new View(c), d = new View(c); root.addView(a); root.addView(d);
            View.OnApplyWindowInsetsListener consume = new View.OnApplyWindowInsetsListener() { public WindowInsets onApplyWindowInsets(View v, WindowInsets i) { b.append("A:" + i.getSystemWindowInsetTop() + " "); return i.consumeSystemWindowInsets(); } };
            View.OnApplyWindowInsetsListener watch = new View.OnApplyWindowInsetsListener() { public WindowInsets onApplyWindowInsets(View v, WindowInsets i) { b.append("B:" + i.getSystemWindowInsetTop() + " "); return i; } };
            a.setOnApplyWindowInsetsListener(consume); d.setOnApplyWindowInsetsListener(watch);
            WindowInsets in = new WindowInsets.Builder().setSystemWindowInsets(android.graphics.Insets.of(1, 2, 3, 4)).build();
            WindowInsets out = root.dispatchApplyWindowInsets(in);
            b.append("consumed=" + out.isConsumed() + " has=" + in.hasSystemWindowInsets() + " replaced=" + in.replaceSystemWindowInsets(5, 6, 7, 8).getSystemWindowInsetBottom());
            return b; } });
        L.m("insets fitsSystemWindows", new L.C() { public Object get() { FrameLayout f = new FrameLayout(c); f.setFitsSystemWindows(true); f.setPadding(9, 9, 9, 9); WindowInsets out = f.dispatchApplyWindowInsets(new WindowInsets.Builder().setSystemWindowInsets(android.graphics.Insets.of(1, 2, 3, 4)).build()); return f.getPaddingLeft() + " " + f.getPaddingTop() + " " + f.getPaddingBottom() + " consumed=" + out.isConsumed(); } });
        L.m("onApplyWindowInsets override", new L.C() { public Object get() { final StringBuilder b = new StringBuilder(); LinearLayout l = new LinearLayout(c) { @Override public WindowInsets onApplyWindowInsets(WindowInsets i) { b.append("o:" + i.getSystemWindowInsetTop()); return super.onApplyWindowInsets(i); } }; l.dispatchApplyWindowInsets(new WindowInsets.Builder().setSystemWindowInsets(android.graphics.Insets.of(1, 2, 3, 4)).build()); return b; } });
        L.t("attached insets", new L.C() { public Object get() throws Throwable {
            final CountDownLatch l = new CountDownLatch(1); final StringBuilder b = new StringBuilder(); final View[] v = new View[1];
            L.onMain(new L.C() { public Object get() { FrameLayout f = new FrameLayout(Main.self); f.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() { public WindowInsets onApplyWindowInsets(View x, WindowInsets i) { if (l.getCount() > 0) b.append("top>0=" + (i.getSystemWindowInsetTop() > 0) + " stable>0=" + (i.getStableInsetTop() > 0) + " tappable>=0"); l.countDown(); return i; } }); v[0] = f; Main.self.setContentView(f); return null; } });
            l.await(3, TimeUnit.SECONDS); Thread.sleep(300);
            return b + " | " + L.onMain(new L.C() { public Object get() { WindowInsets i = v[0].getRootWindowInsets(); return "root=" + (i != null) + " attached=" + v[0].isAttachedToWindow() + " laidOut=" + v[0].isLaidOut() + " token=" + (v[0].getWindowToken() != null) + " display=" + (v[0].getDisplay() != null) + " sysuiStable=" + (i != null && i.getStableInsetTop() >= 0); } }); } });
        L.t("layout fullscreen insets", new L.C() { public Object get() throws Throwable {
            final View[] v = new View[1];
            L.onMain(new L.C() { public Object get() { FrameLayout f = new FrameLayout(Main.self); f.setFitsSystemWindows(true); Main.self.getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_STABLE); v[0] = f; Main.self.setContentView(f); return null; } });
            Thread.sleep(1000);
            Object r = L.onMain(new L.C() { public Object get() { String s = "padTop>0=" + (v[0].getPaddingTop() > 0); Main.self.getWindow().getDecorView().setSystemUiVisibility(0); return s; } }); return r; } });
        L.t("post before attach (bg thread)", new L.C() { public Object get() throws Throwable {
            final CountDownLatch l = new CountDownLatch(1); final View v = (View) L.onMain(new L.C() { public Object get() { return new View(Main.self); } });
            boolean r = v.post(new Runnable() { public void run() { l.countDown(); } });
            boolean early = l.await(500, TimeUnit.MILLISECONDS);
            L.onMain(new L.C() { public Object get() { Main.self.setContentView(v); return null; } });
            return r + " beforeAttach=" + early + " ran=" + l.await(3, TimeUnit.SECONDS); } });
        L.t("post before attach (main)", new L.C() { public Object get() throws Throwable {
            final CountDownLatch l = new CountDownLatch(1);
            L.onMain(new L.C() { public Object get() { View v = new View(Main.self); v.post(new Runnable() { public void run() { l.countDown(); } }); Main.self.setContentView(v); return null; } });
            return l.await(3, TimeUnit.SECONDS); } });
        L.t("requestLayout during layout", new L.C() { public Object get() throws Throwable {
            final View[] v = new View[2]; final int[] n = new int[1];
            L.onMain(new L.C() { public Object get() { final View child = new View(Main.self); FrameLayout f = new FrameLayout(Main.self) { @Override protected void onLayout(boolean ch, int a, int b, int d, int e) { super.onLayout(ch, a, b, d, e); if (n[0] == 0) { child.setLayoutParams(new FrameLayout.LayoutParams(33, 33)); } n[0]++; } }; f.addView(child, 10, 10); v[0] = child; Main.self.setContentView(f); return null; } });
            Thread.sleep(800); return "w=" + v[0].getWidth() + " layouts>1=" + (n[0] > 1); } });
        L.t("preDraw/globalLayout/attach listeners", new L.C() { public Object get() throws Throwable {
            final StringBuilder b = new StringBuilder();
            L.onMain(new L.C() { public Object get() { final View v = new View(Main.self);
                v.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() { public void onViewAttachedToWindow(View x) { b.append("attach "); x.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() { public boolean onPreDraw() { b.append("preDraw "); v.getViewTreeObserver().removeOnPreDrawListener(this); return true; } });
                    x.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() { boolean done; public void onGlobalLayout() { if (!done) b.append("global "); done = true; } }); } public void onViewDetachedFromWindow(View x) { b.append("detach "); } });
                v.addOnLayoutChangeListener(new View.OnLayoutChangeListener() { public void onLayoutChange(View x, int a, int d, int e, int f, int g, int h, int i, int j) { b.append("layoutChange "); } });
                Main.self.setContentView(v); return null; } });
            Thread.sleep(800); L.onMain(new L.C() { public Object get() { Main.self.setContentView(new View(Main.self)); return null; } }); return b; } });
        L.t("touch delegate / performClick", new L.C() { public Object get() throws Throwable { return L.onMain(new L.C() { public Object get() { View v = new View(c); final StringBuilder b = new StringBuilder(); v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { b.append("click "); } }); v.setContextClickable(true); v.setOnContextClickListener(null); b.append(v.performClick() + " " + v.hasOnClickListeners() + " " + v.callOnClick()); return b; } }); } });
        L.t("Toast", new L.C() { public Object get() throws Throwable { return L.onMain(new L.C() { public Object get() { Toast t = Toast.makeText(Main.self, "ctxdiff", 0); String s = "view=" + (t.getView() != null); t.show(); t.cancel(); return s; } }); } });
        L.t("Toast off looper", new L.C() { public Object get() { Toast.makeText(Main.self, "x", 0); return "ok"; } });
        L.t("Dialog show/dismiss", new L.C() { public Object get() throws Throwable { return L.onMain(new L.C() { public Object get() { android.app.AlertDialog d = new android.app.AlertDialog.Builder(Main.self).setTitle("t").setMessage("m").setPositiveButton("ok", null).create(); d.create(); String s = "button=" + (d.getButton(-1) != null) + " light=" + Ctx.color(d.getContext(), android.R.attr.isLightTheme); d.show(); s += " showing=" + d.isShowing(); d.dismiss(); return s; } }); } });
        L.t("PopupWindow/PopupMenu", new L.C() { public Object get() throws Throwable { return L.onMain(new L.C() { public Object get() { View v = new View(Main.self); Main.self.setContentView(v); PopupMenu m = new PopupMenu(Main.self, v); m.getMenu().add("a"); m.getMenu().setGroupDividerEnabled(true); return m.getMenu().size() + " drag=" + (m.getDragToOpenListener() != null); } }); } });
    }

    static void text(final Main act) throws Throwable {
        final Context c = Ctx.fixed(act, "en");
        L.m("TextView measure", new L.C() { public Object get() { TextView t = new TextView(c); t.setText("Hello World Hello World Hello World"); t.setTextSize(0, 20); t.measure(ms(100, AT), ms(0, UN)); int n = t.getLineCount(); t.measure(ms(0, UN), ms(0, UN)); return "wrapLines>1=" + (n > 1) + " oneLine=" + (t.getLineCount() == 1) + " h>20=" + (t.getMeasuredHeight() > 20) + " baseline>0=" + (t.getBaseline() > 0); } });
        L.m("TextView empty height", new L.C() { public Object get() { TextView t = new TextView(c); t.setTextSize(0, 20); t.measure(ms(100, EX), ms(0, UN)); return "h>0=" + (t.getMeasuredHeight() > 0) + " lines=" + t.getLineCount() + " layout=" + (t.getLayout() != null); } });
        L.m("TextView defaults", new L.C() { public Object get() { TextView t = new TextView(c); return t.getBreakStrategy() + " " + t.getHyphenationFrequency() + " fontPad=" + t.getIncludeFontPadding() + " size=" + t.getTextSize() + " color=" + Integer.toHexString(t.getCurrentTextColor()) + " gravity=" + t.getGravity() + " dir=" + t.getTextDirection() + " lh>=size=" + (t.getLineHeight() >= t.getTextSize()) + " fallback=" + t.isFallbackLineSpacing() + " maxW>0=" + (t.getMaxWidth() > 0) + " textCls=" + L.cls(t.getText()).replaceAll(".*\\.", ""); } });
        L.m("setText types", new L.C() { public Object get() { TextView t = new TextView(c); SpannableString s = new SpannableString("abc"); s.setSpan(new ForegroundColorSpan(-1), 0, 1, 0); t.setText(s); String a = L.cls(t.getText()).replaceAll(".*\\.", ""); t.setText("x", TextView.BufferType.EDITABLE); String b = L.cls(t.getText()).replaceAll(".*\\.", ""); t.setText((CharSequence) null); return a + " " + b + " [" + t.getText() + "] " + t.length(); } });
        L.m("setText(int 5)", new L.C() { public Object get() { TextView t = new TextView(c); t.setText(5); return t.getText(); } });
        L.m("ellipsize end", new L.C() { public Object get() { TextView t = new TextView(c); t.setSingleLine(); t.setEllipsize(TextUtils.TruncateAt.END); t.setText("aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"); t.measure(ms(60, EX), ms(0, UN)); t.layout(0, 0, 60, t.getMeasuredHeight()); return (t.getLayout().getEllipsisCount(0) > 0) + " " + t.getLineCount(); } });
        L.m("maxLines ellipsis", new L.C() { public Object get() { TextView t = new TextView(c); t.setMaxLines(2); t.setEllipsize(TextUtils.TruncateAt.END); t.setText("aaaa bbbb cccc dddd eeee ffff gggg hhhh iiii jjjj"); t.setTextSize(0, 20); t.measure(ms(60, EX), ms(0, UN)); t.layout(0, 0, 60, t.getMeasuredHeight()); Layout l = t.getLayout(); return t.getLineCount() + ">=2 ellipsis=" + (l.getEllipsisCount(1) > 0); } });
        L.m("autosize", new L.C() { public Object get() { TextView t = new TextView(c); t.setText("abc"); t.setAutoSizeTextTypeUniformWithConfiguration(10, 40, 2, 0); t.setLayoutParams(new ViewGroup.LayoutParams(200, 100)); t.measure(ms(200, EX), ms(100, EX)); t.layout(0, 0, 200, 100); t.measure(ms(200, EX), ms(100, EX)); return (t.getTextSize() > 14) + " type=" + t.getAutoSizeTextType(); } });
        L.m("setLineHeight/baselines", new L.C() { public Object get() { TextView t = new TextView(c); t.setTextSize(0, 20); t.setLineHeight(40); t.setText("a\nb"); t.setFirstBaselineToTopHeight(50); t.measure(ms(200, AT), ms(0, UN)); return t.getLineHeight() + " " + t.getFirstBaselineToTopHeight() + " " + (t.getMeasuredHeight() >= 80); } });
        L.m("TextView appearance", new L.C() { public Object get() { TextView t = new TextView(c); t.setTextAppearance(android.R.style.TextAppearance_Material_Title); return t.getTextSize() + " " + (t.getTypeface() != null); } });
        L.m("Linkify/movement", new L.C() { public Object get() { TextView t = new TextView(c); t.setAutoLinkMask(android.text.util.Linkify.ALL); t.setText("see http://a.example.com now"); return t.getUrls().length + " " + L.cls(t.getMovementMethod()).replaceAll(".*\\.", ""); } });
        L.m("precomputed", new L.C() { public Object get() { TextView t = new TextView(c); PrecomputedText p = PrecomputedText.create("abc", t.getTextMetricsParams()); t.setText(p); return t.getText(); } });
        L.m("EditText selection", new L.C() { public Object get() { EditText e = new EditText(c); e.setText("hello"); int a = e.getSelectionStart(); e.setSelection(2); e.getText().insert(2, "X"); String s = e.getText() + " " + a + " " + e.getSelectionStart() + " " + L.cls(e.getText()).replaceAll(".*\\.", ""); try { e.setSelection(99); s += " sel99=ok"; } catch (IndexOutOfBoundsException x) { s += " sel99=!IOOBE"; } return s; } });
        L.m("LengthFilter", new L.C() { public Object get() { EditText e = new EditText(c); e.setFilters(new InputFilter[] { new InputFilter.LengthFilter(3) }); e.setText("abcdef"); String a = e.getText().toString(); e.setText("ab\ud83d\ude00"); return a + " " + e.length(); } });
        L.m("password transform", new L.C() { public Object get() { EditText e = new EditText(c); e.setInputType(0x81); e.setText("ab"); e.measure(ms(200, EX), ms(0, UN)); return e.getInputType() + " " + L.cls(e.getTransformationMethod()).replaceAll(".*\\.", "") + " " + e.getLayout().getText(); } });
        L.m("InputConnection", new L.C() { public Object get() { EditText e = new EditText(c); e.setInputType(1); EditorInfo i = new EditorInfo(); InputConnection x = e.onCreateInputConnection(i); x.commitText("ab cd", 1); x.deleteSurroundingText(1, 0); x.setComposingText("z", 1); x.finishComposingText(); String s = e.getText() + " before=" + x.getTextBeforeCursor(10, 0) + " type=" + i.inputType + " ime=" + Integer.toHexString(i.imeOptions) + " sel=" + i.initialSelStart + " caps=" + x.getCursorCapsMode(0x4000) + " cp=" + x.deleteSurroundingTextInCodePoints(1, 0) + " " + e.getText(); return s; } });
        L.m("TextWatcher order", new L.C() { public Object get() { EditText e = new EditText(c); final StringBuilder b = new StringBuilder(); e.addTextChangedListener(new TextWatcher() { public void beforeTextChanged(CharSequence s, int a, int d, int f) { b.append("before " + a + d + f + " "); } public void onTextChanged(CharSequence s, int a, int d, int f) { b.append("on " + a + d + f + " "); } public void afterTextChanged(Editable s) { b.append("after "); } }); e.setText("ab"); e.getText().append("c"); return b; } });

        final TextPaint p = new TextPaint(Paint.ANTI_ALIAS_FLAG); p.setTextSize(20); p.setTypeface(Typeface.MONOSPACE);
        final float w5 = p.measureText("aaaa ");
        L.t("measureText empty/null", new L.C() { public Object get() { return p.measureText("") + " " + p.measureText("abc", 1, 1); } });
        L.t("measureText(null)", new L.C() { public Object get() { return p.measureText((String) null); } });
        L.t("breakText", new L.C() { public Object get() { float[] m = new float[1]; int n = p.breakText("abcdefgh", true, p.measureText("abc"), m); int e = p.breakText("\ud83d\ude00\ud83d\ude00", true, p.measureText("\ud83d\ude00") * 1.5f, null); return n + " " + (m[0] > 0) + " emoji=" + e; } });
        L.t("getTextBounds", new L.C() { public Object get() { Rect r = new Rect(); p.getTextBounds("Ag", 0, 2, r); return (r.width() > 0) + " " + (r.top < 0) + " " + (r.bottom > 0); } });
        L.t("fontMetrics", new L.C() { public Object get() { Paint.FontMetricsInt m = p.getFontMetricsInt(); return (m.ascent < 0) + " " + (m.descent > 0) + " " + (m.top <= m.ascent) + " " + (p.getFontSpacing() > 0); } });
        L.t("hasGlyph", new L.C() { public Object get() { return p.hasGlyph("a") + " " + p.hasGlyph("\ud83d\ude00") + " " + p.hasGlyph("\ud83e\udd70") + " " + p.hasGlyph("\ud83c\uddee\ud83c\uddf3") + " " + p.hasGlyph("\uffff") + " " + p.hasGlyph("\u4e2d"); } });
        L.t("emoji width", new L.C() { public Object get() { float one = p.measureText("\ud83d\ude00"); return (one > 0) + " zwj<=2=" + (p.measureText("\ud83d\udc68\u200d\ud83d\udc69\u200d\ud83d\udc67") <= one * 2) + " tone<=1.5=" + (p.measureText("\ud83d\udc4d\ud83c\udffd") <= one * 1.5f); } });
        L.t("getRunAdvance/offset", new L.C() { public Object get() { return (p.getRunAdvance("abc", 0, 3, 0, 3, false, 2) > 0) + " " + p.getOffsetForAdvance("abc", 0, 3, 0, 3, false, p.measureText("ab")) + " " + p.getTextRunCursor("abc", 0, 3, false, 1, Paint.CURSOR_AFTER); } });
        L.t("StaticLayout", new L.C() { public Object get() { String s = "aaaa bbbb cccc dddd"; StaticLayout l = StaticLayout.Builder.obtain(s, 0, s.length(), p, (int) (w5 * 2 + 1)).build(); StringBuilder b = new StringBuilder("lines=" + l.getLineCount()); for (int i = 0; i < l.getLineCount(); i++) b.append(" " + l.getLineStart(i) + "-" + l.getLineEnd(i) + "/" + l.getLineVisibleEnd(i)); return b + " h=" + (l.getHeight() == l.getLineBottom(l.getLineCount() - 1)) + " maxW=" + (l.getLineWidth(0) <= l.getWidth()) + " off=" + l.getOffsetForHorizontal(0, 0) + " line=" + l.getLineForOffset(11); } });
        L.t("StaticLayout maxLines", new L.C() { public Object get() { String s = "aaaa bbbb cccc dddd"; StaticLayout l = StaticLayout.Builder.obtain(s, 0, s.length(), p, (int) (w5 + 1)).setMaxLines(2).setEllipsize(TextUtils.TruncateAt.END).build(); return l.getLineCount() + " " + l.getEllipsisStart(1) + " " + (l.getEllipsisCount(1) > 0); } });
        L.t("StaticLayout empty/newline", new L.C() { public Object get() { return StaticLayout.Builder.obtain("", 0, 0, p, 100).build().getLineCount() + " " + StaticLayout.Builder.obtain("a\n", 0, 2, p, 100).build().getLineCount(); } });
        L.t("StaticLayout width 0", new L.C() { public Object get() { return StaticLayout.Builder.obtain("ab", 0, 2, p, 0).build().getLineCount(); } });
        L.t("StaticLayout old ctor", new L.C() { public Object get() { return new StaticLayout("abc", p, 100, Layout.Alignment.ALIGN_NORMAL, 1f, 0, true).getLineCount(); } });
        L.t("DynamicLayout", new L.C() { public Object get() { SpannableStringBuilder s = new SpannableStringBuilder("ab"); DynamicLayout l = DynamicLayout.Builder.obtain(s, p, 100).build(); int a = l.getLineCount(); s.append("\ncd"); return a + " " + l.getLineCount(); } });
        L.t("BoringLayout.isBoring", new L.C() { public Object get() { return (BoringLayout.isBoring("abc", p) != null) + " " + (BoringLayout.isBoring("\u05d0\u05d1", p) != null) + " " + (BoringLayout.isBoring("a\nb", p) != null); } });
        L.t("Layout.getDesiredWidth", new L.C() { public Object get() { return Math.abs(Layout.getDesiredWidth("abc", p) - p.measureText("abc")) < 1.5f; } });
        L.t("ellipsize", new L.C() { public Object get() { return TextUtils.ellipsize("abcdefgh", p, p.measureText("abcd"), TextUtils.TruncateAt.END).toString().endsWith("\u2026") + " " + TextUtils.ellipsize("abc", p, 1000, TextUtils.TruncateAt.END); } });
        L.t("Typeface.create weight", new L.C() { public Object get() { Typeface t = Typeface.create(Typeface.DEFAULT, 500, false); return t.getWeight() + " " + t.isItalic() + " " + t.isBold() + " " + (Typeface.create("sans-serif-medium", 0) != Typeface.DEFAULT) + " " + (Typeface.create("google-sans", 0) == Typeface.DEFAULT); } });
        L.t("Typeface.createFromAsset(missing)", new L.C() { public Object get() { return Typeface.createFromAsset(c.getAssets(), "nope.ttf"); } });
        L.t("Typeface.Builder(missing)", new L.C() { public Object get() { return new Typeface.Builder(c.getAssets(), "nope.ttf").build(); } });
    }

    static void webview(final Main act) throws Throwable {
        L.t("getCurrentWebViewPackage", new L.C() { public Object get() { android.content.pm.PackageInfo p = android.webkit.WebView.getCurrentWebViewPackage(); return p != null; } });
        final android.webkit.WebView[] w = new android.webkit.WebView[1];
        L.m("new WebView", new L.C() { public Object get() { w[0] = new android.webkit.WebView(Main.self); return "ok"; } });
        final String[] getters = { "getJavaScriptEnabled", "getDomStorageEnabled", "getDatabaseEnabled", "getMixedContentMode", "getAllowFileAccess", "getAllowContentAccess", "getAllowFileAccessFromFileURLs", "getAllowUniversalAccessFromFileURLs", "getMediaPlaybackRequiresUserGesture", "getTextZoom", "getDefaultTextEncodingName",
            "getLoadWithOverviewMode", "getUseWideViewPort", "getCacheMode", "getLayoutAlgorithm", "getSafeBrowsingEnabled", "getLoadsImagesAutomatically", "getBlockNetworkImage", "getBlockNetworkLoads", "getBuiltInZoomControls", "getDisplayZoomControls", "getDefaultFontSize", "getMinimumFontSize", "supportZoom", "supportMultipleWindows", "getJavaScriptCanOpenWindowsAutomatically", "getStandardFontFamily", "getForceDark", "getOffscreenPreRaster", "getDisabledActionModeMenuItems" };
        for (final String g : getters) L.m("settings." + g, new L.C() { public Object get() throws Exception { return android.webkit.WebSettings.class.getMethod(g).invoke(w[0].getSettings()); } });
        L.m("userAgent", new L.C() { public Object get() { String u = w[0].getSettings().getUserAgentString(); return u.startsWith("Mozilla/5.0 (Linux; Android") + " chrome=" + u.contains("Chrome/") + " wv=" + u.contains("; wv") + " default=" + u.equals(android.webkit.WebSettings.getDefaultUserAgent(Main.self)); } });
        L.m("webview.props", new L.C() { public Object get() { return w[0].getUrl() + " " + w[0].getProgress() + " " + w[0].canGoBack() + " client=" + (w[0].getWebViewClient() != null) + " chrome=" + w[0].getWebChromeClient() + " autofill=" + w[0].getImportantForAutofill(); } });
        L.m("CookieManager", new L.C() { public Object get() { android.webkit.CookieManager m = android.webkit.CookieManager.getInstance(); m.setCookie("https://ctxdiff.example", "a=1; Path=/"); String r = m.getCookie("https://ctxdiff.example"); return m.acceptCookie() + " 3p=" + m.acceptThirdPartyCookies(w[0]) + " " + r; } });
        L.t("evaluateJavascript", new L.C() { public Object get() throws Throwable { final CountDownLatch l = new CountDownLatch(1); final String[] r = new String[1];
            L.onMain(new L.C() { public Object get() { w[0].getSettings().setJavaScriptEnabled(true); w[0].evaluateJavascript("[typeof Promise, typeof fetch, typeof Object.entries, eval('(a?.b)===undefined')].join()", new android.webkit.ValueCallback<String>() { public void onReceiveValue(String s) { r[0] = s; l.countDown(); } }); return null; } });
            l.await(8, TimeUnit.SECONDS); return r[0]; } });
        L.t("WebView off main thread", new L.C() { public Object get() { new android.webkit.WebView(Main.self); return "ok"; } });
        L.m("destroy", new L.C() { public Object get() { w[0].destroy(); return "ok"; } });
    }
}
