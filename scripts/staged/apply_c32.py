#!/usr/bin/env python3
"""C32 (staged): RotateDrawable without a child drawable (valid on API 23+: <rotate> + DrawableWrapper.setDrawable) — 4.2 NPE'd in
isStateful()/draw()/... (Material Files on ac3w). Null-safe child, setDrawable(Drawable), real pivot/degree accessors."""
import os, re
ROOT = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
p = ROOT + "/aosp-4.2.2/frameworks/base/graphics/java/android/graphics/drawable/RotateDrawable.java"; s = open(p).read()
if "jbr [compat API 23]: no child" in s: raise SystemExit("already applied")
R = [
 ("    public void draw(Canvas canvas) {\n        int saveCount = canvas.save();",
  "    public void draw(Canvas canvas) {\n        if (mState.mDrawable == null) return;   // jbr [compat API 23]: no child drawable (set later via setDrawable)\n        int saveCount = canvas.save();"),
 ("                | mState.mDrawable.getChangingConfigurations();", "                | (mState.mDrawable != null ? mState.mDrawable.getChangingConfigurations() : 0);"),
 ("        mState.mDrawable.setAlpha(alpha);", "        if (mState.mDrawable != null) mState.mDrawable.setAlpha(alpha);"),
 ("        mState.mDrawable.setColorFilter(cf);", "        if (mState.mDrawable != null) mState.mDrawable.setColorFilter(cf);"),
 ("        return mState.mDrawable.getOpacity();", "        return mState.mDrawable != null ? mState.mDrawable.getOpacity() : android.graphics.PixelFormat.TRANSPARENT;"),
 ("        return mState.mDrawable.getPadding(padding);", "        if (mState.mDrawable == null) { padding.set(0, 0, 0, 0); return false; }\n        return mState.mDrawable.getPadding(padding);"),
 ("        mState.mDrawable.setVisible(visible, restart);", "        if (mState.mDrawable != null) mState.mDrawable.setVisible(visible, restart);"),
 ("        return mState.mDrawable.isStateful();", "        return mState.mDrawable != null && mState.mDrawable.isStateful();"),
 ("        boolean changed = mState.mDrawable.setState(state);", "        boolean changed = mState.mDrawable != null && mState.mDrawable.setState(state);"),
 ("        mState.mDrawable.setLevel(level);", "        if (mState.mDrawable != null) mState.mDrawable.setLevel(level);"),
 ("        mState.mDrawable.setBounds(bounds.left, bounds.top,", "        if (mState.mDrawable != null) mState.mDrawable.setBounds(bounds.left, bounds.top,"),
 ("        return mState.mDrawable.getIntrinsicWidth();", "        return mState.mDrawable != null ? mState.mDrawable.getIntrinsicWidth() : -1;"),
 ("        return mState.mDrawable.getIntrinsicHeight();", "        return mState.mDrawable != null ? mState.mDrawable.getIntrinsicHeight() : -1;"),
 ("            mState.mDrawable.mutate();", "            if (mState.mDrawable != null) mState.mDrawable.mutate();"),
]
for a, b in R:
    assert a in s, a; s = s.replace(a, b, 1)
# ConstantState copy / canConstantState
s = re.sub(r"(\n(\s*)if \(source != null\) \{\n\s*if \(res != null\) \{\n\s*mDrawable = source\.mDrawable)", r"\1", s)
old = "                if (res != null) {\n                    mDrawable = source.mDrawable.getConstantState().newDrawable(res);"
if old in s:
    i = s.index(old); j = s.index("mDrawable.setCallback(owner);", i) + len("mDrawable.setCallback(owner);")
    blk = s[i:j]
    s = s[:i] + "                if (source.mDrawable != null) {   // jbr [compat API 23]: copy without a child\n" + blk + "\n                }" + s[j:]
s = s.replace("mCanConstantState = mDrawable.getConstantState() != null;", "mCanConstantState = mDrawable == null || mDrawable.getConstantState() != null;", 1)
# API 23 setDrawable + real accessors (generated block bodies)
acc = {
 "public float getFromDegrees() { return 0; }": "public float getFromDegrees() { return mState.mFromDegrees; }",
 "public float getPivotX() { return 0; }": "public float getPivotX() { return mState.mPivotX; }",
 "public float getPivotY() { return 0; }": "public float getPivotY() { return mState.mPivotY; }",
 "public float getToDegrees() { return 0; }": "public float getToDegrees() { return mState.mToDegrees; }",
 "public boolean isPivotXRelative() { return false; }": "public boolean isPivotXRelative() { return mState.mPivotXRel; }",
 "public boolean isPivotYRelative() { return false; }": "public boolean isPivotYRelative() { return mState.mPivotYRel; }",
 "public void setFromDegrees(float p0) {  }": "public void setFromDegrees(float p0) { if (mState.mFromDegrees != p0) { mState.mFromDegrees = p0; invalidateSelf(); } }",
 "public void setPivotX(float p0) {  }": "public void setPivotX(float p0) { if (mState.mPivotX != p0) { mState.mPivotX = p0; invalidateSelf(); } }",
 "public void setPivotXRelative(boolean p0) {  }": "public void setPivotXRelative(boolean p0) { if (mState.mPivotXRel != p0) { mState.mPivotXRel = p0; invalidateSelf(); } }",
 "public void setPivotY(float p0) {  }": "public void setPivotY(float p0) { if (mState.mPivotY != p0) { mState.mPivotY = p0; invalidateSelf(); } }",
 "public void setPivotYRelative(boolean p0) {  }": "public void setPivotYRelative(boolean p0) { if (mState.mPivotYRel != p0) { mState.mPivotYRel = p0; invalidateSelf(); } }",
 "public void setToDegrees(float p0) {  }": "public void setToDegrees(float p0) { if (mState.mToDegrees != p0) { mState.mToDegrees = p0; invalidateSelf(); } }",
}
for a, b in acc.items():
    assert a in s, a; s = s.replace(a, b, 1)
setd = '''    /**
     * jbr [compat API 23]: DrawableWrapper.setDrawable — the rotated child may be set (or replaced) after inflation.
     * @hide
     */
    public void setDrawable(Drawable dr) {
        if (mState.mDrawable != null) mState.mDrawable.setCallback(null);
        mState.mDrawable = dr;
        mState.mCheckedConstantState = false;
        if (dr != null) {
            dr.setCallback(this);
            dr.setVisible(isVisible(), true);
            dr.setState(getState());
            dr.setLevel(getLevel());
            dr.setBounds(getBounds());
        }
        invalidateSelf();
    }

    // jbr-stubgen begin'''
assert "    // jbr-stubgen begin" in s
if "public void setDrawable(Drawable" not in s: s = s.replace("    // jbr-stubgen begin", setd, 1)
open(p, "w").write(s); print("C32 applied")
