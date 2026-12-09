package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;
import java.lang.reflect.*;
import java.util.*;

public class ReflectProxyTests {
    public ReflectProxyTests() {}

    private static R4Echo echo(R4Handler h) {
        return (R4Echo) Proxy.newProxyInstance(ReflectProxyTests.class.getClassLoader(), new Class[]{R4Echo.class}, h);
    }

    public void testNewProxyNotNull() {
        assertNotNull("proxy instance", echo(new R4Handler()));
    }

    public void testProxyImplementsInterface() {
        assertTrue("proxy is R4Echo", R4Echo.class.isInstance(echo(new R4Handler())));
    }

    public void testProxyIsProxyClass() {
        assertTrue("proxy class detected", Proxy.isProxyClass(echo(new R4Handler()).getClass()));
    }

    public void testGetInvocationHandlerSame() {
        R4Handler h = new R4Handler();
        assertSame("handler returned", h, Proxy.getInvocationHandler(echo(h)));
    }

    public void testEchoReturnsHandlerValue() {
        assertEquals("echo result", "echo:x", echo(new R4Handler()).echo("x"));
    }

    public void testEchoHandlerMethodName() {
        R4Handler h = new R4Handler();
        echo(h).echo("x");
        assertEquals("handler method", "echo", h.lastMethod.getName());
    }

    public void testEchoHandlerArgsLength() {
        R4Handler h = new R4Handler();
        echo(h).echo("x");
        assertEquals("echo args length", 1L, (long) h.lastArgs.length);
        assertEquals("echo arg", "x", h.lastArgs[0]);
    }

    public void testAddReturnsHandlerValue() {
        assertEquals("add result", 5L, (long) echo(new R4Handler()).add(2, 3));
    }

    public void testAddHandlerArgs() {
        R4Handler h = new R4Handler();
        echo(h).add(2, 3);
        assertEquals("add args length", 2L, (long) h.lastArgs.length);
        assertEquals("add arg0", 2, h.lastArgs[0]);
        assertEquals("add arg1", 3, h.lastArgs[1]);
    }

    public void testFailThrowsIllegalState() {
        assertThrows("handler runtime exception", IllegalStateException.class, new Block() {
            public void run() throws Throwable {
                echo(new R4Handler()).fail();
            }
        });
    }

    public void testFailHandlerCalled() {
        R4Handler h = new R4Handler();
        try {
            echo(h).fail();
        } catch (IllegalStateException expected) {
        }
        assertEquals("fail called once", 1L, (long) h.calls);
    }

    public void testPingHandlerArgsNull() {
        R4Handler h = new R4Handler();
        echo(h).ping();
        assertNull("no-arg handler args", h.lastArgs);
    }

    public void testPingReturnsNull() {
        R4Handler h = new R4Handler();
        echo(h).ping();
        assertEquals("ping method", "ping", h.lastMethod.getName());
    }

    public void testEqualsSelfTrue() {
        R4Echo p = echo(new R4Handler());
        assertTrue("proxy equals itself", p.equals(p));
    }

    public void testEqualsOtherFalse() {
        R4Echo p = echo(new R4Handler());
        assertFalse("proxy not equal to object", p.equals(new Object()));
    }

    public void testEqualsNullFalse() {
        R4Echo p = echo(new R4Handler());
        assertFalse("proxy not equal to null", p.equals(null));
    }

    public void testHashCodeHandlerValue() {
        assertEquals("proxy hash", 123L, (long) echo(new R4Handler()).hashCode());
    }

    public void testHashCodeStable() {
        R4Echo p = echo(new R4Handler());
        assertEquals("proxy hash stable", (long) p.hashCode(), (long) p.hashCode());
    }

    public void testToStringHandlerValue() {
        assertEquals("proxy toString", "proxy!", echo(new R4Handler()).toString());
    }

    public void testGetProxyClassIsProxyClass() throws Exception {
        Class<?> c = Proxy.getProxyClass(ReflectProxyTests.class.getClassLoader(), R4Echo.class);
        assertTrue("getProxyClass is proxy", Proxy.isProxyClass(c));
    }

    public void testGetProxyClassImplementsInterface() throws Exception {
        Class<?> c = Proxy.getProxyClass(ReflectProxyTests.class.getClassLoader(), R4Echo.class);
        assertTrue("proxy class implements interface", R4Echo.class.isAssignableFrom(c));
    }

    public void testGetProxyClassInterfacesLength() throws Exception {
        Class<?> c = Proxy.getProxyClass(ReflectProxyTests.class.getClassLoader(), R4Echo.class);
        assertEquals("proxy interfaces", 1L, (long) c.getInterfaces().length);
    }

    public void testGetProxyClassSuperclassProxy() throws Exception {
        Class<?> c = Proxy.getProxyClass(ReflectProxyTests.class.getClassLoader(), R4Echo.class);
        assertSame("proxy superclass", Proxy.class, c.getSuperclass());
    }

    public void testProxyClassSuperclassProxy() {
        assertSame("instance superclass", Proxy.class, echo(new R4Handler()).getClass().getSuperclass());
    }

    public void testNewProxyInstanceNonInterfaceThrows() {
        assertThrows("non-interface", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                Proxy.newProxyInstance(ReflectProxyTests.class.getClassLoader(), new Class[]{String.class}, new R4Handler());
            }
        });
    }

    public void testNewProxyInstanceNullInterfacesThrows() {
        assertThrows("null interfaces", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                Proxy.newProxyInstance(ReflectProxyTests.class.getClassLoader(), null, new R4Handler());
            }
        });
    }

    public void testNewProxyInstanceNullHandlerThrows() {
        assertThrows("null handler", NullPointerException.class, new Block() {
            public void run() throws Throwable {
                Proxy.newProxyInstance(ReflectProxyTests.class.getClassLoader(), new Class[]{R4Echo.class}, null);
            }
        });
    }

    public void testGetInvocationHandlerNonProxyThrows() {
        assertThrows("non-proxy handler", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                Proxy.getInvocationHandler(new Object());
            }
        });
    }

    public void testIsProxyClassFalseForObject() {
        assertFalse("Object is not proxy", Proxy.isProxyClass(Object.class));
    }

    public void testIsProxyClassTrueForProxy() {
        assertTrue("proxy is proxy", Proxy.isProxyClass(echo(new R4Handler()).getClass()));
    }

    public void testMultipleInterfacesBothImplemented() {
        R4Handler h = new R4Handler();
        Object p = Proxy.newProxyInstance(ReflectProxyTests.class.getClassLoader(), new Class[]{R4Echo.class, R4Named.class}, h);
        assertTrue("implements R4Echo", R4Echo.class.isInstance(p));
        assertTrue("implements R4Named", R4Named.class.isInstance(p));
    }

    public void testMultipleInterfacesNameMethod() {
        R4Handler h = new R4Handler();
        R4Named p = (R4Named) Proxy.newProxyInstance(ReflectProxyTests.class.getClassLoader(), new Class[]{R4Echo.class, R4Named.class}, h);
        assertEquals("named method", "named", p.name());
    }

    public void testHandlerCallsCount() {
        R4Handler h = new R4Handler();
        R4Echo p = echo(h);
        p.echo("a");
        p.add(1, 2);
        assertEquals("handler calls", 2L, (long) h.calls);
    }

    public void testHandlerLastMethodAfterEcho() {
        R4Handler h = new R4Handler();
        echo(h).echo("a");
        assertEquals("last method echo", "echo", h.lastMethod.getName());
    }

    public void testHandlerLastArgsAfterAdd() {
        R4Handler h = new R4Handler();
        echo(h).add(4, 5);
        assertEquals("last args length", 2L, (long) h.lastArgs.length);
    }

    public void testHandlerMethodDeclaringClass() {
        R4Handler h = new R4Handler();
        echo(h).echo("a");
        assertEquals("declaring class", R4Echo.class, h.lastMethod.getDeclaringClass());
    }

    public void testHandlerArgsForTwoArgs() {
        R4Handler h = new R4Handler();
        echo(h).add(7, 8);
        assertEquals("arg0", 7, h.lastArgs[0]);
        assertEquals("arg1", 8, h.lastArgs[1]);
    }
}

interface R4Echo {
    String echo(String s);
    int add(int a, int b);
    void fail();
    void ping();
}

interface R4Named {
    String name();
}

class R4Handler implements InvocationHandler {
    int calls;
    Method lastMethod;
    Object[] lastArgs;

    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        calls++;
        lastMethod = method;
        lastArgs = args;
        String n = method.getName();
        if (n.equals("echo")) return "echo:" + args[0];
        if (n.equals("add")) return ((Integer) args[0]) + ((Integer) args[1]);
        if (n.equals("fail")) throw new IllegalStateException("boom");
        if (n.equals("ping")) return null;
        if (n.equals("equals")) return proxy == args[0];
        if (n.equals("hashCode")) return 123;
        if (n.equals("toString")) return "proxy!";
        if (n.equals("name")) return "named";
        return null;
    }
}
