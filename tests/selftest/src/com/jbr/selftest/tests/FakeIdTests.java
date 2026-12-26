package com.jbr.selftest.tests;

import android.util.Base64;

import java.io.ByteArrayInputStream;
import java.lang.reflect.Method;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;

import static com.jbr.selftest.JbrCheck.*;

/** AC240 "Fake ID" (Android bug 13678484): a certificate only names its issuer; the chain must check the signature. */
public class FakeIdTests {
    // test certificates made with openssl; the private keys were thrown away
    private static final String ISSUER = "MIIB8TCCAVqgAwIBAgIUDQafjE42J1vECwCfVkcZUIE1YKwwDQYJKoZIhvcNAQEFBQAwGjEYMBYGA1UEAwwPSkJSIFJlYWwgSXNzdWVyMCAXDTI2MTIyNjA3MDkyM1oYDzIwNTEwODE3MDcwOTIzWjAaMRgwFgYDVQQDDA9KQlIgUmVhbCBJc3N1ZXIwgZ8wDQYJKoZIhvcNAQEBBQADgY0AMIGJAoGBAL/upGVpesFf3+EI6freth60xLx+74XTG6w2T4YSnMrh3uJ4Ltat/cLsC0ZDOljUS/nIN2/PsEni4lefQI3qoubkKXI4F3OB72SGOahMMmRFQasv8ahHQpl1v7x3YVv4YMJfsyrtLLtywQhO68yfZ6bd4kjNagLRbsNZNhGaNxGNAgMBAAGjMjAwMB0GA1UdDgQWBBRcImeG8efkEh4fnssNBBt5O7H0HzAPBgNVHRMBAf8EBTADAQH/MA0GCSqGSIb3DQEBBQUAA4GBAFc/iXpOHkHKhDx8ksuh/aJG2uFczCQwteljM3nihLmdhRo2077z8kHR3uxOGhr8BAPoyqn7G99dHIAtJ/hmBsSKsPE29VtaBIE90NXlI4aZPPFArjGVyO/YIQzJi2BXjvWOUu8jgqQB66ve8cZYMlcc65mtGG93fLJ1LMN7ZUO0";
    private static final String GOOD = "MIIB6zCCAVSgAwIBAgIBBzANBgkqhkiG9w0BAQUFADAaMRgwFgYDVQQDDA9KQlIgUmVhbCBJc3N1ZXIwIBcNMjYxMjI2MDcwOTIzWhgPMjA1MTA4MTcwNzA5MjNaMBcxFTATBgNVBAMMDEpCUiBBcHAgZ29vZDCBnzANBgkqhkiG9w0BAQEFAAOBjQAwgYkCgYEAu7Xk0xSMf2x6RS0oK8IK3v7Au1i/P6g8D/mbHhFNjqKXHSVIEA4Lcvddc6MGFr/v59hYfrgQfdfkSsmNRZOX+5nFZtCrtSOZpT4zWF19s0FcArK5TX1ZcIca4oDArCfTdEGxyhFOvsEccvreXd5teifZde0WSf4LzHq1ZG6h0jUCAwEAAaNCMEAwHQYDVR0OBBYEFEIRP6nOCl8myBHLr+eDeP39+vT5MB8GA1UdIwQYMBaAFFwiZ4bx5+QSHh+eyw0EG3k7sfQfMA0GCSqGSIb3DQEBBQUAA4GBALq67PDB1nKrACQLHOUcvUgl/4VIrEtGiYzT/i/dbTkwHwRY/NHDGr4zPrRPsQRYf7BS3YDEWxP7ptWk0kUlelnarQrKsQBkzg5la4hAmdX8bTfogEDu0CnJnvussuAgkukKD9ttAiQbnSO0zB9z/wlLt97S6ZD/dOiHPxyWaPgY";    // signed by ISSUER
    private static final String FAKE = "MIIB6zCCAVSgAwIBAgIBBzANBgkqhkiG9w0BAQUFADAaMRgwFgYDVQQDDA9KQlIgUmVhbCBJc3N1ZXIwIBcNMjYxMjI2MDcwOTIzWhgPMjA1MTA4MTcwNzA5MjNaMBcxFTATBgNVBAMMDEpCUiBBcHAgZmFrZTCBnzANBgkqhkiG9w0BAQEFAAOBjQAwgYkCgYEA4fYjiW3cRZYSvhYz5gO+PJwHpb0KY4DYC6bBjOFsgr4Pkb4qMh6q3/t9f2v7OUuar80dtyZXfpdNtb0v2TeOEbQ01WLr54Xee9qeqynQOmp8xab3G/NbrIyxc+ekCTQxBOzMJ0HTde5MPzB7R7tfRC+R3l6TrvBwHZ8en7upmPcCAwEAAaNCMEAwHQYDVR0OBBYEFE30k4VABt1HQw9K33JHXABkgmdyMB8GA1UdIwQYMBaAFGxDZKsmC0PFj0uvHKN1kJu/SfU8MA0GCSqGSIb3DQEBBQUAA4GBAMX/mQVMAAfZEzfHZTWtW4PJjgNATlRhsxHbtqyuoQv8JCFrG217swp12HOqRJB8gQFAG6zOnDasmPLTONtAgkhgtfdLvzWUBuDSgZwCSgDgkY07leVJWsp7FEQovkX6HWCMo3pOtSni4omiGlaClzNkyTLRaCOqFkWXgOVwHGFN";    // names ISSUER, signed by another key

    private static X509Certificate cert(String s) throws Exception {
        return (X509Certificate) CertificateFactory.getInstance("X.509")
                .generateCertificate(new ByteArrayInputStream(Base64.decode(s, 0)));
    }

    private static int chainLength(X509Certificate signer, X509Certificate issuer) throws Exception {
        Method m = Class.forName("org.apache.harmony.security.utils.JarUtils")
                .getDeclaredMethod("createChain", X509Certificate.class, X509Certificate[].class);
        m.setAccessible(true);
        return ((X509Certificate[]) m.invoke(null, signer, new X509Certificate[] { signer, issuer })).length;
    }

    public void testRealIssuerIsInTheChain() throws Exception {
        assertEquals(2, chainLength(cert(GOOD), cert(ISSUER)));
    }

    public void testForgedIssuerIsNot() throws Exception {
        assertEquals(1, chainLength(cert(FAKE), cert(ISSUER)));
    }
}
