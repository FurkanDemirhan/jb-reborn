/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.media.tv;

import java.util.Collections;
import java.util.List;

/** jbr [compat API 21], hand-written: no TV inputs on this platform. Exists so that class-literal service maps load. */
public final class TvInputManager {
    /** @hide */
    public TvInputManager() { }
    public List<Object> getTvInputList() { return Collections.emptyList(); }
    public boolean isParentalControlsEnabled() { return false; }
}
