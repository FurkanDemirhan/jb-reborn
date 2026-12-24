/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package android.widget;

import android.app.ActionBar;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.TypedArray;
import android.graphics.drawable.Drawable;
import android.os.Parcelable;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

import com.android.internal.view.menu.MenuBuilder;
import com.android.internal.view.menu.MenuItemImpl;
import com.android.internal.view.menu.MenuPresenter;
import com.android.internal.view.menu.MenuView;
import com.android.internal.view.menu.SubMenuBuilder;

import java.util.ArrayList;
import java.util.HashMap;

/**
 * jbr [compat API 21], hand-written (the generated stub passed a null Context to View and drew nothing): a standalone app bar —
 * navigation button, logo, title/subtitle, custom children, action items and an overflow popup — built from 4.2 Holo
 * widgets (actionButtonStyle / actionOverflowButtonStyle / ActionBar text appearances), so it looks like the Holo action bar.
 * shortcut: no RTL mirroring; LTR layout only, upgrade if an app needs either.
 * @hide
 */
public class Toolbar extends ViewGroup {
    // Android 5-10 public attr ids (reserved in framework-res by scripts/res-public-ids.py; sorted for obtainStyledAttributes)
    private static final int[] ATTRS = {
            0x010100af /* gravity */, 0x010101e1 /* title */, 0x010102be /* logo */, 0x010102d1 /* subtitle */,
            0x0101042e /* titleTextAppearance */, 0x0101042f /* subtitleTextAppearance */, 0x01010453 /* contentInsetStart */,
            0x01010454 /* contentInsetEnd */, 0x010104a9 /* popupTheme */, 0x010104c0 /* navigationIcon */,
            0x010104c1 /* navigationContentDescription */, 0x010104e3 /* titleTextColor */, 0x010104e4 /* subtitleTextColor */,
            0x010104f8 /* titleMargin */, 0x01010522 /* contentInsetStartWithNavigation */ };
    private static final int A_GRAVITY = 0, A_TITLE = 1, A_LOGO = 2, A_SUBTITLE = 3, A_TITLE_TA = 4, A_SUBTITLE_TA = 5,
            A_INSET_START = 6, A_INSET_END = 7, A_POPUP_THEME = 8, A_NAV_ICON = 9, A_NAV_DESC = 10, A_TITLE_COLOR = 11,
            A_SUBTITLE_COLOR = 12, A_TITLE_MARGIN = 13, A_INSET_START_NAV = 14;

    private ImageButton mNavButton;
    private ImageView mLogoView;
    private TextView mTitleView;
    private TextView mSubtitleView;
    private LinearLayout mMenuView;
    private ImageButton mOverflowButton;
    // jbr [compat API 21]: collapsible action view (SearchView etc.)
    private ImageButton mCollapseButton;
    private MenuItemImpl mExpandedItem;
    private View mExpandedView;
    private final ArrayList<View> mHidden = new ArrayList<View>();
    private Drawable mOverflowIcon;
    private PopupMenu mOverflowPopup;

    private CharSequence mTitle, mSubtitle, mCollapseDescription;
    private Drawable mCollapseIcon;
    private int mTitleTextAppearance, mSubtitleTextAppearance;
    private ColorStateList mTitleColor, mSubtitleColor;
    private int mTitleMarginStart, mTitleMarginEnd, mTitleMarginTop, mTitleMarginBottom;
    private int mInsetStart, mInsetEnd, mInsetStartWithNav, mInsetEndWithActions;
    private int mGravity = Gravity.START | Gravity.CENTER_VERTICAL;
    private int mPopupTheme;

    private MenuBuilder mMenu;
    private Presenter mPresenter;   // jbr: MenuBuilder holds presenters weakly
    private OnMenuItemClickListener mOnMenuItemClickListener;
    boolean mJbrWrapWidth;   // set by ActionMenuView
    private final ArrayList<View> mTmpCustom = new ArrayList<View>();

    public Toolbar(Context context) { this(context, null); }
    public Toolbar(Context context, AttributeSet attrs) { this(context, attrs, 0x010104af /* toolbarStyle, unresolved on 4.2 = defaults */); }
    public Toolbar(Context context, AttributeSet attrs, int defStyleAttr) { this(context, attrs, defStyleAttr, 0); }

    public Toolbar(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr);
        final float dp = context.getResources().getDisplayMetrics().density;
        mTitleTextAppearance = com.android.internal.R.style.TextAppearance_Holo_Widget_ActionBar_Title;
        mSubtitleTextAppearance = com.android.internal.R.style.TextAppearance_Holo_Widget_ActionBar_Subtitle;
        mInsetStart = mInsetEnd = Math.round(16 * dp);
        mInsetStartWithNav = Math.round(72 * dp);
        mInsetEndWithActions = 0;
        mTitleMarginStart = mTitleMarginEnd = 0;

        TypedArray a = context.obtainStyledAttributes(attrs, ATTRS, defStyleAttr, defStyleRes);
        try {
            mGravity = a.getInt(A_GRAVITY, mGravity);
            mTitleTextAppearance = a.getResourceId(A_TITLE_TA, mTitleTextAppearance);
            mSubtitleTextAppearance = a.getResourceId(A_SUBTITLE_TA, mSubtitleTextAppearance);
            mInsetStart = a.getDimensionPixelOffset(A_INSET_START, mInsetStart);
            mInsetEnd = a.getDimensionPixelOffset(A_INSET_END, mInsetEnd);
            mInsetStartWithNav = a.getDimensionPixelOffset(A_INSET_START_NAV, mInsetStartWithNav);
            int m = a.getDimensionPixelOffset(A_TITLE_MARGIN, 0);
            mTitleMarginStart = mTitleMarginEnd = mTitleMarginTop = mTitleMarginBottom = m;
            mPopupTheme = a.getResourceId(A_POPUP_THEME, 0);
            CharSequence t = a.getText(A_TITLE);
            if (!TextUtils.isEmpty(t)) setTitle(t);
            CharSequence st = a.getText(A_SUBTITLE);
            if (!TextUtils.isEmpty(st)) setSubtitle(st);
            Drawable logo = a.getDrawable(A_LOGO);
            if (logo != null) setLogo(logo);
            Drawable nav = a.getDrawable(A_NAV_ICON);
            if (nav != null) setNavigationIcon(nav);
            CharSequence navDesc = a.getText(A_NAV_DESC);
            if (!TextUtils.isEmpty(navDesc)) setNavigationContentDescription(navDesc);
            ColorStateList tc = a.getColorStateList(A_TITLE_COLOR);
            if (tc != null) setTitleTextColor(tc);
            ColorStateList sc = a.getColorStateList(A_SUBTITLE_COLOR);
            if (sc != null) setSubtitleTextColor(sc);
        } finally {
            a.recycle();
        }
    }

    // ---- title / subtitle --------------------------------------------------------------------------------------------
    public CharSequence getTitle() { return mTitle; }
    public void setTitle(int resId) { setTitle(getContext().getText(resId)); }
    public void setTitle(CharSequence title) {
        if (!TextUtils.isEmpty(title)) {
            if (mTitleView == null) {
                mTitleView = newText(mTitleTextAppearance, mTitleColor);
                addSystemView(mTitleView);
            }
            mTitleView.setVisibility(VISIBLE);
        } else if (mTitleView != null) {
            mTitleView.setVisibility(GONE);
        }
        if (mTitleView != null) mTitleView.setText(title);
        mTitle = title;
    }
    public CharSequence getSubtitle() { return mSubtitle; }
    public void setSubtitle(int resId) { setSubtitle(getContext().getText(resId)); }
    public void setSubtitle(CharSequence subtitle) {
        if (!TextUtils.isEmpty(subtitle)) {
            if (mSubtitleView == null) {
                mSubtitleView = newText(mSubtitleTextAppearance, mSubtitleColor);
                addSystemView(mSubtitleView);
            }
            mSubtitleView.setVisibility(VISIBLE);
        } else if (mSubtitleView != null) {
            mSubtitleView.setVisibility(GONE);
        }
        if (mSubtitleView != null) mSubtitleView.setText(subtitle);
        mSubtitle = subtitle;
    }
    public void setTitleTextAppearance(Context context, int resId) {
        mTitleTextAppearance = resId;
        if (mTitleView != null) mTitleView.setTextAppearance(context, resId);
    }
    public void setSubtitleTextAppearance(Context context, int resId) {
        mSubtitleTextAppearance = resId;
        if (mSubtitleView != null) mSubtitleView.setTextAppearance(context, resId);
    }
    public void setTitleTextColor(int color) { setTitleTextColor(ColorStateList.valueOf(color)); }
    /** @hide */
    public void setTitleTextColor(ColorStateList color) { mTitleColor = color; if (mTitleView != null) mTitleView.setTextColor(color); }
    public void setSubtitleTextColor(int color) { setSubtitleTextColor(ColorStateList.valueOf(color)); }
    /** @hide */
    public void setSubtitleTextColor(ColorStateList color) { mSubtitleColor = color; if (mSubtitleView != null) mSubtitleView.setTextColor(color); }

    private TextView newText(int appearance, ColorStateList color) {
        TextView tv = new TextView(getContext());
        tv.setSingleLine();
        tv.setEllipsize(TextUtils.TruncateAt.END);
        if (appearance != 0) tv.setTextAppearance(getContext(), appearance);
        if (color != null) tv.setTextColor(color);
        return tv;
    }

    public int getTitleMarginStart() { return mTitleMarginStart; }
    public void setTitleMarginStart(int margin) { mTitleMarginStart = margin; requestLayout(); }
    public int getTitleMarginTop() { return mTitleMarginTop; }
    public void setTitleMarginTop(int margin) { mTitleMarginTop = margin; requestLayout(); }
    public int getTitleMarginEnd() { return mTitleMarginEnd; }
    public void setTitleMarginEnd(int margin) { mTitleMarginEnd = margin; requestLayout(); }
    public int getTitleMarginBottom() { return mTitleMarginBottom; }
    public void setTitleMarginBottom(int margin) { mTitleMarginBottom = margin; requestLayout(); }
    public void setTitleMargin(int start, int top, int end, int bottom) {
        mTitleMarginStart = start; mTitleMarginTop = top; mTitleMarginEnd = end; mTitleMarginBottom = bottom; requestLayout();
    }

    // ---- navigation / logo / collapse --------------------------------------------------------------------------------
    public Drawable getNavigationIcon() { return mNavButton != null ? mNavButton.getDrawable() : null; }
    public void setNavigationIcon(int resId) { setNavigationIcon(getContext().getResources().getDrawable(resId)); }
    public void setNavigationIcon(Drawable icon) {
        if (icon != null) {
            ensureNavButton();
            mNavButton.setVisibility(VISIBLE);
        } else if (mNavButton != null) {
            mNavButton.setVisibility(GONE);
        }
        if (mNavButton != null) mNavButton.setImageDrawable(icon);
    }
    public CharSequence getNavigationContentDescription() { return mNavButton != null ? mNavButton.getContentDescription() : null; }
    public void setNavigationContentDescription(int resId) { setNavigationContentDescription(resId != 0 ? getContext().getText(resId) : null); }
    public void setNavigationContentDescription(CharSequence description) {
        if (!TextUtils.isEmpty(description)) ensureNavButton();
        if (mNavButton != null) mNavButton.setContentDescription(description);
    }
    public void setNavigationOnClickListener(View.OnClickListener listener) { ensureNavButton(); mNavButton.setOnClickListener(listener); }
    private void ensureNavButton() {
        if (mNavButton == null) {
            mNavButton = new ImageButton(getContext(), null, com.android.internal.R.attr.actionButtonStyle);
            mNavButton.setScaleType(ImageView.ScaleType.CENTER);
            addSystemView(mNavButton);
            mNavButton.setVisibility(GONE);   // shown only once it has an icon, as Android 10
        }
    }

    public Drawable getLogo() { return mLogoView != null ? mLogoView.getDrawable() : null; }
    public void setLogo(int resId) { setLogo(getContext().getResources().getDrawable(resId)); }
    public void setLogo(Drawable drawable) {
        if (drawable != null) {
            if (mLogoView == null) {
                mLogoView = new ImageView(getContext());
                mLogoView.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                mLogoView.setAdjustViewBounds(true);
                addSystemView(mLogoView);
            }
            mLogoView.setVisibility(VISIBLE);
        } else if (mLogoView != null) {
            mLogoView.setVisibility(GONE);
        }
        if (mLogoView != null) mLogoView.setImageDrawable(drawable);
    }
    public CharSequence getLogoDescription() { return mLogoView != null ? mLogoView.getContentDescription() : null; }
    public void setLogoDescription(int resId) { setLogoDescription(getContext().getText(resId)); }
    public void setLogoDescription(CharSequence description) { if (mLogoView != null) mLogoView.setContentDescription(description); }

    public CharSequence getCollapseContentDescription() { return mCollapseDescription; }
    public void setCollapseContentDescription(int resId) { setCollapseContentDescription(resId != 0 ? getContext().getText(resId) : null); }
    public void setCollapseContentDescription(CharSequence description) {
        mCollapseDescription = description;
        if (mCollapseButton != null && description != null) mCollapseButton.setContentDescription(description);
    }
    public Drawable getCollapseIcon() { return mCollapseIcon; }
    public void setCollapseIcon(int resId) { setCollapseIcon(getContext().getResources().getDrawable(resId)); }
    public void setCollapseIcon(Drawable icon) {
        mCollapseIcon = icon;
        if (mCollapseButton != null && icon != null) mCollapseButton.setImageDrawable(icon);
    }
    public boolean hasExpandedActionView() { return mExpandedItem != null; }
    public void collapseActionView() { if (mExpandedItem != null) mExpandedItem.collapseActionView(); }

    private void ensureCollapseButton() {
        if (mCollapseButton != null) return;
        mCollapseButton = new ImageButton(getContext(), null, com.android.internal.R.attr.actionButtonStyle);
        mCollapseButton.setScaleType(ImageView.ScaleType.CENTER);
        if (mCollapseIcon != null) {
            mCollapseButton.setImageDrawable(mCollapseIcon);
        } else {
            TypedValue tv = new TypedValue();
            if (getContext().getTheme().resolveAttribute(android.R.attr.homeAsUpIndicator, tv, true) && tv.resourceId != 0) {
                mCollapseButton.setImageResource(tv.resourceId);
            } else {
                mCollapseButton.setImageDrawable(getContext().getResources().getDrawable(android.R.drawable.ic_menu_revert));
            }
        }
        mCollapseButton.setContentDescription(mCollapseDescription != null ? mCollapseDescription
                : getContext().getText(com.android.internal.R.string.action_bar_up_description));
        mCollapseButton.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { collapseActionView(); }
        });
    }

    // ---- insets --------------------------------------------------------------------------------------------------------
    public int getContentInsetStart() { return mInsetStart; }
    public int getContentInsetEnd() { return mInsetEnd; }
    public int getContentInsetLeft() { return mInsetStart; }
    public int getContentInsetRight() { return mInsetEnd; }
    public void setContentInsetsRelative(int contentInsetStart, int contentInsetEnd) { mInsetStart = contentInsetStart; mInsetEnd = contentInsetEnd; requestLayout(); }
    public void setContentInsetsAbsolute(int contentInsetLeft, int contentInsetRight) { setContentInsetsRelative(contentInsetLeft, contentInsetRight); }
    public int getContentInsetStartWithNavigation() { return mInsetStartWithNav; }
    public void setContentInsetStartWithNavigation(int insetStartWithNavigation) { mInsetStartWithNav = insetStartWithNavigation; requestLayout(); }
    public int getContentInsetEndWithActions() { return mInsetEndWithActions; }
    public void setContentInsetEndWithActions(int insetEndWithActions) { mInsetEndWithActions = insetEndWithActions; requestLayout(); }
    public int getCurrentContentInsetStart() { return shown(mNavButton) ? Math.max(mInsetStart, mInsetStartWithNav) : mInsetStart; }
    public int getCurrentContentInsetEnd() { return hasActionViews() ? Math.max(mInsetEnd, mInsetEndWithActions) : mInsetEnd; }
    public int getCurrentContentInsetLeft() { return getCurrentContentInsetStart(); }
    public int getCurrentContentInsetRight() { return getCurrentContentInsetEnd(); }

    // ---- menu ------------------------------------------------------------------------------------------------------------
    public Menu getMenu() { ensureMenu(); return mMenu; }
    public void inflateMenu(int resId) { new MenuInflater(getPopupContext()).inflate(resId, getMenu()); rebuildMenuViews(); }
    public void setOnMenuItemClickListener(OnMenuItemClickListener listener) { mOnMenuItemClickListener = listener; }
    public int getPopupTheme() { return mPopupTheme; }
    public void setPopupTheme(int resId) { mPopupTheme = resId; }
    public Drawable getOverflowIcon() { return mOverflowButton != null ? mOverflowButton.getDrawable() : mOverflowIcon; }
    public void setOverflowIcon(Drawable icon) { mOverflowIcon = icon; if (mOverflowButton != null) mOverflowButton.setImageDrawable(icon); }
    public boolean isOverflowMenuShowing() { return mOverflowPopup != null; }
    public boolean showOverflowMenu() {
        if (mExpandedItem != null) return false;   // jbr: the menu is hidden while an action view is expanded
        if (mOverflowButton == null || mOverflowButton.getVisibility() != VISIBLE) return false;
        showOverflow(mOverflowButton);
        return true;
    }
    public boolean hideOverflowMenu() {
        if (mOverflowPopup == null) return false;
        mOverflowPopup.dismiss();
        return true;
    }
    public void dismissPopupMenus() { hideOverflowMenu(); }

    private Context getPopupContext() {
        return mPopupTheme != 0 ? new android.view.ContextThemeWrapper(getContext(), mPopupTheme) : getContext();
    }

    private void ensureMenu() {
        if (mMenu != null) return;
        mMenu = new MenuBuilder(getContext());
        mMenu.setCallback(new MenuBuilder.Callback() {
            public boolean onMenuItemSelected(MenuBuilder menu, MenuItem item) {
                return mOnMenuItemClickListener != null && mOnMenuItemClickListener.onMenuItemClick(item);
            }
            public void onMenuModeChange(MenuBuilder menu) { }
        });
        mPresenter = new Presenter();
        mMenu.addMenuPresenter(mPresenter);
    }

    private boolean hasActionViews() { return mMenuView != null && mMenuView.getChildCount() > 0; }

    /** Action items (showAsAction always/ifRoom, up to 1/3 of the bar width) as Holo action buttons, the rest behind overflow. */
    private void rebuildMenuViews() {
        if (mMenu == null) return;
        if (mMenuView == null) {
            mMenuView = new LinearLayout(getContext());
            mMenuView.setOrientation(LinearLayout.HORIZONTAL);
            mMenuView.setGravity(Gravity.CENTER_VERTICAL);
            addSystemView(mMenuView);
        }
        mMenuView.removeAllViews();
        int budget = Math.max(2, getResources().getDisplayMetrics().widthPixels
                / Math.max(1, Math.round(56 * getResources().getDisplayMetrics().density)) / 3);
        boolean overflow = false;
        for (int i = 0; i < mMenu.size(); i++) {
            final MenuItem mi = mMenu.getItem(i);
            if (!mi.isVisible()) continue;
            final MenuItemImpl item = mi instanceof MenuItemImpl ? (MenuItemImpl) mi : null;
            boolean action = item != null && (item.requiresActionButton() || (item.requestsActionButton() && budget > 0));
            if (item != null) item.setIsActionButton(action);
            if (!action) { overflow = true; continue; }
            budget--;
            // jbr [compat API 21]: a collapsible action view shows as a button until expanded, as Android 10
            View v = !mJbrWrapWidth && item.hasCollapsibleActionView() ? null : item.getActionView();
            if (v == null) {
                Drawable icon = item.getIcon();
                if (icon != null && !item.showsTextAsAction()) {
                    ImageButton b = new ImageButton(getContext(), null, com.android.internal.R.attr.actionButtonStyle);
                    b.setImageDrawable(icon);
                    b.setContentDescription(item.getTitleCondensed() != null ? item.getTitleCondensed() : item.getTitle());
                    v = b;
                } else {
                    TextView b = new TextView(getContext(), null, com.android.internal.R.attr.actionButtonStyle);
                    b.setText(item.getTitleCondensed() != null ? item.getTitleCondensed() : item.getTitle());
                    b.setTextAppearance(getContext(), com.android.internal.R.style.TextAppearance_Holo_Widget_ActionBar_Menu);
                    b.setGravity(Gravity.CENTER);
                    if (icon != null) b.setCompoundDrawablesWithIntrinsicBounds(icon, null, null, null);
                    v = b;
                }
                v.setEnabled(item.isEnabled());
                v.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View view) { mMenu.performItemAction(item, 0); }
                });
                v.setOnLongClickListener(new View.OnLongClickListener() {
                    public boolean onLongClick(View view) {
                        if (TextUtils.isEmpty(item.getTitle())) return false;
                        Toast.makeText(getContext(), item.getTitle(), Toast.LENGTH_SHORT).show();
                        return true;
                    }
                });
            } else if (v.getParent() instanceof ViewGroup) {
                ((ViewGroup) v.getParent()).removeView(v);
            }
            mMenuView.addView(v, new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT));
        }
        if (overflow) {
            if (mOverflowButton == null) {
                mOverflowButton = new ImageButton(getContext(), null, com.android.internal.R.attr.actionOverflowButtonStyle);
                if (mOverflowIcon != null) mOverflowButton.setImageDrawable(mOverflowIcon);
                mOverflowButton.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View view) { showOverflow(view); }
                });
            }
            mMenuView.addView(mOverflowButton, new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT));
        }
        requestLayout();
    }

    private void showOverflow(View anchor) { showItems(anchor, mMenu, true); }

    private void showItems(View anchor, Menu source, boolean overflowOnly) {
        final PopupMenu popup = new PopupMenu(getPopupContext(), anchor);
        final HashMap<MenuItem, MenuItem> map = new HashMap<MenuItem, MenuItem>();
        for (int i = 0; i < source.size(); i++) {
            MenuItem src = source.getItem(i);
            if (!src.isVisible()) continue;
            if (overflowOnly && src instanceof MenuItemImpl && ((MenuItemImpl) src).isActionButton()) continue;
            MenuItem dst = popup.getMenu().add(src.getGroupId(), src.getItemId(), src.getOrder(), src.getTitle());
            dst.setEnabled(src.isEnabled());
            dst.setCheckable(src.isCheckable());
            dst.setChecked(src.isChecked());
            map.put(dst, src);
        }
        popup.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
            public boolean onMenuItemClick(MenuItem item) {
                MenuItem src = map.get(item);
                return src != null && mMenu.performItemAction(src, 0);
            }
        });
        popup.setOnDismissListener(new PopupMenu.OnDismissListener() {
            public void onDismiss(PopupMenu menu) { if (mOverflowPopup == popup) mOverflowPopup = null; }
        });
        if (overflowOnly) mOverflowPopup = popup;
        popup.show();
    }

    /** Keeps the action buttons in sync with menu changes (setVisible, add, remove ...) and opens sub-menus as popups. */
    private class Presenter implements MenuPresenter {
        public void initForMenu(Context context, MenuBuilder menu) { }
        public MenuView getMenuView(ViewGroup root) { return null; }
        public void updateMenuView(boolean cleared) { rebuildMenuViews(); }
        public void setCallback(Callback cb) { }
        public boolean onSubMenuSelected(SubMenuBuilder subMenu) {
            if (subMenu == null || !subMenu.hasVisibleItems()) return false;
            View anchor = mOverflowButton != null && mOverflowButton.getParent() != null ? mOverflowButton : (View) Toolbar.this;
            showItems(anchor, subMenu, false);
            return true;
        }
        public void onCloseMenu(MenuBuilder menu, boolean allMenusAreClosing) { }
        public boolean flagActionItems() { return false; }
        public boolean expandItemActionView(MenuBuilder menu, MenuItemImpl item) {
            View view = item.getActionView();
            if (mJbrWrapWidth || view == null) return false;
            if (mExpandedItem == item) return true;   // jbr: a second expand would hide the collapse button's copy
            if (mExpandedItem != null) collapseItemActionView(menu, mExpandedItem);
            if (view.getParent() instanceof ViewGroup) ((ViewGroup) view.getParent()).removeView(view);
            for (int i = getChildCount() - 1; i >= 0; i--) {
                mHidden.add(getChildAt(i));
                removeViewAt(i);
            }
            ensureCollapseButton();
            addSystemView(mCollapseButton);
            LayoutParams lp = (LayoutParams) generateDefaultLayoutParams();
            lp.gravity = Gravity.START | Gravity.CENTER_VERTICAL;
            addView(view, lp);
            mExpandedItem = item;
            mExpandedView = view;
            item.setActionViewExpanded(true);
            if (view instanceof android.view.CollapsibleActionView) ((android.view.CollapsibleActionView) view).onActionViewExpanded();
            return true;
        }
        public boolean collapseItemActionView(MenuBuilder menu, MenuItemImpl item) {
            if (mExpandedItem != item) return false;
            if (mExpandedView instanceof android.view.CollapsibleActionView) {
                ((android.view.CollapsibleActionView) mExpandedView).onActionViewCollapsed();
            }
            removeView(mExpandedView);
            removeView(mCollapseButton);
            for (int i = mHidden.size() - 1; i >= 0; i--) {
                if (mHidden.get(i).getParent() == null) addView(mHidden.get(i));
            }
            mHidden.clear();
            mExpandedItem = null;
            mExpandedView = null;
            item.setActionViewExpanded(false);
            return true;
        }
        public int getId() { return 0; }
        public Parcelable onSaveInstanceState() { return null; }
        public void onRestoreInstanceState(Parcelable state) { }
    }

    // ---- layout --------------------------------------------------------------------------------------------------------
    private void addSystemView(View v) {
        LayoutParams lp = (LayoutParams) generateDefaultLayoutParams();
        lp.mSystem = true;
        if (mExpandedItem != null) {   // jbr: created while expanded (setSubtitle, menu): show it after collapse
            v.setLayoutParams(lp);
            mHidden.add(0, v);
        } else {
            addView(v, lp);
        }
    }

    private static boolean shown(View v) { return v != null && v.getParent() != null && v.getVisibility() != GONE; }

    private int barHeight() {
        TypedValue tv = new TypedValue();
        if (getContext().getTheme().resolveAttribute(com.android.internal.R.attr.actionBarSize, tv, true)) {
            return TypedValue.complexToDimensionPixelSize(tv.data, getResources().getDisplayMetrics());
        }
        return Math.round(48 * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        final int hMode = MeasureSpec.getMode(heightMeasureSpec);
        int height = hMode == MeasureSpec.EXACTLY ? MeasureSpec.getSize(heightMeasureSpec) : barHeight();
        if (hMode == MeasureSpec.AT_MOST) height = Math.min(height, MeasureSpec.getSize(heightMeasureSpec));
        final int width = MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED
                ? getResources().getDisplayMetrics().widthPixels : MeasureSpec.getSize(widthMeasureSpec);
        final int inner = Math.max(0, height - getPaddingTop() - getPaddingBottom());
        final int childH = MeasureSpec.makeMeasureSpec(inner, MeasureSpec.AT_MOST);
        final int exactH = MeasureSpec.makeMeasureSpec(inner, MeasureSpec.EXACTLY);
        final int wrapW = MeasureSpec.makeMeasureSpec(width, MeasureSpec.AT_MOST);

        int used = getPaddingLeft() + getPaddingRight();
        final View lead = shown(mCollapseButton) ? mCollapseButton : mNavButton;   // jbr: collapse replaces navigation
        if (shown(lead)) { lead.measure(MeasureSpec.makeMeasureSpec(inner, MeasureSpec.AT_MOST), exactH); used += lead.getMeasuredWidth(); }
        if (shown(mMenuView)) { mMenuView.measure(wrapW, exactH); used += mMenuView.getMeasuredWidth(); }
        int start = shown(lead) ? Math.max(getCurrentContentInsetStart(), getPaddingLeft() + lead.getMeasuredWidth()) - getPaddingLeft() - lead.getMeasuredWidth() : getCurrentContentInsetStart();
        used += Math.max(0, start) + (shown(mMenuView) ? 0 : getCurrentContentInsetEnd());
        if (shown(mLogoView)) { mLogoView.measure(wrapW, childH); used += mLogoView.getMeasuredWidth(); }

        int titleW = 0;
        final int titleSpec = MeasureSpec.makeMeasureSpec(Math.max(0, width - used - mTitleMarginStart - mTitleMarginEnd), MeasureSpec.AT_MOST);
        if (shown(mTitleView)) { mTitleView.measure(titleSpec, childH); titleW = mTitleView.getMeasuredWidth(); }
        if (shown(mSubtitleView)) { mSubtitleView.measure(titleSpec, childH); titleW = Math.max(titleW, mSubtitleView.getMeasuredWidth()); }
        if (titleW > 0) used += titleW + mTitleMarginStart + mTitleMarginEnd;

        for (int i = 0; i < getChildCount(); i++) {
            View c = getChildAt(i);
            if (c.getVisibility() == GONE || ((LayoutParams) c.getLayoutParams()).mSystem) continue;
            LayoutParams lp = (LayoutParams) c.getLayoutParams();
            int avail = Math.max(0, width - used - lp.leftMargin - lp.rightMargin);
            int ws = lp.width >= 0 ? MeasureSpec.makeMeasureSpec(lp.width, MeasureSpec.EXACTLY)
                    : MeasureSpec.makeMeasureSpec(avail, lp.width == LayoutParams.MATCH_PARENT ? MeasureSpec.EXACTLY : MeasureSpec.AT_MOST);
            int hs = lp.height >= 0 ? MeasureSpec.makeMeasureSpec(lp.height, MeasureSpec.EXACTLY)
                    : lp.height == LayoutParams.MATCH_PARENT ? exactH : childH;
            c.measure(ws, hs);
            used += c.getMeasuredWidth() + lp.leftMargin + lp.rightMargin;
            if (hMode != MeasureSpec.EXACTLY && lp.height == LayoutParams.WRAP_CONTENT) {
                height = Math.max(height, c.getMeasuredHeight() + getPaddingTop() + getPaddingBottom());
            }
        }
        setMeasuredDimension(resolveSize(mJbrWrapWidth ? used : width, widthMeasureSpec), height);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        final int w = r - l, h = b - t;
        final int top = getPaddingTop(), bottom = h - getPaddingBottom();
        int left = getPaddingLeft(), right = w - getPaddingRight();
        final View lead = shown(mCollapseButton) ? mCollapseButton : mNavButton;
        if (shown(lead)) left = place(lead, left, top, bottom, Gravity.CENTER_VERTICAL);
        left = Math.max(left, getCurrentContentInsetStart());
        if (shown(mMenuView)) {
            int mw = mMenuView.getMeasuredWidth();
            mMenuView.layout(right - mw, top, right, top + mMenuView.getMeasuredHeight());
            right -= mw;
        } else {
            right = Math.min(right, w - getCurrentContentInsetEnd());
        }
        if (shown(mLogoView)) left = place(mLogoView, left, top, bottom, Gravity.CENTER_VERTICAL);

        boolean hasTitle = shown(mTitleView), hasSub = shown(mSubtitleView);
        if (hasTitle || hasSub) {
            int th = (hasTitle ? mTitleView.getMeasuredHeight() : 0) + (hasSub ? mSubtitleView.getMeasuredHeight() : 0);
            int y = top + (bottom - top - th) / 2 + mTitleMarginTop - mTitleMarginBottom;
            int x = left + mTitleMarginStart, tw = 0;
            if (hasTitle) { mTitleView.layout(x, y, x + mTitleView.getMeasuredWidth(), y + mTitleView.getMeasuredHeight()); y += mTitleView.getMeasuredHeight(); tw = mTitleView.getMeasuredWidth(); }
            if (hasSub) { mSubtitleView.layout(x, y, x + mSubtitleView.getMeasuredWidth(), y + mSubtitleView.getMeasuredHeight()); tw = Math.max(tw, mSubtitleView.getMeasuredWidth()); }
            left = x + tw + mTitleMarginEnd;
        }

        // custom children: START after the title, END before the menu, CENTER_HORIZONTAL in the middle of the bar
        mTmpCustom.clear();
        for (int i = 0; i < getChildCount(); i++) {
            View c = getChildAt(i);
            if (c.getVisibility() != GONE && !((LayoutParams) c.getLayoutParams()).mSystem) mTmpCustom.add(c);
        }
        for (View c : mTmpCustom) {
            LayoutParams lp = (LayoutParams) c.getLayoutParams();
            int g = lp.gravity == Gravity.NO_GRAVITY ? mGravity : lp.gravity;
            int hg = Gravity.getAbsoluteGravity(g, getLayoutDirection()) & Gravity.HORIZONTAL_GRAVITY_MASK;
            int vg = g & Gravity.VERTICAL_GRAVITY_MASK;
            int cw = c.getMeasuredWidth(), ch = c.getMeasuredHeight();
            int cy = vg == Gravity.TOP ? top + lp.topMargin : vg == Gravity.BOTTOM ? bottom - ch - lp.bottomMargin : top + (bottom - top - ch) / 2;
            int cx;
            if (hg == Gravity.RIGHT) { cx = right - lp.rightMargin - cw; right = cx - lp.leftMargin; }
            else if (hg == Gravity.CENTER_HORIZONTAL) { cx = Math.max(left + lp.leftMargin, Math.min((w - cw) / 2, right - lp.rightMargin - cw)); }
            else { cx = left + lp.leftMargin; left = cx + cw + lp.rightMargin; }
            c.layout(cx, cy, cx + cw, cy + ch);
        }
    }

    private int place(View v, int left, int top, int bottom, int gravity) {
        int vw = v.getMeasuredWidth(), vh = v.getMeasuredHeight();
        int y = top + (bottom - top - vh) / 2;
        v.layout(left, y, left + vw, y + vh);
        return left + vw;
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        hideOverflowMenu();
    }

    @Override
    protected boolean checkLayoutParams(ViewGroup.LayoutParams p) { return p instanceof LayoutParams; }

    // jbr: ViewGroup return types so ActionBarView can extend Toolbar
    @Override
    protected ViewGroup.LayoutParams generateDefaultLayoutParams() { return new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT); }

    @Override
    public ViewGroup.LayoutParams generateLayoutParams(AttributeSet attrs) { return new LayoutParams(getContext(), attrs); }

    @Override
    protected ViewGroup.LayoutParams generateLayoutParams(ViewGroup.LayoutParams p) {
        if (p instanceof LayoutParams) return new LayoutParams((LayoutParams) p);
        if (p instanceof ActionBar.LayoutParams) return new LayoutParams((ActionBar.LayoutParams) p);
        if (p instanceof MarginLayoutParams) return new LayoutParams((MarginLayoutParams) p);
        return new LayoutParams(p);
    }

    public static class LayoutParams extends ActionBar.LayoutParams {
        boolean mSystem;   // view created by the Toolbar itself (not laid out as a custom child)

        public LayoutParams(Context c, AttributeSet attrs) { super(c, attrs); }
        public LayoutParams(int width, int height) { super(width, height); gravity = Gravity.CENTER_VERTICAL | Gravity.START; }
        public LayoutParams(int width, int height, int gravity) { super(width, height, gravity); }
        public LayoutParams(int gravity) { this(WRAP_CONTENT, MATCH_PARENT, gravity); }
        public LayoutParams(LayoutParams source) { super((ActionBar.LayoutParams) source); }
        public LayoutParams(ActionBar.LayoutParams source) { super(source); }
        public LayoutParams(MarginLayoutParams source) {
            super((ViewGroup.LayoutParams) source);
            leftMargin = source.leftMargin; topMargin = source.topMargin; rightMargin = source.rightMargin; bottomMargin = source.bottomMargin;
        }
        public LayoutParams(ViewGroup.LayoutParams source) { super(source); }
    }

    public interface OnMenuItemClickListener {
        boolean onMenuItemClick(MenuItem item);
    }
}
