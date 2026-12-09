# block-writer — ok

Graphics self-tests in 6 classes: Color (int helpers, HSV, luminance, sRGB value class, packed longs), Path (bounds/emptiness/fill type/composition/Op), Geometry (Rect, RectF, Region, Matrix), Paint (flags, text attributes, compat state holders), Bitmap/Canvas (ARGB_8888 create/draw/copy/PNG-JPEG compress-decode), Insets/Outline. Expectations are Android 10 semantics; only values I am sure about are asserted.
