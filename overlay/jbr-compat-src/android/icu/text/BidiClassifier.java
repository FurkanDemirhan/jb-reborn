/* jbr [compat API 24], Android 10 behaviour: override the bidi class of code points, see Bidi.setCustomClassifier. */
package android.icu.text;

public class BidiClassifier {
    protected Object context;

    public BidiClassifier(Object context) { this.context = context; }
    public void setContext(Object context) { this.context = context; }
    public Object getContext() { return context; }
    public int classify(int c) { return Bidi.CLASS_DEFAULT; }
}
