# block-writer — ok

Two self-test classes for context-free android.text: SpannableStringBuilder/text-span/editable/filter/selection behaviour and TextUtils/Html/Linkify/parcel/ellipsize behaviour.

### questions
- Does Linkify.addLinks(Spannable, int) run without a Context in the app_process harness?
- Is Resources.getSystem() usable inside app_process on this ROM (needed by TextUtils.ellipsize)?
