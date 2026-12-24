/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package android.view.textclassifier;

import android.app.PendingIntent;
import android.app.RemoteAction;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.LocaleList;
import android.util.Patterns;

import com.android.internal.util.Preconditions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * jbr [AC195]: the system text classifier: rules for phone numbers, e-mail addresses and web addresses, no model and
 * no network. Postal addresses, dates and flight numbers are not detected (no rule without frequent wrong matches).
 *
 * @hide
 */
public final class JbrTextClassifier implements TextClassifier {
    private static final int MAX_LINK_TEXT = 10000;
    private static final int WINDOW = 1000; // characters looked at on each side of a selection

    private static final Pattern WEB = Pattern.compile(
            "(?i)(?:(?:https?|rtsp)://[^\\s<>\"]+"
            + "|(?<![\\w@.\\-])(?:www\\.(?:[a-z0-9\\-]+\\.)+[a-z]{2,}"
            + "|(?:[a-z0-9\\-]+\\.)+(?:com|org|net|edu|gov|io|de|tr|uk|fr|nl|it|es|ru|jp|info|biz|me|tv|app|dev))"
            + "(?![\\w@\\-]|\\.\\w)(?:[/?#][^\\s<>\"]*)?)");
    private static final Pattern PHONE = Pattern.compile(
            "(?<![\\w.,+/\\-])(?:\\+|\\(\\+?)?\\d(?:[ .()\\-]{0,2}\\d){5,14}(?![\\w/]|[.,:\\-]\\d)");
    private static final Pattern US_PHONE =
            Pattern.compile("(?:1[ .\\-])?\\d{3}([ .\\-])\\d{3}\\1\\d{4}|\\d{3}-\\d{4}");

    private final Context mContext;
    private volatile boolean mDestroyed;

    JbrTextClassifier(Context context) {
        mContext = context;
    }

    /** One recognised entity; {@code type} is a TextClassifier.TYPE_* string. */
    private static final class Entity {
        final int start, end;
        final String type;
        Entity(int start, int end, String type) {
            this.start = start;
            this.end = end;
            this.type = type;
        }
    }

    private static List<Entity> find(String text) {
        List<Entity> found = new ArrayList<Entity>();
        Matcher m = WEB.matcher(text);
        while (m.find()) {
            int end = m.end();
            while (end > m.start()) {
                char c = text.charAt(end - 1);
                // punctuation that ends the sentence, and a closing bracket with no opening one in the address
                if (".,;:!?'".indexOf(c) < 0 && !(c == ')' && text.substring(m.start(), end).indexOf('(') < 0)) break;
                end--;
            }
            add(found, m.start(), end, TYPE_URL);
        }
        m = Patterns.EMAIL_ADDRESS.matcher(text);
        while (m.find()) add(found, m.start(), m.end(), TYPE_EMAIL);
        m = PHONE.matcher(text);
        while (m.find()) {
            if (isPhone(m.group())) add(found, m.start(), m.end(), TYPE_PHONE);
        }
        return found;
    }

    // of two overlapping matches the longer one wins (an address inside a URL, a domain inside an e-mail address)
    private static void add(List<Entity> found, int start, int end, String type) {
        for (int i = found.size() - 1; i >= 0; i--) {
            Entity e = found.get(i);
            if (start < e.end && e.start < end) {
                if (e.end - e.start >= end - start) return;
                found.remove(i);
            }
        }
        found.add(new Entity(start, end, type));
    }

    // a bare run of digits is more often an order or account number than a phone number
    private static boolean isPhone(String s) {
        int digits = 0;
        for (int i = 0; i < s.length(); i++) {
            if (Character.isDigit(s.charAt(i))) digits++;
        }
        if (digits > 15 || s.matches("\\d+\\.\\d+")) return false;
        if (s.startsWith("+") || s.startsWith("(+")) return digits >= 8;
        if (s.startsWith("(") || s.startsWith("0")) return digits >= 9;
        return US_PHONE.matcher(s).matches();
    }

    /** The entity that covers [start, end), or null. */
    private static Entity entityAt(CharSequence text, int start, int end) {
        int from = Math.max(0, start - WINDOW);
        int to = (int) Math.min(text.length(), (long) end + WINDOW);
        if (end - start > WINDOW) return null;
        for (Entity e : find(text.subSequence(from, to).toString())) {
            if (e.start + from <= start && e.end + from >= end) return new Entity(e.start + from, e.end + from, e.type);
        }
        return null;
    }

    private void checkNotDestroyed() {
        if (mDestroyed) throw new IllegalStateException("This TextClassification session has been destroyed");
    }

    @Override
    public TextSelection suggestSelection(CharSequence text, int startIndex, int endIndex, LocaleList defaultLocales) {
        checkNotDestroyed();
        Utils.checkArgument(text, startIndex, endIndex);
        Entity e = entityAt(text, startIndex, endIndex);
        if (e == null) return new TextSelection.Builder(startIndex, endIndex).build();
        return new TextSelection.Builder(e.start, e.end).setEntityType(e.type, 1f).build();
    }

    @Override
    public TextClassification classifyText(CharSequence text, int startIndex, int endIndex, LocaleList defaultLocales) {
        checkNotDestroyed();
        Utils.checkArgument(text, startIndex, endIndex);
        String selected = text.subSequence(startIndex, endIndex).toString();
        TextClassification.Builder result = new TextClassification.Builder().setText(selected);
        String value = selected.trim();
        if (value.length() == 0) return result.build();
        int from = startIndex + selected.indexOf(value);
        Entity e = entityAt(text, from, from + value.length());
        // only a selection that is exactly the entity is classified as it
        if (e == null || e.start != from || e.end != from + value.length()) return result.build();
        result.setEntityType(e.type, 1f);
        if (mContext != null) addAction(result, e.type, value);
        return result.build();
    }

    private void addAction(TextClassification.Builder result, String type, String value) {
        Intent intent;
        int label, icon;
        if (TYPE_PHONE.equals(type)) {
            intent = new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", value, null));
            label = com.android.internal.R.string.jbr_assist_call;
            icon = android.R.drawable.sym_action_call;
        } else if (TYPE_EMAIL.equals(type)) {
            intent = new Intent(Intent.ACTION_SENDTO, Uri.fromParts("mailto", value, null));
            label = com.android.internal.R.string.jbr_assist_email;
            icon = android.R.drawable.sym_action_email;
        } else {
            Uri uri = Uri.parse(value.indexOf("://") < 0 ? "http://" + value : value);
            intent = new Intent(Intent.ACTION_VIEW, uri.normalizeScheme());
            label = com.android.internal.R.string.jbr_assist_open;
            icon = android.R.drawable.ic_menu_view;
        }
        // as Android: no action that nothing on the device can take
        if (mContext.getPackageManager().resolveActivity(intent, 0) == null) return;
        CharSequence title = mContext.getText(label);
        result.setIntent(intent).setLabel(title.toString())
                .setIcon(mContext.getResources().getDrawable(icon));
        result.addAction(new RemoteAction(Icon.createWithResource("android", icon), title, title,
                PendingIntent.getActivity(mContext, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT)));
    }

    @Override
    public TextLinks generateLinks(TextLinks.Request request) {
        Preconditions.checkNotNull(request);
        checkNotDestroyed();
        String text = request.getText().toString();
        Preconditions.checkArgument(text.length() <= MAX_LINK_TEXT, "text too long");
        TextLinks.Builder links = new TextLinks.Builder(text);
        List<String> wanted = new ArrayList<String>();
        Collections.addAll(wanted, TYPE_PHONE, TYPE_EMAIL, TYPE_URL);
        TextClassifier.EntityConfig config = request.getEntityConfig();
        if (config != null) wanted = new ArrayList<String>(config.resolveEntityListModifications(wanted));
        for (Entity e : find(text)) {
            if (!wanted.contains(e.type)) continue;
            Map<String, Float> scores = Collections.singletonMap(e.type, 1f);
            links.addLink(e.start, e.end, scores);
        }
        return links.build();
    }

    @Override
    public TextLanguage detectLanguage(TextLanguage.Request request) {
        Preconditions.checkNotNull(request);
        checkNotDestroyed();
        return new TextLanguage.Builder().build();
    }

    @Override
    public ConversationActions suggestConversationActions(ConversationActions.Request request) {
        Preconditions.checkNotNull(request);
        checkNotDestroyed();
        return new ConversationActions(Collections.<ConversationAction>emptyList(), null);
    }

    @Override
    public void onSelectionEvent(SelectionEvent event) { }

    @Override
    public void onTextClassifierEvent(TextClassifierEvent event) { }

    @Override
    public void destroy() {
        mDestroyed = true;
    }

    @Override
    public boolean isDestroyed() {
        return mDestroyed;
    }

    @Override
    public int getMaxGenerateLinksTextLength() {
        return MAX_LINK_TEXT;
    }
}
