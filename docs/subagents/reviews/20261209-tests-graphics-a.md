# block-writer — ok

GraphicsTests covers Color (packed ints, parse, HSV, sRGB Color value class, pack/luminance), Path (bounds, rect/oval/circle/arc/round-rect overloads, arcTo, offset, transform, set, op, approximate of an empty path), Matrix (mapPoints/mapRect/invert/setRectToRect/preConcat/postConcat order/values/mapRadius), Rect/RectF/Region, Paint (defaults, flags, stroke, text size/color/locale, letter/word spacing, font features, long shadow layer, measure/break/widths/bounds/metrics/text path/fill path/hasGlyph, set() copy, reset, color filter), off-screen Bitmap/Canvas drawing and PNG/JPEG compress+decode, Insets (of/add/subtract/max/min/Parcelable/equals) and Outline (rect, round rect, oval, alpha, offset, copy, setEmpty).

### questions
- Do you want tests that are expected to fail on the current stubs (shadow layer getters, Paint.set letter spacing, Path.approximate non-empty, Color.valueOf(float,float,float)) kept, or filtered out of the run?
