package jbr.ctxdiff;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.View;

public class MyView extends View {
    public String seen;
    public MyView(Context c, AttributeSet a) {
        super(c, a);
        TypedArray t = c.obtainStyledAttributes(a, R.styleable.Custom);
        seen = t.getString(R.styleable.Custom_cText) + "/" + t.getInt(R.styleable.Custom_cEnum, -1) + "/" + t.getInt(R.styleable.Custom_cFlags, -1) + "/n=" + t.getIndexCount()
                + "/has=" + t.hasValue(R.styleable.Custom_cColor) + "/" + t.getPositionDescription().contains("all");
        t.recycle();
    }
}
