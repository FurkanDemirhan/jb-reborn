/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package com.android.org.conscrypt;

/** jbr [sTLS]: Conscrypt's JNI with BoringSSL linked in (hidden symbols), beside the system's libssl/libcrypto. */
class NativeCryptoJni {
    public static void init() {
        System.loadLibrary("javacrypto_jbr");
    }

    private NativeCryptoJni() {
    }
}
