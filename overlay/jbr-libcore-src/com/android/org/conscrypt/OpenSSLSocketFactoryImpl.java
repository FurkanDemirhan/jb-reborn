/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package com.android.org.conscrypt;


/**
 * jbr [compat, Android 4.4 name]: the platform SSL socket factory under its Conscrypt name (presence probe of OkHttp 4's
 * StandardAndroidSocketAdapter); behaves exactly like the 4.2 harmony factory.
 * @hide
 */
public class OpenSSLSocketFactoryImpl extends org.apache.harmony.xnet.provider.jsse.OpenSSLSocketFactoryImpl {
    public OpenSSLSocketFactoryImpl() { super(); }
}
