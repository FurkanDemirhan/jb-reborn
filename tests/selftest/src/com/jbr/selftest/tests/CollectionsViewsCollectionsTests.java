package com.jbr.selftest.tests;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Collection;
import java.util.Comparator;
import java.util.Deque;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.NavigableMap;
import java.util.NavigableSet;
import java.util.NoSuchElementException;
import java.util.Queue;
import java.util.Random;
import java.util.Set;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertNull;
import static com.jbr.selftest.JbrCheck.assertSame;
import static com.jbr.selftest.JbrCheck.assertTrue;
import static com.jbr.selftest.JbrCheck.fail;

public class CollectionsViewsCollectionsTests {

    private interface Action {
        void run() throws Throwable;
    }

    private static void expect(String msg, Class<? extends Throwable> type, Action action) {
        try {
            action.run();
        } catch (Throwable t) {
            if (type.isInstance(t)) {
                return;
            }
            fail(msg + " threw " + t.getClass().getName());
            return;
        }
        fail(msg + " did not throw");
    }

    @SuppressWarnings("unchecked")
    private static <T> T roundTrip(T object) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ObjectOutputStream out = new ObjectOutputStream(bytes);
        out.writeObject(object);
        out.close();
        ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()));
        return (T) in.readObject();
    }

    // ---------- empty views ----------










    // ---------- singletons and nCopies ----------





    // ---------- unmodifiable views ----------









    // ---------- synchronized views ----------








    // ---------- checked views ----------








    // ---------- algorithms ----------


























    public void testAddAll() {
        List<Integer> list = new ArrayList<Integer>();
        assertTrue("addAll changes list", Collections.addAll(list, 1, 2, 3));
        assertEquals("addAll result", Arrays.asList(1, 2, 3), list);
        Set<Integer> set = new HashSet<Integer>();
        assertTrue("addAll changes set", Collections.addAll(set, 1));
        assertFalse("addAll duplicate set", Collections.addAll(set, 1));
    }

    public void testFrequency() {
        List<Integer> list = Arrays.asList(1, 1, 2, (Integer) null);
        assertEquals("frequency repeated", 2, Collections.frequency(list, 1));
        assertEquals("frequency null", 1, Collections.frequency(list, null));
        assertEquals("frequency absent", 0, Collections.frequency(list, 9));
        assertEquals("frequency empty", 0, Collections.frequency(Collections.emptyList(), 1));
        expect("frequency null collection", NullPointerException.class, () -> Collections.frequency(null, 1));
    }

    public void testNewSetFromMap() {
        Map<String, Boolean> map = new HashMap<String, Boolean>();
        Set<String> set = Collections.newSetFromMap(map);
        assertTrue("newSetFromMap add", set.add("a"));
        assertEquals("newSetFromMap writes map", Boolean.TRUE, map.get("a"));
        assertFalse("newSetFromMap duplicate", set.add("a"));
        assertTrue("newSetFromMap contains", set.contains("a"));
        assertTrue("newSetFromMap remove", set.remove("a"));
        assertTrue("newSetFromMap remove clears map", map.isEmpty());
    }

    public void testNewSetFromMapNotEmpty() {
        Map<String, Boolean> map = new HashMap<String, Boolean>();
        map.put("a", Boolean.TRUE);
        expect("newSetFromMap not empty", IllegalArgumentException.class, () -> Collections.newSetFromMap(map));
    }

    public void testAsLifoQueue() {
        Deque<Integer> deque = new ArrayDeque<Integer>();
        Queue<Integer> queue = Collections.asLifoQueue(deque);
        assertTrue("asLifoQueue offer 1", queue.offer(1));
        assertTrue("asLifoQueue offer 2", queue.offer(2));
        assertEquals("asLifoQueue peek is last", Integer.valueOf(2), queue.peek());
        assertEquals("asLifoQueue poll is last", Integer.valueOf(2), queue.poll());
        assertEquals("asLifoQueue poll then first", Integer.valueOf(1), queue.poll());
        assertNull("asLifoQueue empty poll", queue.poll());
    }

    // ---------- serialization round trips ----------

    public void testSingletonListSerialization() throws Exception {
        List<String> copy = roundTrip(Collections.singletonList("x"));
        assertEquals("singletonList serialized", Collections.singletonList("x"), copy);
        expect("singletonList serialized stays immutable", UnsupportedOperationException.class, () -> copy.add("y"));
    }

    public void testUnmodifiableListSerialization() throws Exception {
        List<Integer> copy = roundTrip(Collections.unmodifiableList(new ArrayList<Integer>(Arrays.asList(1, 2))));
        assertEquals("unmodifiableList serialized keeps elements", Arrays.asList(1, 2), copy);
        expect("unmodifiableList serialized stays unmodifiable", UnsupportedOperationException.class,
                () -> copy.add(3));
    }
}
