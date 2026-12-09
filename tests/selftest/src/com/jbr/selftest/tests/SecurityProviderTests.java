package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import java.io.ByteArrayInputStream;
import java.security.InvalidParameterException;
import java.security.Provider;
import java.security.spec.MGF1ParameterSpec;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import javax.net.ssl.SSLParameters;

public class SecurityProviderTests {

    public static class Dummy {
        public Dummy() {
        }
    }

    private static class TestProvider extends Provider {
        TestProvider() {
            super("JbrTestProvider", 1.0, "JBR test provider");
        }

        void addService(Provider.Service service) {
            putService(service);
        }

        void delService(Provider.Service service) {
            removeService(service);
        }
    }

    private static TestProvider newProvider() {
        return new TestProvider();
    }

    public void testProviderGetName() {
        assertEquals("Provider.getName", "JbrTestProvider", newProvider().getName());
    }

    public void testProviderGetVersion() {
        assertEquals("Provider.getVersion", 1.0, newProvider().getVersion(), 0.0);
    }

    public void testProviderGetInfo() {
        assertEquals("Provider.getInfo", "JBR test provider", newProvider().getInfo());
    }

    public void testProviderToString() {
        assertEquals("Provider.toString", "JbrTestProvider version 1.0", newProvider().toString());
    }

    public void testProviderPutGet() {
        TestProvider p = newProvider();
        assertNull("Provider.put new key returns null", p.put("Key", "Value"));
        assertEquals("Provider.get after put", "Value", p.get("Key"));
    }

    public void testProviderPutReturnsPrevious() {
        TestProvider p = newProvider();
        p.put("Key", "One");
        assertEquals("Provider.put existing returns old", "One", p.put("Key", "Two"));
        assertEquals("Provider.put existing replaces", "Two", p.get("Key"));
    }

    public void testProviderRemoveReturnsPrevious() {
        TestProvider p = newProvider();
        p.put("Key", "Value");
        assertEquals("Provider.remove returns old", "Value", p.remove("Key"));
        assertNull("Provider.remove absent returns null", p.remove("Key"));
    }

    public void testProviderGetOrDefault() {
        TestProvider p = newProvider();
        p.put("Key", "Value");
        assertEquals("Provider.getOrDefault present", "Value", p.getOrDefault("Key", "Default"));
        assertEquals("Provider.getOrDefault absent", "Default", p.getOrDefault("Absent", "Default"));
    }

    public void testProviderPutIfAbsentAbsent() {
        TestProvider p = newProvider();
        assertNull("Provider.putIfAbsent absent returns null", p.putIfAbsent("Key", "Value"));
        assertEquals("Provider.putIfAbsent absent stores", "Value", p.get("Key"));
    }

    public void testProviderPutIfAbsentPresent() {
        TestProvider p = newProvider();
        p.put("Key", "Old");
        assertEquals("Provider.putIfAbsent present returns old", "Old", p.putIfAbsent("Key", "New"));
        assertEquals("Provider.putIfAbsent present keeps old", "Old", p.get("Key"));
    }

    public void testProviderReplaceThreeArg() {
        TestProvider p = newProvider();
        p.put("Key", "Old");
        assertTrue("Provider.replace matching returns true", p.replace("Key", "Old", "New"));
        assertEquals("Provider.replace matching stores", "New", p.get("Key"));
        assertFalse("Provider.replace mismatch returns false", p.replace("Key", "Old", "Other"));
        assertFalse("Provider.replace absent returns false", p.replace("Absent", "A", "B"));
    }

    public void testProviderReplaceTwoArg() {
        TestProvider p = newProvider();
        p.put("Key", "Old");
        assertEquals("Provider.replace returns old", "Old", p.replace("Key", "New"));
        assertEquals("Provider.replace stores new", "New", p.get("Key"));
        assertNull("Provider.replace absent returns null", p.replace("Absent", "X"));
    }

    public void testProviderPutAll() {
        TestProvider p = newProvider();
        Map<Object, Object> values = new HashMap<Object, Object>();
        values.put("A", "1");
        values.put("B", "2");
        p.putAll(values);
        assertEquals("Provider.putAll A", "1", p.get("A"));
        assertEquals("Provider.putAll B", "2", p.get("B"));
    }

    public void testProviderLoad() throws Exception {
        TestProvider p = newProvider();
        p.load(new ByteArrayInputStream("Loaded.Key=Loaded.Value\n".getBytes()));
        assertEquals("Provider.load property", "Loaded.Value", p.getProperty("Loaded.Key"));
    }

    public void testProviderClearKeepsProviderInfo() {
        TestProvider p = newProvider();
        p.put("Custom", "Value");
        p.clear();
        assertNull("Provider.clear removes custom", p.get("Custom"));
        assertEquals("Provider.clear keeps id name", "JbrTestProvider", p.getProperty("Provider.id name"));
    }

    public void testProviderPutReservedIgnored() {
        TestProvider p = newProvider();
        assertNull("Provider.put reserved returns null", p.put("Provider.id name", "Hacked"));
        assertEquals("Provider.put reserved ignored", "JbrTestProvider", p.getProperty("Provider.id name"));
    }

    public void testProviderRemoveReservedIgnored() {
        TestProvider p = newProvider();
        assertNull("Provider.remove reserved returns null", p.remove("Provider.id name"));
        assertEquals("Provider.remove reserved ignored", "JbrTestProvider", p.getProperty("Provider.id name"));
    }

    public void testProviderEntrySetUnmodifiable() {
        TestProvider p = newProvider();
        assertThrows("Provider.entrySet unmodifiable", UnsupportedOperationException.class, () -> p.entrySet().clear());
    }

    public void testProviderKeySetUnmodifiable() {
        TestProvider p = newProvider();
        assertThrows("Provider.keySet unmodifiable", UnsupportedOperationException.class, () -> p.keySet().clear());
    }

    public void testProviderValuesUnmodifiable() {
        TestProvider p = newProvider();
        assertThrows("Provider.values unmodifiable", UnsupportedOperationException.class, () -> p.values().clear());
    }

    public void testProviderGetServiceNullType() {
        TestProvider p = newProvider();
        assertThrows("Provider.getService null type", NullPointerException.class, () -> p.getService(null, "A"));
    }

    public void testProviderGetServiceNullAlgorithm() {
        TestProvider p = newProvider();
        assertThrows("Provider.getService null algorithm", NullPointerException.class, () -> p.getService("MessageDigest", null));
    }

    public void testProviderGetServiceByAlgorithm() {
        TestProvider p = newProvider();
        Provider.Service s = new Provider.Service(p, "MessageDigest", "DUMMY", Dummy.class.getName(), null, null);
        p.addService(s);
        assertSame("Provider.getService by algorithm", s, p.getService("MessageDigest", "DUMMY"));
        assertSame("Provider.getService case-insensitive", s, p.getService("MessageDigest", "dummy"));
    }

    public void testProviderGetServiceByAlias() {
        TestProvider p = newProvider();
        Provider.Service s = new Provider.Service(p, "MessageDigest", "DUMMY", Dummy.class.getName(), Arrays.asList("D1"), null);
        p.addService(s);
        assertSame("Provider.getService alias", s, p.getService("MessageDigest", "D1"));
    }

    public void testProviderGetServicesContains() {
        TestProvider p = newProvider();
        Provider.Service s = new Provider.Service(p, "MessageDigest", "DUMMY", Dummy.class.getName(), null, null);
        p.addService(s);
        assertTrue("Provider.getServices contains", p.getServices().contains(s));
    }

    public void testProviderGetServicesUnmodifiable() {
        TestProvider p = newProvider();
        assertThrows("Provider.getServices unmodifiable", UnsupportedOperationException.class, () -> p.getServices().clear());
    }

    public void testProviderPutServiceNull() {
        TestProvider p = newProvider();
        assertThrows("Provider.putService null", NullPointerException.class, () -> p.addService(null));
    }

    public void testProviderRemoveServiceNull() {
        TestProvider p = newProvider();
        assertThrows("Provider.removeService null", NullPointerException.class, () -> p.delService(null));
    }

    public void testProviderRemoveService() {
        TestProvider p = newProvider();
        Provider.Service s = new Provider.Service(p, "MessageDigest", "DUMMY", Dummy.class.getName(), Arrays.asList("D1"), null);
        p.addService(s);
        p.delService(s);
        assertNull("Provider.removeService algorithm gone", p.getService("MessageDigest", "DUMMY"));
        assertNull("Provider.removeService alias gone", p.getService("MessageDigest", "D1"));
    }

    public void testProviderServiceNewInstance() throws Exception {
        TestProvider p = newProvider();
        Provider.Service s = new Provider.Service(p, "MessageDigest", "DUMMY", Dummy.class.getName(), null, null);
        Object instance = s.newInstance(null);
        assertTrue("Provider.Service.newInstance returns Dummy", instance instanceof Dummy);
    }

    public void testProviderServiceGetters() {
        TestProvider p = newProvider();
        Provider.Service s = new Provider.Service(p, "Type", "Alg", "ClassName", Arrays.asList("Alias"),
                Collections.singletonMap("Attr", "Value"));
        assertEquals("Service.getType", "Type", s.getType());
        assertEquals("Service.getAlgorithm", "Alg", s.getAlgorithm());
        assertEquals("Service.getClassName", "ClassName", s.getClassName());
        assertSame("Service.getProvider", p, s.getProvider());
    }

    public void testProviderServiceGetAttribute() {
        TestProvider p = newProvider();
        Provider.Service s = new Provider.Service(p, "Type", "Alg", "ClassName", null,
                Collections.singletonMap("Attr", "Value"));
        assertEquals("Service.getAttribute", "Value", s.getAttribute("Attr"));
        assertNull("Service.getAttribute absent", s.getAttribute("Absent"));
    }

    public void testProviderServiceGetAttributeNull() {
        TestProvider p = newProvider();
        Provider.Service s = new Provider.Service(p, "Type", "Alg", "ClassName", null, null);
        assertThrows("Service.getAttribute null", NullPointerException.class, () -> s.getAttribute(null));
    }

    public void testProviderServiceConstructorNullProvider() {
        assertThrows("Service null provider", NullPointerException.class,
                () -> new Provider.Service(null, "T", "A", "C", null, null));
    }

    public void testProviderServiceConstructorNullType() {
        TestProvider p = newProvider();
        assertThrows("Service null type", NullPointerException.class,
                () -> new Provider.Service(p, null, "A", "C", null, null));
    }

    public void testProviderServiceConstructorNullAlgorithm() {
        TestProvider p = newProvider();
        assertThrows("Service null algorithm", NullPointerException.class,
                () -> new Provider.Service(p, "T", null, "C", null, null));
    }

    public void testProviderServiceConstructorNullClassName() {
        TestProvider p = newProvider();
        assertThrows("Service null className", NullPointerException.class,
                () -> new Provider.Service(p, "T", "A", null, null, null));
    }

    public void testProviderServiceSupportsParameter() {
        TestProvider p = newProvider();
        Provider.Service cipher = new Provider.Service(p, "Cipher", "X", Dummy.class.getName(), null, null);
        assertTrue("Cipher Service supports null parameter", cipher.supportsParameter(null));
        assertThrows("Cipher Service rejects non-Key", InvalidParameterException.class,
                () -> cipher.supportsParameter("not a key"));

        Provider.Service digest = new Provider.Service(p, "MessageDigest", "X", Dummy.class.getName(), null, null);
        assertThrows("MessageDigest Service rejects parameter", InvalidParameterException.class,
                () -> digest.supportsParameter(null));
    }

    public void testProviderServiceToString() {
        TestProvider p = newProvider();
        Provider.Service s = new Provider.Service(p, "Type", "Alg", "ClassName", null, null);
        String text = s.toString();
        assertNotNull("Service.toString non-null", text);
        assertTrue("Service.toString contains type", text.contains("Type.Alg"));
    }

    public void testMGF1SHA224NotNull() {
        assertNotNull("MGF1ParameterSpec.SHA224", MGF1ParameterSpec.SHA224);
    }

    public void testMGF1ConstantsDigestNames() {
        assertEquals("MGF1 SHA1", "SHA-1", MGF1ParameterSpec.SHA1.getDigestAlgorithm());
        assertEquals("MGF1 SHA224", "SHA-224", MGF1ParameterSpec.SHA224.getDigestAlgorithm());
        assertEquals("MGF1 SHA256", "SHA-256", MGF1ParameterSpec.SHA256.getDigestAlgorithm());
        assertEquals("MGF1 SHA384", "SHA-384", MGF1ParameterSpec.SHA384.getDigestAlgorithm());
        assertEquals("MGF1 SHA512", "SHA-512", MGF1ParameterSpec.SHA512.getDigestAlgorithm());
    }

    public void testMGF1ConstructorNull() {
        assertThrows("MGF1ParameterSpec null", NullPointerException.class, () -> new MGF1ParameterSpec(null));
    }

    public void testMGF1CustomDigest() {
        assertEquals("MGF1 custom digest", "SHA-512", new MGF1ParameterSpec("SHA-512").getDigestAlgorithm());
    }

    public void testSSLParametersCipherSuitesRoundTrip() {
        SSLParameters p = new SSLParameters();
        String[] suites = {"TLS_A", "TLS_B"};
        p.setCipherSuites(suites);
        assertTrue("SSLParameters cipher suites roundtrip", Arrays.equals(suites, p.getCipherSuites()));
    }

    public void testSSLParametersCipherSuitesNull() {
        SSLParameters p = new SSLParameters();
        p.setCipherSuites(null);
        assertNull("SSLParameters cipher suites null", p.getCipherSuites());
    }

    public void testSSLParametersProtocolsRoundTrip() {
        SSLParameters p = new SSLParameters();
        String[] protocols = {"TLSv1", "TLSv1.2"};
        p.setProtocols(protocols);
        assertTrue("SSLParameters protocols roundtrip", Arrays.equals(protocols, p.getProtocols()));
    }

    public void testSSLParametersProtocolsNull() {
        SSLParameters p = new SSLParameters();
        p.setProtocols(null);
        assertNull("SSLParameters protocols null", p.getProtocols());
    }

    public void testSSLParametersNeedClientAuth() {
        SSLParameters p = new SSLParameters();
        p.setNeedClientAuth(true);
        assertTrue("SSLParameters need client auth", p.getNeedClientAuth());
        assertFalse("SSLParameters need clears want", p.getWantClientAuth());
    }

    public void testSSLParametersWantClientAuth() {
        SSLParameters p = new SSLParameters();
        p.setWantClientAuth(true);
        assertTrue("SSLParameters want client auth", p.getWantClientAuth());
        assertFalse("SSLParameters want clears need", p.getNeedClientAuth());
    }

    public void testSSLParametersEndpointIdentification() {
        SSLParameters p = new SSLParameters();
        p.setEndpointIdentificationAlgorithm("HTTPS");
        assertEquals("SSLParameters endpoint identification", "HTTPS", p.getEndpointIdentificationAlgorithm());
        p.setEndpointIdentificationAlgorithm(null);
        assertNull("SSLParameters endpoint identification cleared", p.getEndpointIdentificationAlgorithm());
    }

    public void testSSLParametersAlgorithmConstraintsNull() {
        SSLParameters p = new SSLParameters();
        p.setAlgorithmConstraints(null);
        assertNull("SSLParameters algorithm constraints null", p.getAlgorithmConstraints());
    }

    public void testSSLParametersEmptyArrays() {
        SSLParameters p = new SSLParameters();
        p.setCipherSuites(new String[0]);
        p.setProtocols(new String[0]);
        assertEquals("SSLParameters empty cipher suites", 0L, (long) p.getCipherSuites().length);
        assertEquals("SSLParameters empty protocols", 0L, (long) p.getProtocols().length);
    }
}
