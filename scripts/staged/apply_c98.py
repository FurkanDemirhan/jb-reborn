#!/usr/bin/env python3
"""C98: subpixel-accurate Path.op() Region fallback + real InputEvent/MotionEvent pointer helpers (docs/04 AC77).
Compose point-in-path hit testing (ia7.b) calls Path.op(shapePath, 0.01x0.01px rect, INTERSECT) for clipped
shapes with non-uniform rounded corners or custom outlines (e.g. Material3 ModalBottomSheet). Unscaled 1 px SkRegion
rasterisation collapsed 0.01 px rects to empty, swallowing all finger touch taps while DPAD worked. Centering around
the relevant bounds and scaling up to 512x preserves subpixel geometry inside SkScan's 32767 px SkFixed limits.
Also wires InputEvent.isFromSource, MotionEvent.getRawX(int)/getRawY(int), and MotionEvent.isButtonPressed(int).
Apply when no build runs; commit on jbr-dev in frameworks/base."""
import os

R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
FB = R + "/aosp-4.2.2/frameworks/base/"


def patch(path, pairs, marker):
    s = open(path).read()
    if marker in s:
        print("already:", os.path.basename(path))
        return
    for old, new in pairs:
        assert s.count(old) == 1, (os.path.basename(path), old[:70], s.count(old))
        s = s.replace(old, new)
    open(path, "w").write(s)
    print("patched:", os.path.basename(path))


patch(FB + "graphics/java/android/graphics/Path.java", [(
    """    /**
     * jbr [compat API 19]: set operations on paths.  shortcut: Skia's PathOps are not in this platform's Skia, so the result is
     * computed on a pixel grid with android.graphics.Region (boundary of the combined region) - exact for pixel-aligned
     * shapes, quantised to 1 px otherwise.  Upgrade path: native SkPathOps.
     * @hide
     */
    public boolean op(Path path, Op op) {
        return op(this, path, op);
    }

    /**
     * jbr [compat API 19]: see {@link #op(Path, Op)}.
     * @hide
     */
    public boolean op(Path path1, Path path2, Op op) {
        RectF b1 = new RectF();
        RectF b2 = new RectF();
        path1.computeBounds(b1, true);
        path2.computeBounds(b2, true);
        b1.union(b2);
        Region clip = new Region((int) Math.floor(b1.left) - 1, (int) Math.floor(b1.top) - 1,
                (int) Math.ceil(b1.right) + 1, (int) Math.ceil(b1.bottom) + 1);
        Region r1 = new Region();
        Region r2 = new Region();
        r1.setPath(path1, clip);
        r2.setPath(path2, clip);
        Region.Op rop;
        switch (op) {
            case DIFFERENCE: rop = Region.Op.DIFFERENCE; break;
            case INTERSECT: rop = Region.Op.INTERSECT; break;
            case REVERSE_DIFFERENCE: rop = Region.Op.REVERSE_DIFFERENCE; break;
            case XOR: rop = Region.Op.XOR; break;
            default: rop = Region.Op.UNION; break;
        }
        r1.op(r2, rop);
        Path out = new Path();
        r1.getBoundaryPath(out);
        set(out);
        return true;
    }""",
    """    /**
     * jbr [compat API 19]: set operations on paths.  shortcut: Skia's PathOps are not in this platform's Skia, so the result is
     * computed via centered/upscaled android.graphics.Region rasterisation so subpixel shapes (e.g. Compose point-in-path
     * 0.01x0.01px hit tests) retain subpixel precision within SkScan's fixed-point limits.  Upgrade path: native SkPathOps.
     * @hide
     */
    public boolean op(Path path, Op op) {
        return op(this, path, op);
    }

    /**
     * jbr [compat API 19]: see {@link #op(Path, Op)}.
     * @hide
     */
    public boolean op(Path path1, Path path2, Op op) {
        if (path1 == null || path2 == null || op == null) {
            return false;
        }
        RectF b1 = new RectF();
        RectF b2 = new RectF();
        path1.computeBounds(b1, true);
        path2.computeBounds(b2, true);
        boolean inv1 = path1.isInverseFillType();
        boolean inv2 = path2.isInverseFillType();

        if (op == Op.INTERSECT && !inv1 && !inv2) {
            if (path1.isEmpty() || path2.isEmpty() || !RectF.intersects(b1, b2)) {
                reset();
                return true;
            }
        }

        RectF clipF = new RectF();
        if (op == Op.INTERSECT && !inv1 && !inv2) {
            clipF.set(b1);
            clipF.intersect(b2);
        } else if (op == Op.DIFFERENCE && !inv1) {
            clipF.set(b1);
        } else if (op == Op.REVERSE_DIFFERENCE && !inv2) {
            clipF.set(b2);
        } else {
            clipF.set(b1);
            clipF.union(b2);
        }

        if (clipF.isEmpty() && !inv1 && !inv2) {
            reset();
            return true;
        }

        float ox = clipF.centerX();
        float oy = clipF.centerY();
        float span = Math.max(clipF.width(), clipF.height());
        float maxDist = Math.max(
                Math.max(Math.abs(b1.left - ox), Math.abs(b1.right - ox)),
                Math.max(Math.abs(b1.top - oy), Math.abs(b1.bottom - oy)));
        maxDist = Math.max(maxDist,
                Math.max(Math.max(Math.abs(b2.left - ox), Math.abs(b2.right - ox)),
                         Math.max(Math.abs(b2.top - oy), Math.abs(b2.bottom - oy))));
        float scale = (span > 0f) ? Math.min(512f, 16384f / span) : 1f;
        if (maxDist > 1f) {
            scale = Math.min(scale, 4000000f / maxDist);
        }
        if (scale < 1f && span <= 16384f) {
            scale = 1f;
        }

        Matrix m = new Matrix();
        m.setTranslate(-ox, -oy);
        m.postScale(scale, scale);
        Path s1 = new Path();
        Path s2 = new Path();
        path1.transform(m, s1);
        path2.transform(m, s2);

        Region clip = new Region(
                (int) Math.floor((clipF.left - ox) * scale) - 2,
                (int) Math.floor((clipF.top - oy) * scale) - 2,
                (int) Math.ceil((clipF.right - ox) * scale) + 2,
                (int) Math.ceil((clipF.bottom - oy) * scale) + 2);
        Region r1 = new Region();
        Region r2 = new Region();
        r1.setPath(s1, clip);
        r2.setPath(s2, clip);
        Region.Op rop;
        switch (op) {
            case DIFFERENCE: rop = Region.Op.DIFFERENCE; break;
            case INTERSECT: rop = Region.Op.INTERSECT; break;
            case REVERSE_DIFFERENCE: rop = Region.Op.REVERSE_DIFFERENCE; break;
            case XOR: rop = Region.Op.XOR; break;
            default: rop = Region.Op.UNION; break;
        }
        r1.op(r2, rop);
        Path out = new Path();
        r1.getBoundaryPath(out);
        if (!out.isEmpty()) {
            Matrix inv = new Matrix();
            inv.setScale(1f / scale, 1f / scale);
            inv.postTranslate(ox, oy);
            out.transform(inv);
        }
        set(out);
        return true;
    }""",
)], "centered/upscaled android.graphics.Region")

patch(FB + "core/java/android/view/InputEvent.java", [(
    """    /**
     * jbr [compat stub]: API 18-29 method, default behaviour only.
     * @hide
     */
    public boolean isFromSource(int p0) { return false; }""",
    """    /**
     * jbr [compat API 18]: report whether the input event originated from {@code source}.
     * @hide
     */
    public boolean isFromSource(int source) { return (getSource() & source) == source; }""",
)], "jbr [compat API 18]")

patch(FB + "core/java/android/view/MotionEvent.java", [(
    """    /**
     * jbr [compat stub]: API 18-29 method, default behaviour only.
     * @hide
     */
    public float getRawX(int p0) { return 0; }
    /**
     * jbr [compat stub]: API 18-29 method, default behaviour only.
     * @hide
     */
    public float getRawY(int p0) { return 0; }
    /**
     * jbr [compat stub]: API 18-29 method, default behaviour only.
     * @hide
     */
    public boolean isButtonPressed(int p0) { return false; }""",
    """    /**
     * jbr [compat API 29]: return raw X coordinate for the given pointer index.
     * @hide
     */
    public float getRawX(int pointerIndex) {
        return nativeGetRawAxisValue(mNativePtr, AXIS_X, pointerIndex, HISTORY_CURRENT);
    }
    /**
     * jbr [compat API 29]: return raw Y coordinate for the given pointer index.
     * @hide
     */
    public float getRawY(int pointerIndex) {
        return nativeGetRawAxisValue(mNativePtr, AXIS_Y, pointerIndex, HISTORY_CURRENT);
    }
    /**
     * jbr [compat API 21]: return whether {@code button} is currently pressed.
     * @hide
     */
    public boolean isButtonPressed(int button) {
        return button != 0 && (getButtonState() & button) == button;
    }""",
)], "jbr [compat API 21]")
