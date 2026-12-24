package com.jbr.selftest.tests;

import android.app.assist.AssistStructure;
import android.content.Context;
import android.os.Looper;
import android.os.Parcel;
import android.os.Parcelable;
import android.provider.Settings;
import android.service.autofill.Dataset;
import android.service.autofill.FillResponse;
import android.service.autofill.SaveInfo;
import android.text.InputType;
import android.view.View;
import android.view.autofill.AutofillId;
import android.view.autofill.AutofillManager;
import android.view.autofill.AutofillValue;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RemoteViews;
import android.widget.TextView;

import java.lang.reflect.Method;
import java.util.regex.Pattern;

import static com.jbr.selftest.JbrCheck.*;

/** jbr [compat API 26]: the autofill pieces that work without a window. The popup and dialog need the demo apps. */
public class AutofillTests {
    private static Context sSystem;

    private static Context context() throws Exception {
        if (sSystem == null) {
            if (Looper.getMainLooper() == null) Looper.prepareMainLooper();
            Class<?> at = Class.forName("android.app.ActivityThread");
            sSystem = (Context) at.getMethod("getSystemContext").invoke(at.getMethod("systemMain").invoke(null));
        }
        return sSystem;
    }

    private static <T extends Parcelable> T copy(T in) {
        Parcel parcel = Parcel.obtain();
        parcel.writeParcelable(in, 0);
        parcel.setDataPosition(0);
        T out = parcel.readParcelable(null);
        parcel.recycle();
        return out;
    }

    public void testServiceIsThereAndOffByDefault() throws Exception {
        AutofillManager manager = (AutofillManager) context().getSystemService("autofill");
        assertNotNull("manager", manager);
        assertTrue("supported", manager.isAutofillSupported());
        String chosen = null;
        try {
            chosen = Settings.Secure.getString(context().getContentResolver(), "autofill_service");
        } catch (SecurityException e) {
            skip("app_process may not open the settings provider");
        }
        if (chosen != null && chosen.length() > 0) skip("a service is chosen");
        assertFalse("enabled", manager.isEnabled());
        assertFalse("own service", manager.hasEnabledAutofillServices());
        assertNull("component", manager.getAutofillServiceComponentName());
        manager.commit();
        manager.cancel();
    }

    public void testViewIdsAndValues() throws Exception {
        EditText edit = new EditText(context());
        EditText other = new EditText(context());
        assertEquals("id is stable", edit.getAutofillId(), edit.getAutofillId());
        assertFalse("ids differ", edit.getAutofillId().equals(other.getAutofillId()));
        assertEquals("text type", 1, edit.getAutofillType());
        assertEquals("plain view", 0, new View(context()).getAutofillType());
        edit.autofill(AutofillValue.forText("alice"));
        assertEquals("filled", "alice", edit.getText().toString());
        assertEquals("cursor at end", 5, edit.getSelectionStart());
        assertEquals("value", AutofillValue.forText("alice"), edit.getAutofillValue());
        CheckBox box = new CheckBox(context());
        box.autofill(AutofillValue.forToggle(true));
        assertTrue("checked", box.isChecked());
        assertEquals("toggle type", 2, box.getAutofillType());
    }

    public void testSensitiveValuesStayOut() throws Exception {
        LinearLayout root = new LinearLayout(context());
        TextView label = new TextView(context());
        label.setText(android.R.string.ok);
        EditText password = new EditText(context());
        password.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        password.setText("test-value");
        password.setAutofillHints("password");
        EditText hidden = new EditText(context());
        hidden.setImportantForAutofill(2);
        root.addView(label);
        root.addView(password);
        root.addView(hidden);

        AssistStructure structure = AssistStructure.jbrForAutofill(null, root);
        AssistStructure.ViewNode full = copy(structure).getWindowNodeAt(0).getRootViewNode();
        assertEquals("the unimportant field is left out", 2, full.getChildCount());
        assertEquals("unsanitized value", "test-value",
                full.getChildAt(1).getAutofillValue().getTextValue().toString());

        structure.jbrSetSanitize(true);
        AssistStructure.ViewNode node = copy(structure).getWindowNodeAt(0).getRootViewNode();
        assertEquals("label kept", context().getString(android.R.string.ok), node.getChildAt(0).getText().toString());
        assertNull("no value", node.getChildAt(1).getAutofillValue());
        assertNull("no text", node.getChildAt(1).getText());
        assertEquals("hint", "password", node.getChildAt(1).getAutofillHints()[0]);
        assertEquals("id", password.getAutofillId(), node.getChildAt(1).getAutofillId());
        assertEquals("type", 1, node.getChildAt(1).getAutofillType());
    }

    public void testResponseParcelAndFilter() throws Exception {
        AutofillId id = new EditText(context()).getAutofillId();
        RemoteViews row = new RemoteViews("android", android.R.layout.simple_list_item_1);
        Dataset plain = new Dataset.Builder(row).setValue(id, AutofillValue.forText("Alice")).build();
        Dataset pattern = new Dataset.Builder(row)
                .setValue(id, AutofillValue.forText("x"), Pattern.compile("bo.*")).build();
        FillResponse response = copy(new FillResponse.Builder().addDataset(plain).addDataset(pattern)
                .setSaveInfo(new SaveInfo.Builder(SaveInfo.SAVE_DATA_TYPE_PASSWORD, new AutofillId[] { id }).build())
                .build());
        assertEquals("datasets", 2, response.getDatasets().size());
        assertEquals("save ids", id, response.getSaveInfo().getRequiredIds()[0]);

        Method matches = Class.forName("com.android.server.JbrAutofillService")
                .getDeclaredMethod("matches", Dataset.class, int.class, String.class);
        matches.setAccessible(true);
        Dataset first = response.getDatasets().get(0);
        Dataset second = response.getDatasets().get(1);
        assertTrue("empty field shows all", (Boolean) matches.invoke(null, first, 0, ""));
        assertTrue("prefix, any case", (Boolean) matches.invoke(null, first, 0, "al"));
        assertFalse("other prefix", (Boolean) matches.invoke(null, first, 0, "bo"));
        assertTrue("pattern", (Boolean) matches.invoke(null, second, 0, "bob"));
        assertFalse("pattern miss", (Boolean) matches.invoke(null, second, 0, "al"));
    }
}
