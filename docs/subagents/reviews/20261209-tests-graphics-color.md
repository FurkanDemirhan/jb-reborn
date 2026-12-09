# block-writer — ok

GraphicsColorTests covers Color constants, component extraction, parseColor, HSV conversion (JNI), the API 21+ sRGB value class (valueOf/toArgb/pack/luminance/getComponent(s)) and long-packed color accessors.

### questions
- Should failing stubs such as Color.valueOf(float,float,float) returning null be tested as known deviations, or excluded like this file does?
