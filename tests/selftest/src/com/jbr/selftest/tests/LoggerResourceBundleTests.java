package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.MissingResourceException;
import java.util.PropertyResourceBundle;
import java.util.ResourceBundle;
import java.util.function.Supplier;
import java.util.logging.Filter;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

public class LoggerResourceBundleTests {

    static class CapturingHandler extends Handler {
        final List<LogRecord> records = new ArrayList<LogRecord>();

        @Override
        public void publish(LogRecord record) {
            records.add(record);
        }

        @Override
        public void flush() {
        }

        @Override
        public void close() {
        }
    }

    private static Logger newLogger() {
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        logger.setLevel(Level.ALL);
        return logger;
    }

    private static CapturingHandler capture(Logger logger) {
        CapturingHandler handler = new CapturingHandler();
        handler.setLevel(Level.ALL);
        logger.addHandler(handler);
        return handler;
    }

    public void testLoggerAnonymousNameIsNull() {
        assertNull("anonymous logger name", Logger.getAnonymousLogger().getName());
    }

    public void testLoggerInitialLevelIsNull() {
        assertNull("anonymous logger initial level", Logger.getAnonymousLogger().getLevel());
    }

    public void testLoggerSetAndGetLevel() {
        Logger logger = Logger.getAnonymousLogger();
        logger.setLevel(Level.WARNING);
        assertEquals("logger level", Level.WARNING, logger.getLevel());
    }

    public void testLoggerIsLoggableAtExplicitLevel() {
        Logger logger = Logger.getAnonymousLogger();
        logger.setLevel(Level.WARNING);
        assertFalse("INFO below WARNING", logger.isLoggable(Level.INFO));
        assertTrue("WARNING is loggable", logger.isLoggable(Level.WARNING));
        assertTrue("SEVERE is loggable", logger.isLoggable(Level.SEVERE));
    }

    public void testLoggerIsLoggableOff() {
        Logger logger = Logger.getAnonymousLogger();
        logger.setLevel(Level.OFF);
        assertFalse("SEVERE when OFF", logger.isLoggable(Level.SEVERE));
    }

    public void testLoggerIsLoggableAll() {
        Logger logger = Logger.getAnonymousLogger();
        logger.setLevel(Level.ALL);
        assertTrue("FINEST when ALL", logger.isLoggable(Level.FINEST));
    }

    public void testLoggerAddAndGetHandlers() {
        Logger logger = newLogger();
        CapturingHandler handler = new CapturingHandler();
        logger.addHandler(handler);
        Handler[] handlers = logger.getHandlers();
        assertEquals("handler count", 1, handlers.length);
        assertSame("handler identity", handler, handlers[0]);
    }

    public void testLoggerRemoveHandler() {
        Logger logger = newLogger();
        CapturingHandler handler = new CapturingHandler();
        logger.addHandler(handler);
        logger.removeHandler(handler);
        assertEquals("handler count after remove", 0, logger.getHandlers().length);
    }

    public void testLoggerAddNullHandlerThrows() {
        final Logger logger = newLogger();
        assertThrows("addHandler null", NullPointerException.class, new Block() {
            public void run() {
                logger.addHandler(null);
            }
        });
    }

    public void testLoggerRemoveNullHandlerIsNoOp() {
        Logger logger = newLogger();
        logger.removeHandler(null);
        assertEquals("handler count", 0, logger.getHandlers().length);
    }

    public void testLoggerUseParentHandlersDefault() {
        assertTrue("useParentHandlers default", Logger.getAnonymousLogger().getUseParentHandlers());
    }

    public void testLoggerSetUseParentHandlers() {
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        assertFalse("useParentHandlers after set", logger.getUseParentHandlers());
    }

    public void testLoggerParentIsNotNullForAnonymous() {
        assertNotNull("anonymous logger parent", Logger.getAnonymousLogger().getParent());
    }

    public void testLoggerSetParentNullThrows() {
        final Logger logger = Logger.getAnonymousLogger();
        assertThrows("setParent null", NullPointerException.class, new Block() {
            public void run() {
                logger.setParent(null);
            }
        });
    }

    public void testLoggerFilter() {
        Logger logger = newLogger();
        assertNull("filter default", logger.getFilter());
        Filter filter = new Filter() {
            public boolean isLoggable(LogRecord record) {
                return true;
            }
        };
        logger.setFilter(filter);
        assertSame("filter getter", filter, logger.getFilter());
    }

    public void testLoggerInfoPublishesRecord() {
        Logger logger = newLogger();
        CapturingHandler handler = capture(logger);
        logger.info("hello");
        assertEquals("record count", 1, handler.records.size());
        assertEquals("record level", Level.INFO, handler.records.get(0).getLevel());
        assertEquals("record message", "hello", handler.records.get(0).getMessage());
    }

    public void testLoggerFineNotPublishedAtInfo() {
        Logger logger = newLogger();
        logger.setLevel(Level.INFO);
        CapturingHandler handler = capture(logger);
        logger.fine("hidden");
        assertEquals("record count", 0, handler.records.size());
    }

    public void testLoggerFinePublishedAtFine() {
        Logger logger = newLogger();
        logger.setLevel(Level.FINE);
        CapturingHandler handler = capture(logger);
        logger.fine("shown");
        assertEquals("record count", 1, handler.records.size());
        assertEquals("record level", Level.FINE, handler.records.get(0).getLevel());
    }

    public void testLoggerConvenienceLevels() {
        Logger logger = newLogger();
        CapturingHandler handler = capture(logger);
        logger.severe("s");
        logger.warning("w");
        logger.info("i");
        logger.config("c");
        logger.fine("f");
        logger.finer("fr");
        logger.finest("fi");
        assertEquals("record count", 7, handler.records.size());
        assertEquals("level 0", Level.SEVERE, handler.records.get(0).getLevel());
        assertEquals("level 1", Level.WARNING, handler.records.get(1).getLevel());
        assertEquals("level 2", Level.INFO, handler.records.get(2).getLevel());
        assertEquals("level 3", Level.CONFIG, handler.records.get(3).getLevel());
        assertEquals("level 4", Level.FINE, handler.records.get(4).getLevel());
        assertEquals("level 5", Level.FINER, handler.records.get(5).getLevel());
        assertEquals("level 6", Level.FINEST, handler.records.get(6).getLevel());
    }

    public void testLoggerLogWithLevelAndMessage() {
        Logger logger = newLogger();
        CapturingHandler handler = capture(logger);
        logger.log(Level.WARNING, "warn");
        assertEquals("record level", Level.WARNING, handler.records.get(0).getLevel());
        assertEquals("record message", "warn", handler.records.get(0).getMessage());
    }

    public void testLoggerLogWithParameter() {
        Logger logger = newLogger();
        CapturingHandler handler = capture(logger);
        logger.log(Level.WARNING, "value {0}", Integer.valueOf(5));
        LogRecord record = handler.records.get(0);
        assertEquals("parameter count", 1, record.getParameters().length);
        assertEquals("parameter", Integer.valueOf(5), record.getParameters()[0]);
    }

    public void testLoggerLogWithParameterArray() {
        Logger logger = newLogger();
        CapturingHandler handler = capture(logger);
        logger.log(Level.WARNING, "values {0} {1}", new Object[] { "a", "b" });
        LogRecord record = handler.records.get(0);
        assertEquals("parameter count", 2, record.getParameters().length);
        assertEquals("parameter 0", "a", record.getParameters()[0]);
        assertEquals("parameter 1", "b", record.getParameters()[1]);
    }

    public void testLoggerLogWithThrowable() {
        Logger logger = newLogger();
        CapturingHandler handler = capture(logger);
        RuntimeException thrown = new RuntimeException("boom");
        logger.log(Level.WARNING, "failed", thrown);
        assertSame("thrown", thrown, handler.records.get(0).getThrown());
    }

    public void testLoggerLogRecordDirectly() {
        Logger logger = newLogger();
        CapturingHandler handler = capture(logger);
        LogRecord record = new LogRecord(Level.INFO, "direct");
        logger.log(record);
        assertEquals("record count", 1, handler.records.size());
        assertSame("record identity", record, handler.records.get(0));
    }

    public void testLoggerFilterRejectsRecord() {
        Logger logger = newLogger();
        CapturingHandler handler = capture(logger);
        logger.setFilter(new Filter() {
            public boolean isLoggable(LogRecord record) {
                return "yes".equals(record.getMessage());
            }
        });
        logger.info("no");
        logger.info("yes");
        assertEquals("record count", 1, handler.records.size());
        assertEquals("record message", "yes", handler.records.get(0).getMessage());
    }

    public void testLoggerEntering() {
        Logger logger = newLogger();
        CapturingHandler handler = capture(logger);
        logger.entering("com.example.C", "m");
        LogRecord record = handler.records.get(0);
        assertEquals("entering level", Level.FINER, record.getLevel());
        assertEquals("entering message", "ENTRY", record.getMessage());
        assertEquals("entering source class", "com.example.C", record.getSourceClassName());
        assertEquals("entering source method", "m", record.getSourceMethodName());
    }

    public void testLoggerEnteringWithParameter() {
        Logger logger = newLogger();
        CapturingHandler handler = capture(logger);
        logger.entering("C", "m", (Object) "x");
        LogRecord record = handler.records.get(0);
        assertEquals("entering message", "ENTRY {0}", record.getMessage());
        assertEquals("entering parameter", "x", record.getParameters()[0]);
    }

    public void testLoggerEnteringWithParameters() {
        Logger logger = newLogger();
        CapturingHandler handler = capture(logger);
        logger.entering("C", "m", new Object[] { "a", "b" });
        LogRecord record = handler.records.get(0);
        assertEquals("entering message", "ENTRY {0} {1}", record.getMessage());
        assertEquals("entering parameter count", 2, record.getParameters().length);
    }

    public void testLoggerExiting() {
        Logger logger = newLogger();
        CapturingHandler handler = capture(logger);
        logger.exiting("C", "m");
        assertEquals("exiting message", "RETURN", handler.records.get(0).getMessage());
    }

    public void testLoggerExitingWithResult() {
        Logger logger = newLogger();
        CapturingHandler handler = capture(logger);
        logger.exiting("C", "m", Integer.valueOf(3));
        LogRecord record = handler.records.get(0);
        assertEquals("exiting message", "RETURN {0}", record.getMessage());
        assertEquals("exiting result", Integer.valueOf(3), record.getParameters()[0]);
    }

    public void testLoggerThrowing() {
        Logger logger = newLogger();
        CapturingHandler handler = capture(logger);
        IllegalStateException thrown = new IllegalStateException("bad");
        logger.throwing("C", "m", thrown);
        LogRecord record = handler.records.get(0);
        assertEquals("throwing message", "THROW", record.getMessage());
        assertSame("throwing throwable", thrown, record.getThrown());
    }

    public void testLoggerLogp() {
        Logger logger = newLogger();
        CapturingHandler handler = capture(logger);
        logger.logp(Level.WARNING, "C", "m", "msg");
        LogRecord record = handler.records.get(0);
        assertEquals("logp source class", "C", record.getSourceClassName());
        assertEquals("logp source method", "m", record.getSourceMethodName());
        assertEquals("logp message", "msg", record.getMessage());
    }

    public void testLoggerLogpWithParameter() {
        Logger logger = newLogger();
        CapturingHandler handler = capture(logger);
        logger.logp(Level.WARNING, "C", "m", "msg {0}", "p");
        assertEquals("logp parameter", "p", handler.records.get(0).getParameters()[0]);
    }

    public void testLoggerLogpWithParameters() {
        Logger logger = newLogger();
        CapturingHandler handler = capture(logger);
        logger.logp(Level.WARNING, "C", "m", "msg", new Object[] { "a", "b" });
        assertEquals("logp parameter count", 2, handler.records.get(0).getParameters().length);
    }

    public void testLoggerLogpWithThrowable() {
        Logger logger = newLogger();
        CapturingHandler handler = capture(logger);
        RuntimeException thrown = new RuntimeException("boom");
        logger.logp(Level.WARNING, "C", "m", "msg", thrown);
        assertSame("logp throwable", thrown, handler.records.get(0).getThrown());
    }

    public void testLoggerLogrbUnknownBundleName() {
        Logger logger = newLogger();
        CapturingHandler handler = capture(logger);
        logger.logrb(Level.WARNING, "C", "m", "jbr.no.such.Bundle", "msg");
        LogRecord record = handler.records.get(0);
        assertEquals("logrb bundle name", "jbr.no.such.Bundle", record.getResourceBundleName());
        assertNull("logrb bundle missing", record.getResourceBundle());
    }

    public void testLoggerLogrbWithResourceBundle() {
        Logger logger = newLogger();
        CapturingHandler handler = capture(logger);
        ResourceBundle bundle = new java.util.ListResourceBundle() {
            protected Object[][] getContents() {
                return new Object[][] { { "k", "v" } };
            }
        };
        RuntimeException thrown = new RuntimeException("boom");
        logger.logrb(Level.WARNING, "C", "m", bundle, "msg", thrown);
        LogRecord record = handler.records.get(0);
        assertSame("logrb resource bundle", bundle, record.getResourceBundle());
        assertSame("logrb throwable", thrown, record.getThrown());
    }

    public void testLoggerSupplierInfo() {
        Logger logger = newLogger();
        CapturingHandler handler = capture(logger);
        final int[] calls = { 0 };
        logger.info(new Supplier<String>() {
            public String get() {
                calls[0]++;
                return "supplied";
            }
        });
        assertEquals("supplier calls", 1, calls[0]);
        assertEquals("supplier message", "supplied", handler.records.get(0).getMessage());
    }

    public void testLoggerSupplierNotCalledWhenNotLoggable() {
        Logger logger = newLogger();
        logger.setLevel(Level.INFO);
        final int[] calls = { 0 };
        logger.fine(new Supplier<String>() {
            public String get() {
                calls[0]++;
                return "hidden";
            }
        });
        assertEquals("supplier calls", 0, calls[0]);
    }

    public void testLoggerSupplierLogWithThrowable() {
        Logger logger = newLogger();
        CapturingHandler handler = capture(logger);
        RuntimeException thrown = new RuntimeException("boom");
        logger.log(Level.WARNING, thrown, new Supplier<String>() {
            public String get() {
                return "supplied";
            }
        });
        LogRecord record = handler.records.get(0);
        assertEquals("supplier message", "supplied", record.getMessage());
        assertSame("supplier throwable", thrown, record.getThrown());
    }

    public void testLoggerSupplierLogp() {
        Logger logger = newLogger();
        CapturingHandler handler = capture(logger);
        logger.logp(Level.WARNING, "C", "m", new Supplier<String>() {
            public String get() {
                return "supplied";
            }
        });
        LogRecord record = handler.records.get(0);
        assertEquals("supplier logp message", "supplied", record.getMessage());
        assertEquals("supplier logp class", "C", record.getSourceClassName());
    }

    public void testLoggerSupplierLogpWithThrowable() {
        Logger logger = newLogger();
        CapturingHandler handler = capture(logger);
        RuntimeException thrown = new RuntimeException("boom");
        logger.logp(Level.WARNING, "C", "m", thrown, new Supplier<String>() {
            public String get() {
                return "supplied";
            }
        });
        LogRecord record = handler.records.get(0);
        assertEquals("supplier logp message", "supplied", record.getMessage());
        assertSame("supplier logp throwable", thrown, record.getThrown());
    }

    public void testListResourceBundleContents() {
        ResourceBundle bundle = new java.util.ListResourceBundle() {
            protected Object[][] getContents() {
                return new Object[][] { { "one", "1" }, { "two", Integer.valueOf(2) } };
            }
        };
        assertEquals("bundle string", "1", bundle.getString("one"));
        assertEquals("bundle object", Integer.valueOf(2), bundle.getObject("two"));
        assertTrue("bundle contains one", bundle.containsKey("one"));
        assertTrue("bundle keys", bundle.keySet().contains("two"));
    }

    public void testListResourceBundleMissingKey() {
        final ResourceBundle bundle = new java.util.ListResourceBundle() {
            protected Object[][] getContents() {
                return new Object[][] { { "one", "1" } };
            }
        };
        assertThrows("missing bundle key", MissingResourceException.class, new Block() {
            public void run() {
                bundle.getObject("absent");
            }
        });
    }

    public void testPropertyResourceBundle() throws Exception {
        ResourceBundle bundle = new PropertyResourceBundle(new StringReader("a=1\nb=two\n"));
        assertEquals("property a", "1", bundle.getString("a"));
        assertEquals("property b", "two", bundle.getString("b"));
    }

    public void testGetBundleMissingThrows() {
        assertThrows("missing bundle name", MissingResourceException.class, new Block() {
            public void run() {
                ResourceBundle.getBundle("jbr.no.such.Bundle");
            }
        });
    }
}
