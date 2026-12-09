package com.jbr.selftest.tests;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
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

/**
 * Edge cases and view semantics for {@link java.util.Collections}.
 *
 * <p>The focus is on the navigable/sorted wrappers: a wrapper must be a
 * <em>view</em> of the backing collection (changes made through one side are
 * visible from the other), and the read-only wrappers must reject every
 * mutator. The rest covers the Java 6/7 Collections API: boundaries, documented
 * exceptions and round trips.</p>
 */
public class CollectionsViewsEdgeTests {

    private interface ThrowingBlock {
        void run() throws Throwable;
    }

    private static void expectThrows(String msg, Class<? extends Throwable> expected, ThrowingBlock block) {
        try {
            block.run();
        } catch (Throwable t) {
            if (expected.isInstance(t)) {
                return;
            }
            fail(msg + ": expected " + expected.getSimpleName() + " but got " + t.getClass().getName());
            return;
        }
        fail(msg + ": expected " + expected.getSimpleName() + " but nothing was thrown");
    }

    private static final Comparator<Integer> REVERSE_INT = new Comparator<Integer>() {
        @Override
        public int compare(Integer a, Integer b) {
            return b.compareTo(a);
        }
    };

    private static NavigableMap<Integer, String> sampleMap() {
        NavigableMap<Integer, String> m = new TreeMap<Integer, String>();
        m.put(1, "one");
        m.put(2, "two");
        m.put(3, "three");
        m.put(4, "four");
        m.put(5, "five");
        return m;
    }

    private static NavigableSet<Integer> sampleSet() {
        NavigableSet<Integer> s = new TreeSet<Integer>();
        for (int i = 1; i <= 5; i++) {
            s.add(i);
        }
        return s;
    }

    private static <T> List<T> listOf(T... items) {
        return new ArrayList<T>(Arrays.asList(items));
    }

    private static Object roundTrip(Object value) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ObjectOutputStream out = new ObjectOutputStream(bytes);
        out.writeObject(value);
        out.close();
        ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()));
        return in.readObject();
    }

    // ------------------------------------------------------------------
    // Empty views
    // ------------------------------------------------------------------

    public void testEmptyNavigableMapBasics() {
        NavigableMap<Integer, String> m = Collections.emptyNavigableMap();
        assertTrue("emptyNavigableMap.isEmpty", m.isEmpty());
        assertEquals("emptyNavigableMap.size", 0, m.size());
        assertNull("emptyNavigableMap.comparator", m.comparator());
        assertNull("emptyNavigableMap.get", m.get(1));
        assertFalse("emptyNavigableMap.containsKey", m.containsKey(1));
        assertFalse("emptyNavigableMap.containsValue", m.containsValue("one"));
        assertTrue("emptyNavigableMap.keySet", m.keySet().isEmpty());
        assertTrue("emptyNavigableMap.values", m.values().isEmpty());
        assertTrue("emptyNavigableMap.entrySet", m.entrySet().isEmpty());
        assertTrue("emptyNavigableMap.navigableKeySet", m.navigableKeySet().isEmpty());
        assertTrue("emptyNavigableMap.descendingKeySet", m.descendingKeySet().isEmpty());
        assertTrue("emptyNavigableMap.descendingMap", m.descendingMap().isEmpty());
    }

    public void testEmptyNavigableMapFirstKeyThrows() {
        final NavigableMap<Integer, String> m = Collections.emptyNavigableMap();
        expectThrows("emptyNavigableMap.firstKey", NoSuchElementException.class, () -> m.firstKey());
        expectThrows("emptyNavigableMap.lastKey", NoSuchElementException.class, () -> m.lastKey());
        assertNull("emptyNavigableMap.firstEntry", m.firstEntry());
        assertNull("emptyNavigableMap.lastEntry", m.lastEntry());
    }

    public void testEmptyNavigableMapNavigationReturnsNull() {
        NavigableMap<Integer, String> m = Collections.emptyNavigableMap();
        assertNull("lowerKey", m.lowerKey(1));
        assertNull("floorKey", m.floorKey(1));
        assertNull("ceilingKey", m.ceilingKey(1));
        assertNull("higherKey", m.higherKey(1));
        assertNull("lowerEntry", m.lowerEntry(1));
        assertNull("floorEntry", m.floorEntry(1));
        assertNull("ceilingEntry", m.ceilingEntry(1));
        assertNull("higherEntry", m.higherEntry(1));
    }

    public void testEmptyNavigableMapRangesStayEmpty() {
        NavigableMap<Integer, String> m = Collections.emptyNavigableMap();
        assertTrue("headMap", m.headMap(1, true).isEmpty());
        assertTrue("tailMap", m.tailMap(1, true).isEmpty());
        assertTrue("subMap", m.subMap(0, true, 10, true).isEmpty());
        assertTrue("headMap sorted", m.headMap(1).isEmpty());
        assertTrue("tailMap sorted", m.tailMap(1).isEmpty());
        assertTrue("subMap sorted", m.subMap(0, 10).isEmpty());
    }

    public void testEmptyNavigableMapIsImmutable() {
        final NavigableMap<Integer, String> m = Collections.emptyNavigableMap();
        expectThrows("put", UnsupportedOperationException.class, () -> m.put(1, "one"));
        expectThrows("clear", UnsupportedOperationException.class, () -> m.clear());
        expectThrows("keySet.remove", UnsupportedOperationException.class, () -> m.keySet().remove(1));
        expectThrows("navigableKeySet.add", UnsupportedOperationException.class, () -> m.navigableKeySet().add(1));
        expectThrows("descendingMap.put", UnsupportedOperationException.class, () -> m.descendingMap().put(1, "one"));
    }

    public void testEmptyNavigableSetBasics() {
        NavigableSet<Integer> s = Collections.emptyNavigableSet();
        assertTrue("isEmpty", s.isEmpty());
        assertEquals("size", 0, s.size());
        assertNull("comparator", s.comparator());
        assertFalse("contains", s.contains(1));
        assertTrue("descendingSet", s.descendingSet().isEmpty());
        assertFalse("descendingIterator", s.descendingIterator().hasNext());
        assertFalse("iterator", s.iterator().hasNext());
    }

    public void testEmptyNavigableSetFirstLastThrow() {
        final NavigableSet<Integer> s = Collections.emptyNavigableSet();
        expectThrows("first", NoSuchElementException.class, () -> s.first());
        expectThrows("last", NoSuchElementException.class, () -> s.last());
    }

    public void testEmptyNavigableSetNavigationReturnsNull() {
        NavigableSet<Integer> s = Collections.emptyNavigableSet();
        assertNull("lower", s.lower(1));
        assertNull("floor", s.floor(1));
        assertNull("ceiling", s.ceiling(1));
        assertNull("higher", s.higher(1));
    }

    public void testEmptyNavigableSetRangesStayEmpty() {
        NavigableSet<Integer> s = Collections.emptyNavigableSet();
        assertTrue("headSet", s.headSet(1, true).isEmpty());
        assertTrue("tailSet", s.tailSet(1, true).isEmpty());
        assertTrue("subSet", s.subSet(0, true, 10, true).isEmpty());
        assertTrue("headSet sorted", s.headSet(1).isEmpty());
        assertTrue("tailSet sorted", s.tailSet(1).isEmpty());
        assertTrue("subSet sorted", s.subSet(0, 10).isEmpty());
    }

    public void testEmptyNavigableSetIsImmutable() {
        final NavigableSet<Integer> s = Collections.emptyNavigableSet();
        expectThrows("add", UnsupportedOperationException.class, () -> s.add(1));
        expectThrows("remove", UnsupportedOperationException.class, () -> s.remove(1));
        expectThrows("descendingSet.add", UnsupportedOperationException.class, () -> s.descendingSet().add(1));
    }

    public void testEmptySortedMap() {
        SortedMap<Integer, String> m = Collections.emptySortedMap();
        assertTrue("isEmpty", m.isEmpty());
        assertNull("comparator", m.comparator());
        assertNull("get", m.get(1));
        expectThrows("firstKey", NoSuchElementException.class, () -> m.firstKey());
        expectThrows("put", UnsupportedOperationException.class, () -> m.put(1, "one"));
        assertTrue("headMap", m.headMap(1).isEmpty());
    }

    public void testEmptySortedSet() {
        SortedSet<Integer> s = Collections.emptySortedSet();
        assertTrue("isEmpty", s.isEmpty());
        assertNull("comparator", s.comparator());
        expectThrows("first", NoSuchElementException.class, () -> s.first());
        expectThrows("add", UnsupportedOperationException.class, () -> s.add(1));
        assertTrue("headSet", s.headSet(1).isEmpty());
    }

    // ------------------------------------------------------------------
    // Unmodifiable navigable map
    // ------------------------------------------------------------------

    public void testUnmodifiableNavigableMapIsAView() {
        NavigableMap<Integer, String> backing = sampleMap();
        NavigableMap<Integer, String> view = Collections.unmodifiableNavigableMap(backing);
        assertEquals("initial size", 5, view.size());
        backing.put(6, "six");
        assertEquals("size after put", 6, view.size());
        assertEquals("get after put", "six", view.get(6));
        backing.remove(1);
        assertFalse("containsKey after remove", view.containsKey(1));
        assertEquals("size after remove", 5, view.size());
    }

    public void testUnmodifiableNavigableMapSubMapIsAView() {
        NavigableMap<Integer, String> backing = sampleMap();
        NavigableMap<Integer, String> view = Collections.unmodifiableNavigableMap(backing);
        NavigableMap<Integer, String> head = view.headMap(4, false);
        assertEquals("head size", 3, head.size());
        backing.put(3, "THREE");
        assertEquals("head sees update", "THREE", head.get(3));
        backing.put(10, "ten");
        assertFalse("head excludes 10", head.containsKey(10));
        assertEquals("head size unchanged", 3, head.size());
    }

    public void testUnmodifiableNavigableMapDescendingMapIsAView() {
        NavigableMap<Integer, String> backing = sampleMap();
        NavigableMap<Integer, String> desc = Collections.unmodifiableNavigableMap(backing).descendingMap();
        assertEquals("firstKey", Integer.valueOf(5), desc.firstKey());
        assertEquals("lastKey", Integer.valueOf(1), desc.lastKey());
        backing.put(6, "six");
        assertEquals("desc firstKey after put", Integer.valueOf(6), desc.firstKey());
        assertEquals("desc get", "six", desc.get(6));
    }

    public void testUnmodifiableNavigableMapKeySetIsAView() {
        NavigableMap<Integer, String> backing = sampleMap();
        NavigableSet<Integer> keys = Collections.unmodifiableNavigableMap(backing).navigableKeySet();
        assertEquals("keys size", 5, keys.size());
        assertEquals("first", Integer.valueOf(1), keys.first());
        backing.put(0, "zero");
        assertTrue("contains 0", keys.contains(0));
        assertEquals("first after put", Integer.valueOf(0), keys.first());
        expectThrows("keySet add", UnsupportedOperationException.class, () -> keys.add(9));
        expectThrows("keySet remove", UnsupportedOperationException.class, () -> keys.remove(1));
    }

    public void testUnmodifiableNavigableMapDescendingKeySet() {
        NavigableMap<Integer, String> backing = sampleMap();
        NavigableSet<Integer> desc = Collections.unmodifiableNavigableMap(backing).descendingKeySet();
        assertEquals("desc first", Integer.valueOf(5), desc.first());
        assertEquals("desc last", Integer.valueOf(1), desc.last());
        backing.put(9, "nine");
        assertEquals("desc first after put", Integer.valueOf(9), desc.first());
    }

    public void testUnmodifiableNavigableMapNavigation() {
        NavigableMap<Integer, String> view = Collections.unmodifiableNavigableMap(sampleMap());
        assertEquals("lowerKey", Integer.valueOf(2), view.lowerKey(3));
        assertEquals("floorKey", Integer.valueOf(3), view.floorKey(3));
        assertEquals("ceilingKey", Integer.valueOf(3), view.ceilingKey(3));
        assertEquals("higherKey", Integer.valueOf(4), view.higherKey(3));
        assertNull("floorKey below", view.floorKey(0));
        assertNull("ceilingKey above", view.ceilingKey(6));
        assertEquals("lowerEntry", Integer.valueOf(2), view.lowerEntry(3).getKey());
        assertEquals("floorEntry", "three", view.floorEntry(3).getValue());
        assertEquals("ceilingEntry", Integer.valueOf(3), view.ceilingEntry(3).getKey());
        assertEquals("higherEntry", Integer.valueOf(4), view.higherEntry(3).getKey());
        assertEquals("firstEntry", Integer.valueOf(1), view.firstEntry().getKey());
        assertEquals("lastEntry", Integer.valueOf(5), view.lastEntry().getKey());
    }

    public void testUnmodifiableNavigableMapRejectsMutation() {
        final NavigableMap<Integer, String> view = Collections.unmodifiableNavigableMap(sampleMap());
        expectThrows("put", UnsupportedOperationException.class, () -> view.put(6, "six"));
        expectThrows("putAll", UnsupportedOperationException.class, () -> view.putAll(sampleMap()));
        expectThrows("remove", UnsupportedOperationException.class, () -> view.remove(1));
        expectThrows("clear", UnsupportedOperationException.class, () -> view.clear());
        expectThrows("pollFirstEntry", UnsupportedOperationException.class, () -> view.pollFirstEntry());
        expectThrows("pollLastEntry", UnsupportedOperationException.class, () -> view.pollLastEntry());
        expectThrows("headMap.put", UnsupportedOperationException.class, () -> view.headMap(3, true).put(0, "zero"));
        expectThrows("descendingMap.put", UnsupportedOperationException.class, () -> view.descendingMap().put(6, "six"));
    }

    public void testUnmodifiableNavigableMapEntrySetIsReadOnly() {
        final NavigableMap<Integer, String> view = Collections.unmodifiableNavigableMap(sampleMap());
        final Map.Entry<Integer, String> first = view.firstEntry();
        expectThrows("firstEntry.setValue", UnsupportedOperationException.class, () -> first.setValue("x"));
        final Iterator<Map.Entry<Integer, String>> it = view.entrySet().iterator();
        final Map.Entry<Integer, String> next = it.next();
        expectThrows("entrySet entry setValue", UnsupportedOperationException.class, () -> next.setValue("x"));
        expectThrows("entrySet iterator remove", UnsupportedOperationException.class, () -> it.remove());
        expectThrows("entrySet add", UnsupportedOperationException.class, () -> view.entrySet().add(next));
    }

    public void testUnmodifiableNavigableMapKeepsComparator() {
        NavigableMap<Integer, String> backing = new TreeMap<Integer, String>(REVERSE_INT);
        backing.put(1, "one");
        backing.put(2, "two");
        NavigableMap<Integer, String> view = Collections.unmodifiableNavigableMap(backing);
        assertSame("comparator", REVERSE_INT, view.comparator());
        assertEquals("firstKey is max", Integer.valueOf(2), view.firstKey());
        assertEquals("lastKey is min", Integer.valueOf(1), view.lastKey());
    }

    public void testUnmodifiableNavigableMapRangeFlags() {
        NavigableMap<Integer, String> view = Collections.unmodifiableNavigableMap(sampleMap());
        assertEquals("subMap closed-open size", 2, view.subMap(2, true, 4, false).size());
        assertEquals("subMap open-closed size", 2, view.subMap(2, false, 4, true).size());
        assertEquals("headMap closed size", 3, view.headMap(3, true).size());
        assertEquals("headMap open size", 2, view.headMap(3, false).size());
        assertEquals("tailMap closed size", 3, view.tailMap(3, true).size());
        assertEquals("tailMap open size", 2, view.tailMap(3, false).size());
        assertEquals("subMap sorted excludes end", 2, view.subMap(2, 4).size());
    }

    public void testUnmodifiableNavigableMapRejectsNull() {
        expectThrows("null map", NullPointerException.class,
                () -> Collections.unmodifiableNavigableMap((NavigableMap<Integer, String>) null));
    }

    public void testUnmodifiableNavigableMapEmptyFirstKey() {
        final NavigableMap<Integer, String> view =
                Collections.unmodifiableNavigableMap(new TreeMap<Integer, String>());
        expectThrows("firstKey", NoSuchElementException.class, () -> view.firstKey());
        assertNull("floorKey", view.floorKey(1));
        assertTrue("keySet empty", view.navigableKeySet().isEmpty());
    }

    // ------------------------------------------------------------------
    // Unmodifiable navigable set
    // ------------------------------------------------------------------

    public void testUnmodifiableNavigableSetIsAView() {
        NavigableSet<Integer> backing = sampleSet();
        NavigableSet<Integer> view = Collections.unmodifiableNavigableSet(backing);
        assertEquals("initial size", 5, view.size());
        backing.add(6);
        assertTrue("contains 6", view.contains(6));
        backing.remove(1);
        assertFalse("contains 1", view.contains(1));
    }

    public void testUnmodifiableNavigableSetNavigation() {
        NavigableSet<Integer> view = Collections.unmodifiableNavigableSet(sampleSet());
        assertEquals("lower", Integer.valueOf(2), view.lower(3));
        assertEquals("floor", Integer.valueOf(3), view.floor(3));
        assertEquals("ceiling", Integer.valueOf(3), view.ceiling(3));
        assertEquals("higher", Integer.valueOf(4), view.higher(3));
        assertNull("lower below", view.lower(1));
        assertNull("higher above", view.higher(5));
        assertEquals("first", Integer.valueOf(1), view.first());
        assertEquals("last", Integer.valueOf(5), view.last());
    }

    public void testUnmodifiableNavigableSetDescendingSetIsAView() {
        NavigableSet<Integer> backing = sampleSet();
        NavigableSet<Integer> desc = Collections.unmodifiableNavigableSet(backing).descendingSet();
        assertEquals("first", Integer.valueOf(5), desc.first());
        assertEquals("last", Integer.valueOf(1), desc.last());
        backing.add(9);
        assertEquals("first after add", Integer.valueOf(9), desc.first());
        expectThrows("desc add", UnsupportedOperationException.class, () -> desc.add(10));
    }

    public void testUnmodifiableNavigableSetDescendingIterator() {
        NavigableSet<Integer> view = Collections.unmodifiableNavigableSet(sampleSet());
        final Iterator<Integer> it = view.descendingIterator();
        assertEquals("first", Integer.valueOf(5), it.next());
        assertEquals("second", Integer.valueOf(4), it.next());
        assertEquals("third", Integer.valueOf(3), it.next());
        expectThrows("descending iterator remove", UnsupportedOperationException.class, () -> it.remove());
    }

    public void testUnmodifiableNavigableSetRejectsMutation() {
        final NavigableSet<Integer> view = Collections.unmodifiableNavigableSet(sampleSet());
        expectThrows("add", UnsupportedOperationException.class, () -> view.add(6));
        expectThrows("remove", UnsupportedOperationException.class, () -> view.remove(1));
        expectThrows("clear", UnsupportedOperationException.class, () -> view.clear());
        expectThrows("pollFirst", UnsupportedOperationException.class, () -> view.pollFirst());
        expectThrows("pollLast", UnsupportedOperationException.class, () -> view.pollLast());
        expectThrows("iterator remove", UnsupportedOperationException.class, () -> view.iterator().remove());
        expectThrows("subSet add", UnsupportedOperationException.class, () -> view.subSet(2, true, 4, true).add(9));
        expectThrows("headSet remove", UnsupportedOperationException.class, () -> view.headSet(3, true).remove(3));
    }

    public void testUnmodifiableNavigableSetRangeFlags() {
        NavigableSet<Integer> view = Collections.unmodifiableNavigableSet(sampleSet());
        assertEquals("subSet closed-open", 2, view.subSet(2, true, 4, false).size());
        assertEquals("subSet open-closed", 2, view.subSet(2, false, 4, true).size());
        assertEquals("headSet closed", 3, view.headSet(3, true).size());
        assertEquals("headSet open", 2, view.headSet(3, false).size());
        assertEquals("tailSet closed", 3, view.tailSet(3, true).size());
        assertEquals("tailSet open", 2, view.tailSet(3, false).size());
        assertEquals("subSet sorted", 2, view.subSet(2, 4).size());
    }

    public void testUnmodifiableNavigableSetKeepsComparator() {
        NavigableSet<Integer> backing = new TreeSet<Integer>(REVERSE_INT);
        backing.add(1);
        backing.add(2);
        NavigableSet<Integer> view = Collections.unmodifiableNavigableSet(backing);
        assertSame("comparator", REVERSE_INT, view.comparator());
        assertEquals("first", Integer.valueOf(2), view.first());
    }

    public void testUnmodifiableNavigableSetRejectsNull() {
        expectThrows("null set", NullPointerException.class,
                () -> Collections.unmodifiableNavigableSet((NavigableSet<Integer>) null));
    }

    public void testUnmodifiableNavigableSetEmptyFirst() {
        final NavigableSet<Integer> view = Collections.unmodifiableNavigableSet(new TreeSet<Integer>());
        expectThrows("first", NoSuchElementException.class, () -> view.first());
        assertNull("higher", view.higher(1));
        assertTrue("descendingSet empty", view.descendingSet().isEmpty());
    }

    // ------------------------------------------------------------------
    // Synchronized navigable map
    // ------------------------------------------------------------------

    public void testSynchronizedNavigableMapWritesThrough() {
        NavigableMap<Integer, String> backing = sampleMap();
        NavigableMap<Integer, String> sync = Collections.synchronizedNavigableMap(backing);
        sync.put(6, "six");
        assertEquals("backing get", "six", backing.get(6));
        backing.put(7, "seven");
        assertEquals("sync get", "seven", sync.get(7));
        assertEquals("sizes", backing.size(), sync.size());
        assertEquals("equals backing", backing, sync);
    }

    public void testSynchronizedNavigableMapPollRemovesFromBacking() {
        NavigableMap<Integer, String> backing = sampleMap();
        NavigableMap<Integer, String> sync = Collections.synchronizedNavigableMap(backing);
        Map.Entry<Integer, String> first = sync.pollFirstEntry();
        assertEquals("polled key", Integer.valueOf(1), first.getKey());
        assertEquals("polled value", "one", first.getValue());
        assertFalse("backing no longer has 1", backing.containsKey(1));
        Map.Entry<Integer, String> last = sync.pollLastEntry();
        assertEquals("polled last", Integer.valueOf(5), last.getKey());
        assertFalse("backing no longer has 5", backing.containsKey(5));
        assertEquals("remaining", 3, backing.size());
    }

    public void testSynchronizedNavigableMapSubMapSharesState() {
        NavigableMap<Integer, String> backing = sampleMap();
        NavigableMap<Integer, String> sync = Collections.synchronizedNavigableMap(backing);
        NavigableMap<Integer, String> sub = sync.subMap(2, true, 4, true);
        sub.put(3, "THREE");
        assertEquals("backing sees sub put", "THREE", backing.get(3));
        backing.put(2, "TWO");
        assertEquals("sub sees backing put", "TWO", sub.get(2));
        sub.remove(4);
        assertFalse("backing sees sub remove", backing.containsKey(4));
    }

    public void testSynchronizedNavigableMapDescendingMapWritesThrough() {
        NavigableMap<Integer, String> backing = sampleMap();
        NavigableMap<Integer, String> desc = Collections.synchronizedNavigableMap(backing).descendingMap();
        assertEquals("desc first", Integer.valueOf(5), desc.firstKey());
        desc.put(6, "six");
        assertEquals("backing has 6", "six", backing.get(6));
        assertEquals("desc first after", Integer.valueOf(6), desc.firstKey());
        desc.pollFirstEntry();
        assertFalse("backing lost 6", backing.containsKey(6));
    }

    public void testSynchronizedNavigableMapKeySetSharesState() {
        NavigableMap<Integer, String> backing = sampleMap();
        NavigableMap<Integer, String> sync = Collections.synchronizedNavigableMap(backing);
        NavigableSet<Integer> keys = sync.navigableKeySet();
        assertEquals("first", Integer.valueOf(1), keys.first());
        keys.remove(1);
        assertFalse("backing lost 1", backing.containsKey(1));
        backing.put(0, "zero");
        assertTrue("keys sees 0", keys.contains(0));
        assertEquals("descendingKeySet first", Integer.valueOf(5), sync.descendingKeySet().first());
    }

    public void testSynchronizedNavigableMapEntrySetSharesState() {
        NavigableMap<Integer, String> backing = sampleMap();
        NavigableMap<Integer, String> sync = Collections.synchronizedNavigableMap(backing);
        // NavigableMap.firstEntry() is a snapshot entry (setValue unsupported); the entrySet iterator is live
        Iterator<Map.Entry<Integer, String>> it = sync.entrySet().iterator();
        it.next();
        it.remove();
        assertEquals("backing size after iterator remove", 4, backing.size());
    }

    public void testSynchronizedNavigableMapKeepsComparator() {
        NavigableMap<Integer, String> backing = new TreeMap<Integer, String>(REVERSE_INT);
        backing.put(1, "one");
        backing.put(2, "two");
        NavigableMap<Integer, String> sync = Collections.synchronizedNavigableMap(backing);
        assertSame("comparator", REVERSE_INT, sync.comparator());
        assertEquals("firstKey", Integer.valueOf(2), sync.firstKey());
    }

    public void testSynchronizedNavigableMapFloorCeiling() {
        NavigableMap<Integer, String> backing = sampleMap();
        NavigableMap<Integer, String> sync = Collections.synchronizedNavigableMap(backing);
        assertEquals("floorKey", Integer.valueOf(3), sync.floorKey(3));
        assertEquals("ceilingKey", Integer.valueOf(4), sync.ceilingKey(4));
        assertEquals("lowerKey", Integer.valueOf(2), sync.lowerKey(3));
        assertEquals("higherKey", Integer.valueOf(4), sync.higherKey(3));
        backing.put(0, "zero");
        assertEquals("floorKey below", Integer.valueOf(0), sync.floorKey(0));
    }

    public void testSynchronizedNavigableMapPutAll() {
        NavigableMap<Integer, String> backing = new TreeMap<Integer, String>();
        NavigableMap<Integer, String> sync = Collections.synchronizedNavigableMap(backing);
        Map<Integer, String> source = new HashMap<Integer, String>();
        source.put(1, "one");
        source.put(2, "two");
        sync.putAll(source);
        assertEquals("backing size", 2, backing.size());
        assertEquals("backing value", "two", backing.get(2));
    }

    public void testSynchronizedNavigableMapRejectsNull() {
        expectThrows("null map", NullPointerException.class,
                () -> Collections.synchronizedNavigableMap((NavigableMap<Integer, String>) null));
    }

    // ------------------------------------------------------------------
    // Synchronized navigable set
    // ------------------------------------------------------------------

    public void testSynchronizedNavigableSetWritesThrough() {
        NavigableSet<Integer> backing = sampleSet();
        NavigableSet<Integer> sync = Collections.synchronizedNavigableSet(backing);
        sync.add(6);
        assertTrue("backing has 6", backing.contains(6));
        backing.add(7);
        assertTrue("sync has 7", sync.contains(7));
        assertEquals("sizes", backing.size(), sync.size());
    }

    public void testSynchronizedNavigableSetPollRemovesFromBacking() {
        NavigableSet<Integer> backing = sampleSet();
        NavigableSet<Integer> sync = Collections.synchronizedNavigableSet(backing);
        assertEquals("pollFirst", Integer.valueOf(1), sync.pollFirst());
        assertFalse("backing lost 1", backing.contains(1));
        assertEquals("pollLast", Integer.valueOf(5), sync.pollLast());
        assertFalse("backing lost 5", backing.contains(5));
        assertEquals("remaining", 3, backing.size());
    }

    public void testSynchronizedNavigableSetSubSetSharesState() {
        NavigableSet<Integer> backing = sampleSet();
        NavigableSet<Integer> sync = Collections.synchronizedNavigableSet(backing);
        NavigableSet<Integer> sub = sync.subSet(2, true, 4, true);
        sub.remove(3);
        assertFalse("backing lost 3", backing.contains(3));
        backing.add(3);
        assertTrue("sub sees backing add", sub.contains(3));
    }

    public void testSynchronizedNavigableSetDescendingSetSharesState() {
        NavigableSet<Integer> backing = sampleSet();
        NavigableSet<Integer> desc = Collections.synchronizedNavigableSet(backing).descendingSet();
        assertEquals("first", Integer.valueOf(5), desc.first());
        desc.add(6);
        assertTrue("backing has 6", backing.contains(6));
        assertEquals("desc first after", Integer.valueOf(6), desc.first());
        desc.pollFirst();
        assertFalse("backing lost 6", backing.contains(6));
    }

    public void testSynchronizedNavigableSetDescendingIterator() {
        NavigableSet<Integer> sync = Collections.synchronizedNavigableSet(sampleSet());
        Iterator<Integer> it = sync.descendingIterator();
        assertEquals("first", Integer.valueOf(5), it.next());
        it.remove();
        assertFalse("sync lost 5", sync.contains(5));
    }

    public void testSynchronizedNavigableSetNavigation() {
        NavigableSet<Integer> sync = Collections.synchronizedNavigableSet(sampleSet());
        assertEquals("lower", Integer.valueOf(2), sync.lower(3));
        assertEquals("floor", Integer.valueOf(3), sync.floor(3));
        assertEquals("ceiling", Integer.valueOf(3), sync.ceiling(3));
        assertEquals("higher", Integer.valueOf(4), sync.higher(3));
        assertEquals("first", Integer.valueOf(1), sync.first());
        assertEquals("last", Integer.valueOf(5), sync.last());
    }

    public void testSynchronizedNavigableSetIteratorRemove() {
        NavigableSet<Integer> backing = sampleSet();
        NavigableSet<Integer> sync = Collections.synchronizedNavigableSet(backing);
        Iterator<Integer> it = sync.iterator();
        it.next();
        it.remove();
        assertEquals("backing size after iterator remove", 4, backing.size());
        assertFalse("backing lost first", backing.contains(1));
    }

    public void testSynchronizedNavigableSetHeadSetSharesState() {
        NavigableSet<Integer> backing = sampleSet();
        NavigableSet<Integer> sync = Collections.synchronizedNavigableSet(backing);
        NavigableSet<Integer> head = sync.headSet(3, false);
        head.remove(2);
        assertFalse("backing lost 2", backing.contains(2));
        backing.add(2);
        assertTrue("head sees 2", head.contains(2));
        assertEquals("tailSet first", Integer.valueOf(3), sync.tailSet(3, true).first());
    }

    public void testSynchronizedNavigableSetKeepsComparator() {
        NavigableSet<Integer> backing = new TreeSet<Integer>(REVERSE_INT);
        backing.add(1);
        backing.add(2);
        NavigableSet<Integer> sync = Collections.synchronizedNavigableSet(backing);
        assertSame("comparator", REVERSE_INT, sync.comparator());
        assertEquals("first", Integer.valueOf(2), sync.first());
    }

    public void testSynchronizedNavigableSetRejectsNull() {
        expectThrows("null set", NullPointerException.class,
                () -> Collections.synchronizedNavigableSet((NavigableSet<Integer>) null));
    }

    // ------------------------------------------------------------------
    // binarySearch / copy / fill
    // ------------------------------------------------------------------

    public void testBinarySearchEmptyList() {
        assertEquals("empty list", -1, Collections.binarySearch(new ArrayList<Integer>(), 1));
    }

    public void testBinarySearchFoundAndMissing() {
        List<Integer> list = listOf(1, 3, 5, 7);
        assertEquals("found first", 0, Collections.binarySearch(list, 1));
        assertEquals("found middle", 2, Collections.binarySearch(list, 5));
        assertEquals("found last", 3, Collections.binarySearch(list, 7));
        assertEquals("insert 0", -1, Collections.binarySearch(list, 0));
        assertEquals("insert 2", -2, Collections.binarySearch(list, 2));
        assertEquals("insert 6", -4, Collections.binarySearch(list, 6));
        assertEquals("insert 8", -5, Collections.binarySearch(list, 8));
    }

    public void testBinarySearchLinkedList() {
        List<Integer> list = new LinkedList<Integer>(listOf(1, 3, 5, 7));
        assertEquals("found", 2, Collections.binarySearch(list, 5));
        assertEquals("insert", -3, Collections.binarySearch(list, 4));
    }

    public void testBinarySearchWithComparator() {
        List<Integer> descending = listOf(7, 5, 3, 1);
        Comparator<Integer> reverse = Collections.reverseOrder();
        assertEquals("found 5", 1, Collections.binarySearch(descending, 5, reverse));
        assertEquals("insert 6", -2, Collections.binarySearch(descending, 6, reverse));
        assertEquals("null comparator is natural", 1, Collections.binarySearch(listOf(1, 3, 5), 3, null));
    }

    public void testBinarySearchNullList() {
        expectThrows("null list", NullPointerException.class,
                () -> Collections.binarySearch((List<Integer>) null, 1));
    }

    public void testCopyBasic() {
        List<Integer> dest = listOf(9, 9, 9);
        Collections.copy(dest, listOf(1, 2));
        assertEquals("copied", listOf(1, 2, 9), dest);
    }

    public void testCopyDestinationTooSmall() {
        expectThrows("too small", IndexOutOfBoundsException.class,
                () -> Collections.copy(listOf(0), listOf(1, 2)));
    }

    public void testCopyEmptySource() {
        List<Integer> dest = listOf(1, 2, 3);
        Collections.copy(dest, new ArrayList<Integer>());
        assertEquals("unchanged", listOf(1, 2, 3), dest);
    }

    public void testCopyIntoUnmodifiableList() {
        expectThrows("unmodifiable dest", UnsupportedOperationException.class,
                () -> Collections.copy(Collections.unmodifiableList(listOf(0, 0)), listOf(1, 2)));
    }

    public void testFill() {
        List<Integer> list = listOf(1, 2, 3);
        Collections.fill(list, 7);
        assertEquals("filled", listOf(7, 7, 7), list);
    }

    public void testFillEmptyList() {
        List<Integer> list = new ArrayList<Integer>();
        Collections.fill(list, 7);
        assertTrue("still empty", list.isEmpty());
    }

    public void testFillUnmodifiableList() {
        expectThrows("unmodifiable", UnsupportedOperationException.class,
                () -> Collections.fill(Collections.unmodifiableList(listOf(1, 2)), 0));
    }

    // ------------------------------------------------------------------
    // max / min / nCopies
    // ------------------------------------------------------------------

    public void testMaxMinNatural() {
        List<Integer> list = listOf(3, 1, 4, 1, 5);
        assertEquals("max", Integer.valueOf(5), Collections.max(list));
        assertEquals("min", Integer.valueOf(1), Collections.min(list));
    }

    public void testMaxMinWithComparator() {
        List<String> list = listOf("a", "bb", "ccc", "dd");
        Comparator<String> byLength = new Comparator<String>() {
            @Override
            public int compare(String a, String b) {
                return a.length() - b.length();
            }
        };
        assertEquals("max", "ccc", Collections.max(list, byLength));
        assertEquals("min", "a", Collections.min(list, byLength));
    }

    public void testMaxMinEmptyThrows() {
        expectThrows("max empty", NoSuchElementException.class, () -> Collections.max(new ArrayList<Integer>()));
        expectThrows("min empty", NoSuchElementException.class, () -> Collections.min(new ArrayList<Integer>()));
    }

    public void testMaxMinNullComparatorUsesNatural() {
        List<Integer> list = listOf(2, 9, 4);
        assertEquals("max", Integer.valueOf(9), Collections.max(list, null));
        assertEquals("min", Integer.valueOf(2), Collections.min(list, null));
    }

    public void testNCopiesBasics() {
        List<String> copies = Collections.nCopies(3, "x");
        assertEquals("size", 3, copies.size());
        assertEquals("get 0", "x", copies.get(0));
        assertEquals("get 2", "x", copies.get(2));
        assertTrue("contains", copies.contains("x"));
        assertFalse("contains other", copies.contains("y"));
        assertEquals("equals asList", Arrays.asList("x", "x", "x"), copies);
    }

    public void testNCopiesZero() {
        List<String> copies = Collections.nCopies(0, "x");
        assertTrue("empty", copies.isEmpty());
        expectThrows("get 0", IndexOutOfBoundsException.class, () -> copies.get(0));
    }

    public void testNCopiesNegative() {
        expectThrows("negative", IllegalArgumentException.class, () -> Collections.nCopies(-1, "x"));
    }

    public void testNCopiesGetOutOfRange() {
        List<String> copies = Collections.nCopies(2, "x");
        expectThrows("get -1", IndexOutOfBoundsException.class, () -> copies.get(-1));
        expectThrows("get 2", IndexOutOfBoundsException.class, () -> copies.get(2));
    }

    public void testNCopiesIsUnmodifiable() {
        final List<String> copies = Collections.nCopies(2, "x");
        expectThrows("set", UnsupportedOperationException.class, () -> copies.set(0, "y"));
        expectThrows("add", UnsupportedOperationException.class, () -> copies.add("y"));
        expectThrows("remove", UnsupportedOperationException.class, () -> copies.remove(0));
    }

    // ------------------------------------------------------------------
    // reverse / reverseOrder / shuffle
    // ------------------------------------------------------------------

    public void testReverseOddAndEven() {
        List<Integer> odd = listOf(1, 2, 3);
        Collections.reverse(odd);
        assertEquals("odd", listOf(3, 2, 1), odd);
        List<Integer> even = listOf(1, 2, 3, 4);
        Collections.reverse(even);
        assertEquals("even", listOf(4, 3, 2, 1), even);
    }

    public void testReverseEmptyAndSingle() {
        List<Integer> empty = new ArrayList<Integer>();
        Collections.reverse(empty);
        assertTrue("empty", empty.isEmpty());
        List<Integer> single = listOf(1);
        Collections.reverse(single);
        assertEquals("single", listOf(1), single);
    }

    public void testReverseLinkedList() {
        List<Integer> list = new LinkedList<Integer>(listOf(1, 2, 3, 4, 5));
        Collections.reverse(list);
        assertEquals("reversed", listOf(5, 4, 3, 2, 1), list);
    }

    public void testReverseUnmodifiable() {
        expectThrows("unmodifiable", UnsupportedOperationException.class,
                () -> Collections.reverse(Collections.unmodifiableList(listOf(1, 2))));
    }

    public void testReverseOrderComparator() {
        Comparator<Integer> reverse = Collections.reverseOrder();
        assertTrue("1 vs 2", reverse.compare(1, 2) > 0);
        assertTrue("2 vs 1", reverse.compare(2, 1) < 0);
        assertEquals("equal", 0, reverse.compare(3, 3));
    }

    public void testReverseOrderOfComparator() {
        Comparator<Integer> reverse = Collections.reverseOrder(REVERSE_INT);
        assertTrue("1 vs 2", reverse.compare(1, 2) < 0);
        assertTrue("2 vs 1", reverse.compare(2, 1) > 0);
    }

    public void testReverseOrderNullComparatorIsNaturalReverse() {
        Comparator<Integer> reverse = Collections.reverseOrder(null);
        assertTrue("1 vs 2", reverse.compare(1, 2) > 0);
    }

    public void testReverseOrderDoubleReverseReturnsOriginal() {
        assertSame("double reverse", REVERSE_INT,
                Collections.reverseOrder(Collections.reverseOrder(REVERSE_INT)));
    }

    public void testReverseOrderEquals() {
        Comparator<Integer> a = Collections.reverseOrder(REVERSE_INT);
        Comparator<Integer> b = Collections.reverseOrder(REVERSE_INT);
        assertEquals("equals", a, b);
        assertEquals("hashCode", a.hashCode(), b.hashCode());
    }

    public void testShuffleKeepsElements() {
        List<Integer> list = listOf(1, 2, 3, 4, 5);
        Collections.shuffle(list, new Random(1234));
        List<Integer> sorted = new ArrayList<Integer>(list);
        Collections.sort(sorted);
        assertEquals("same elements", listOf(1, 2, 3, 4, 5), sorted);
    }

    public void testShuffleDeterministicWithSeed() {
        List<Integer> a = listOf(1, 2, 3, 4, 5, 6, 7, 8);
        List<Integer> b = listOf(1, 2, 3, 4, 5, 6, 7, 8);
        Collections.shuffle(a, new Random(42));
        Collections.shuffle(b, new Random(42));
        assertEquals("same seed same order", a, b);
    }

    public void testShuffleLinkedList() {
        List<Integer> list = new LinkedList<Integer>(listOf(1, 2, 3, 4, 5));
        Collections.shuffle(list, new Random(7));
        List<Integer> sorted = new ArrayList<Integer>(list);
        Collections.sort(sorted);
        assertEquals("same elements", listOf(1, 2, 3, 4, 5), sorted);
    }

    public void testShuffleEmpty() {
        List<Integer> list = new ArrayList<Integer>();
        Collections.shuffle(list, new Random(1));
        assertTrue("empty", list.isEmpty());
    }

    public void testShuffleUnmodifiable() {
        expectThrows("unmodifiable", UnsupportedOperationException.class,
                () -> Collections.shuffle(Collections.unmodifiableList(listOf(1, 2, 3)), new Random(1)));
    }

    // ------------------------------------------------------------------
    // singleton / sort / swap
    // ------------------------------------------------------------------

    public void testSingletonSet() {
        Set<String> set = Collections.singleton("a");
        assertEquals("size", 1, set.size());
        assertTrue("contains", set.contains("a"));
        assertFalse("contains other", set.contains("b"));
        expectThrows("add", UnsupportedOperationException.class, () -> set.add("b"));
        final Iterator<String> it = set.iterator();
        assertEquals("next", "a", it.next());
        expectThrows("iterator remove", UnsupportedOperationException.class, () -> it.remove());
    }

    public void testSingletonSetNullElement() {
        Set<String> set = Collections.singleton(null);
        assertTrue("contains null", set.contains(null));
        assertEquals("size", 1, set.size());
    }

    public void testSingletonList() {
        List<String> list = Collections.singletonList("a");
        assertEquals("size", 1, list.size());
        assertEquals("get", "a", list.get(0));
        expectThrows("get 1", IndexOutOfBoundsException.class, () -> list.get(1));
        expectThrows("set", UnsupportedOperationException.class, () -> list.set(0, "b"));
    }

    public void testSingletonMap() {
        Map<String, Integer> map = Collections.singletonMap("a", 1);
        assertEquals("size", 1, map.size());
        assertEquals("get", Integer.valueOf(1), map.get("a"));
        assertNull("get other", map.get("b"));
        assertTrue("keySet", map.keySet().contains("a"));
        final Map.Entry<String, Integer> entry = map.entrySet().iterator().next();
        assertEquals("entry key", "a", entry.getKey());
        assertEquals("entry value", Integer.valueOf(1), entry.getValue());
        expectThrows("entry setValue", UnsupportedOperationException.class, () -> entry.setValue(2));
        expectThrows("put", UnsupportedOperationException.class, () -> map.put("b", 2));
    }

    public void testSortNatural() {
        List<Integer> list = listOf(3, 1, 2);
        Collections.sort(list);
        assertEquals("sorted", listOf(1, 2, 3), list);
    }

    public void testSortWithComparator() {
        List<Integer> list = listOf(3, 1, 2);
        Collections.sort(list, REVERSE_INT);
        assertEquals("sorted", listOf(3, 2, 1), list);
    }

    public void testSortLinkedList() {
        List<String> list = new LinkedList<String>(listOf("b", "a", "c"));
        Collections.sort(list);
        assertEquals("sorted", listOf("a", "b", "c"), list);
    }

    public void testSortEmpty() {
        List<Integer> list = new ArrayList<Integer>();
        Collections.sort(list);
        assertTrue("empty", list.isEmpty());
    }

    public void testSortUnmodifiable() {
        expectThrows("unmodifiable", UnsupportedOperationException.class,
                () -> Collections.sort(Collections.unmodifiableList(listOf(2, 1))));
    }

    public void testSwap() {
        List<Integer> list = listOf(1, 2, 3);
        Collections.swap(list, 0, 2);
        assertEquals("swapped", listOf(3, 2, 1), list);
    }

    public void testSwapSameIndex() {
        List<Integer> list = listOf(1, 2, 3);
        Collections.swap(list, 1, 1);
        assertEquals("unchanged", listOf(1, 2, 3), list);
    }

    public void testSwapLinkedList() {
        List<Integer> list = new LinkedList<Integer>(listOf(1, 2, 3));
        Collections.swap(list, 0, 1);
        assertEquals("swapped", listOf(2, 1, 3), list);
    }

    public void testSwapOutOfRange() {
        final List<Integer> list = listOf(1, 2, 3);
        expectThrows("negative", IndexOutOfBoundsException.class, () -> Collections.swap(list, -1, 0));
        expectThrows("too large", IndexOutOfBoundsException.class, () -> Collections.swap(list, 0, 3));
    }

    public void testSwapNullList() {
        expectThrows("null", NullPointerException.class, () -> Collections.swap(null, 0, 1));
    }

    public void testSwapUnmodifiable() {
        expectThrows("unmodifiable", UnsupportedOperationException.class,
                () -> Collections.swap(Collections.unmodifiableList(listOf(1, 2)), 0, 1));
    }

    // ------------------------------------------------------------------
    // replaceAll / rotate / sublist search
    // ------------------------------------------------------------------

    public void testReplaceAll() {
        List<String> list = listOf("a", "b", "a", "c");
        assertTrue("found", Collections.replaceAll(list, "a", "z"));
        assertEquals("replaced", listOf("z", "b", "z", "c"), list);
    }

    public void testReplaceAllNotFound() {
        List<String> list = listOf("a", "b");
        assertFalse("not found", Collections.replaceAll(list, "x", "y"));
        assertEquals("unchanged", listOf("a", "b"), list);
    }

    public void testReplaceAllNull() {
        List<String> list = new ArrayList<String>();
        list.add("a");
        list.add(null);
        list.add("b");
        assertTrue("found null", Collections.replaceAll(list, null, "z"));
        assertEquals("replaced", listOf("a", "z", "b"), list);
    }

    public void testReplaceAllUnmodifiable() {
        expectThrows("unmodifiable", UnsupportedOperationException.class,
                () -> Collections.replaceAll(Collections.unmodifiableList(listOf("a")), "a", "b"));
    }

    public void testRotateRight() {
        List<Integer> list = listOf(1, 2, 3, 4, 5);
        Collections.rotate(list, 2);
        assertEquals("rotated 2", listOf(4, 5, 1, 2, 3), list);
    }

    public void testRotateLeftWithNegativeDistance() {
        List<Integer> list = listOf(1, 2, 3, 4, 5);
        Collections.rotate(list, -1);
        assertEquals("rotated -1", listOf(2, 3, 4, 5, 1), list);
    }

    public void testRotateBySizeIsNoOp() {
        List<Integer> list = listOf(1, 2, 3);
        Collections.rotate(list, 3);
        assertEquals("unchanged", listOf(1, 2, 3), list);
        Collections.rotate(list, 0);
        assertEquals("unchanged 0", listOf(1, 2, 3), list);
    }

    public void testRotateEmpty() {
        List<Integer> list = new ArrayList<Integer>();
        Collections.rotate(list, 5);
        assertTrue("empty", list.isEmpty());
    }

    public void testRotateLinkedList() {
        List<Integer> list = new LinkedList<Integer>(listOf(1, 2, 3, 4, 5));
        Collections.rotate(list, 2);
        assertEquals("rotated", listOf(4, 5, 1, 2, 3), list);
    }

    public void testRotateLargeDistance() {
        List<Integer> list = listOf(1, 2, 3);
        Collections.rotate(list, 7);
        assertEquals("7 mod 3 == 1", listOf(3, 1, 2), list);
    }

    public void testRotateUnmodifiable() {
        expectThrows("unmodifiable", UnsupportedOperationException.class,
                () -> Collections.rotate(Collections.unmodifiableList(listOf(1, 2, 3)), 1));
    }

    public void testIndexOfSubList() {
        List<Integer> list = listOf(1, 2, 3, 4, 3, 4);
        assertEquals("first occurrence", 2, Collections.indexOfSubList(list, listOf(3, 4)));
        assertEquals("single element", 0, Collections.indexOfSubList(list, listOf(1)));
        assertEquals("not found", -1, Collections.indexOfSubList(list, listOf(5)));
    }

    public void testIndexOfSubListEmpty() {
        List<Integer> list = listOf(1, 2);
        assertEquals("empty sublist", 0, Collections.indexOfSubList(list, new ArrayList<Integer>()));
        assertEquals("empty list", -1, Collections.indexOfSubList(new ArrayList<Integer>(), list));
        assertEquals("both empty", 0,
                Collections.indexOfSubList(new ArrayList<Integer>(), new ArrayList<Integer>()));
    }

    public void testIndexOfSubListWithNulls() {
        List<Integer> list = new ArrayList<Integer>();
        list.add(1);
        list.add(null);
        list.add(2);
        List<Integer> sub = new ArrayList<Integer>();
        sub.add(null);
        sub.add(2);
        assertEquals("null element", 1, Collections.indexOfSubList(list, sub));
    }

    public void testLastIndexOfSubList() {
        List<Integer> list = listOf(1, 2, 1, 2);
        assertEquals("last", 2, Collections.lastIndexOfSubList(list, listOf(1, 2)));
        assertEquals("single", 3, Collections.lastIndexOfSubList(list, listOf(2)));
        assertEquals("not found", -1, Collections.lastIndexOfSubList(list, listOf(3)));
    }

    public void testLastIndexOfSubListEmpty() {
        List<Integer> list = listOf(1, 2);
        assertEquals("empty sublist returns size", 2,
                Collections.lastIndexOfSubList(list, new ArrayList<Integer>()));
        assertEquals("empty list", -1,
                Collections.lastIndexOfSubList(new ArrayList<Integer>(), list));
    }

    // ------------------------------------------------------------------
    // enumeration / frequency / empty singletons
    // ------------------------------------------------------------------

    public void testEnumerationAndListRoundTrip() {
        List<String> original = listOf("a", "b", "c");
        Enumeration<String> e = Collections.enumeration(original);
        List<String> copy = Collections.list(e);
        assertEquals("round trip", original, copy);
    }

    public void testEnumerationEmpty() {
        final Enumeration<String> e = Collections.enumeration(new ArrayList<String>());
        assertFalse("hasMoreElements", e.hasMoreElements());
        expectThrows("nextElement", NoSuchElementException.class, () -> e.nextElement());
    }

    public void testFrequency() {
        List<String> list = listOf("a", "b", "a", "a");
        assertEquals("a", 3, Collections.frequency(list, "a"));
        assertEquals("b", 1, Collections.frequency(list, "b"));
        assertEquals("missing", 0, Collections.frequency(list, "z"));
    }

    public void testFrequencyNullElement() {
        List<String> list = new ArrayList<String>();
        list.add(null);
        list.add("a");
        list.add(null);
        assertEquals("null count", 2, Collections.frequency(list, null));
    }

    public void testFrequencyEmpty() {
        assertEquals("empty", 0, Collections.frequency(new ArrayList<String>(), "a"));
    }

    public void testFrequencyNullCollection() {
        expectThrows("null collection", NullPointerException.class, () -> Collections.frequency(null, "a"));
    }

    public void testEmptyListIsEmptyAndImmutable() {
        final List<String> list = Collections.emptyList();
        assertTrue("isEmpty", list.isEmpty());
        assertEquals("size", 0, list.size());
        assertFalse("contains", list.contains("a"));
        assertFalse("iterator", list.iterator().hasNext());
        expectThrows("get", IndexOutOfBoundsException.class, () -> list.get(0));
        expectThrows("add", UnsupportedOperationException.class, () -> list.add("a"));
    }

    public void testEmptySet() {
        Set<String> set = Collections.emptySet();
        assertTrue("isEmpty", set.isEmpty());
        assertFalse("contains", set.contains("a"));
        final Iterator<String> it = set.iterator();
        assertFalse("hasNext", it.hasNext());
        expectThrows("next", NoSuchElementException.class, () -> it.next());
        expectThrows("add", UnsupportedOperationException.class, () -> set.add("a"));
    }

    public void testEmptyMap() {
        Map<String, Integer> map = Collections.emptyMap();
        assertTrue("isEmpty", map.isEmpty());
        assertNull("get", map.get("a"));
        assertFalse("containsKey", map.containsKey("a"));
        assertFalse("containsValue", map.containsValue(1));
        assertTrue("keySet", map.keySet().isEmpty());
        assertTrue("values", map.values().isEmpty());
        assertTrue("entrySet", map.entrySet().isEmpty());
        expectThrows("put", UnsupportedOperationException.class, () -> map.put("a", 1));
    }

    public void testEmptyIterator() {
        final Iterator<String> it = Collections.emptyIterator();
        assertFalse("hasNext", it.hasNext());
        expectThrows("next", NoSuchElementException.class, () -> it.next());
        expectThrows("remove", IllegalStateException.class, () -> it.remove());
    }

    public void testEmptyListIterator() {
        final ListIterator<String> it = Collections.emptyListIterator();
        assertFalse("hasNext", it.hasNext());
        assertFalse("hasPrevious", it.hasPrevious());
        assertEquals("nextIndex", 0, it.nextIndex());
        assertEquals("previousIndex", -1, it.previousIndex());
        expectThrows("next", NoSuchElementException.class, () -> it.next());
        expectThrows("previous", NoSuchElementException.class, () -> it.previous());
    }

    public void testEmptyEnumeration() {
        final Enumeration<String> e = Collections.emptyEnumeration();
        assertFalse("hasMoreElements", e.hasMoreElements());
        expectThrows("nextElement", NoSuchElementException.class, () -> e.nextElement());
    }

    // ------------------------------------------------------------------
    // addAll / disjoint / newSetFromMap / asLifoQueue
    // ------------------------------------------------------------------

    public void testAddAll() {
        List<Integer> list = new ArrayList<Integer>();
        assertTrue("modified", Collections.addAll(list, 1, 2, 3));
        assertEquals("added", listOf(1, 2, 3), list);
        assertFalse("no change for empty varargs", Collections.addAll(list));
    }

    public void testAddAllToSetAlreadyContaining() {
        Set<Integer> set = new HashSet<Integer>(listOf(1, 2));
        assertFalse("no change", Collections.addAll(set, 1, 2));
        assertTrue("change", Collections.addAll(set, 3));
        assertTrue("has 3", set.contains(3));
    }

    public void testDisjoint() {
        assertTrue("no overlap", Collections.disjoint(listOf(1, 2), listOf(3, 4)));
        assertFalse("overlap", Collections.disjoint(listOf(1, 2), listOf(2, 3)));
        assertTrue("empty", Collections.disjoint(new ArrayList<Integer>(), listOf(1)));
        assertTrue("both empty", Collections.disjoint(new ArrayList<Integer>(), new ArrayList<Integer>()));
    }

    public void testDisjointSetVsList() {
        Set<Integer> set = new HashSet<Integer>(listOf(1, 2));
        List<Integer> list = listOf(2, 3);
        assertFalse("overlap", Collections.disjoint(set, list));
        assertFalse("overlap swapped", Collections.disjoint(list, set));
    }

    public void testDisjointNull() {
        expectThrows("null first", NullPointerException.class, () -> Collections.disjoint(null, listOf(1)));
        expectThrows("null second", NullPointerException.class, () -> Collections.disjoint(listOf(1), null));
    }

    public void testNewSetFromMap() {
        Map<String, Boolean> map = new HashMap<String, Boolean>();
        Set<String> set = Collections.newSetFromMap(map);
        assertTrue("add", set.add("a"));
        assertFalse("add again", set.add("a"));
        assertEquals("map size", 1, map.size());
        assertEquals("map value", Boolean.TRUE, map.get("a"));
        assertTrue("set contains", set.contains("a"));
        map.put("b", Boolean.TRUE);
        assertTrue("set sees map", set.contains("b"));
        assertTrue("remove", set.remove("a"));
        assertFalse("map empty of a", map.containsKey("a"));
    }

    public void testNewSetFromMapRejectsNonEmpty() {
        Map<String, Boolean> map = new HashMap<String, Boolean>();
        map.put("a", Boolean.TRUE);
        expectThrows("non-empty", IllegalArgumentException.class, () -> Collections.newSetFromMap(map));
    }

    public void testAsLifoQueue() {
        Deque<Integer> deque = new ArrayDeque<Integer>();
        Queue<Integer> queue = Collections.asLifoQueue(deque);
        queue.offer(1);
        queue.offer(2);
        queue.offer(3);
        assertEquals("peek is last", Integer.valueOf(3), queue.peek());
        assertEquals("poll is last", Integer.valueOf(3), queue.poll());
        assertEquals("next", Integer.valueOf(2), queue.poll());
        assertEquals("last", Integer.valueOf(1), queue.poll());
        assertNull("empty", queue.poll());
    }

    public void testAsLifoQueueAddAndElement() {
        Deque<Integer> deque = new ArrayDeque<Integer>();
        Queue<Integer> queue = Collections.asLifoQueue(deque);
        queue.add(1);
        queue.add(2);
        assertEquals("element", Integer.valueOf(2), queue.element());
        assertEquals("remove", Integer.valueOf(2), queue.remove());
        assertEquals("size", 1, queue.size());
    }

    public void testAsLifoQueueEmptyElementThrows() {
        Queue<Integer> queue = Collections.asLifoQueue(new ArrayDeque<Integer>());
        expectThrows("element", NoSuchElementException.class, () -> queue.element());
        expectThrows("remove", NoSuchElementException.class, () -> queue.remove());
    }

    // ------------------------------------------------------------------
    // checked views (non-navigable)
    // ------------------------------------------------------------------

    public void testCheckedCollectionRejectsWrongType() {
        Collection<Integer> checked = Collections.checkedCollection(new ArrayList<Integer>(), Integer.class);
        assertTrue("add", checked.add(1));
        expectThrows("wrong type", ClassCastException.class, () -> ((Collection) checked).add("x"));
    }

    public void testCheckedCollectionAllowsNull() {
        Collection<Integer> checked = Collections.checkedCollection(new ArrayList<Integer>(), Integer.class);
        assertTrue("add null", checked.add(null));
        assertEquals("size", 1, checked.size());
    }

    public void testCheckedCollectionAddAllIsAtomic() {
        Collection<Integer> checked = Collections.checkedCollection(new ArrayList<Integer>(), Integer.class);
        List raw = listOf(1, "x");
        expectThrows("bad element", ClassCastException.class, () -> checked.addAll(raw));
        assertEquals("nothing added", 0, checked.size());
    }

    public void testCheckedCollectionNullArguments() {
        expectThrows("null collection", NullPointerException.class,
                () -> Collections.checkedCollection(null, Integer.class));
        expectThrows("null type", NullPointerException.class,
                () -> Collections.checkedCollection(new ArrayList<Integer>(), null));
    }

    public void testCheckedListSetRejectsWrongType() {
        List<Integer> checked = Collections.checkedList(new ArrayList<Integer>(listOf(1)), Integer.class);
        expectThrows("set", ClassCastException.class, () -> ((List) checked).set(0, "x"));
        assertEquals("unchanged", Integer.valueOf(1), checked.get(0));
    }

    public void testCheckedListAddAtIndexRejectsWrongType() {
        List<Integer> checked = Collections.checkedList(new ArrayList<Integer>(), Integer.class);
        expectThrows("add index", ClassCastException.class, () -> ((List) checked).add(0, "x"));
        assertTrue("nothing added", checked.isEmpty());
    }

    public void testCheckedListIteratorChecksSetAndAdd() {
        List<Integer> checked = Collections.checkedList(new ArrayList<Integer>(listOf(1, 2)), Integer.class);
        final ListIterator it = checked.listIterator();
        it.next();
        expectThrows("iterator set", ClassCastException.class, () -> it.set("x"));
        expectThrows("iterator add", ClassCastException.class, () -> it.add("x"));
    }

    public void testCheckedListSubListIsChecked() {
        List<Integer> checked = Collections.checkedList(new ArrayList<Integer>(listOf(1, 2, 3)), Integer.class);
        List<Integer> sub = checked.subList(0, 2);
        expectThrows("sub set", ClassCastException.class, () -> ((List) sub).set(0, "x"));
    }

    public void testCheckedListEqualsAndHashCodeDelegate() {
        List<Integer> backing = new ArrayList<Integer>(listOf(1, 2));
        List<Integer> checked = Collections.checkedList(backing, Integer.class);
        assertEquals("equals", backing, checked);
        assertEquals("hashCode", backing.hashCode(), checked.hashCode());
    }

    public void testCheckedSetRejectsWrongType() {
        Set<Integer> checked = Collections.checkedSet(new HashSet<Integer>(), Integer.class);
        assertTrue("add", checked.add(1));
        expectThrows("wrong type", ClassCastException.class, () -> ((Set) checked).add("x"));
    }

    public void testCheckedMapRejectsWrongKeyAndValue() {
        Map<Integer, String> checked =
                Collections.checkedMap(new HashMap<Integer, String>(), Integer.class, String.class);
        checked.put(1, "one");
        expectThrows("wrong key", ClassCastException.class, () -> ((Map) checked).put("x", "y"));
        expectThrows("wrong value", ClassCastException.class, () -> ((Map) checked).put(2, 3));
        assertEquals("size", 1, checked.size());
    }

    public void testCheckedMapPutAllIsAtomic() {
        Map<Integer, String> checked =
                Collections.checkedMap(new HashMap<Integer, String>(), Integer.class, String.class);
        Map raw = new HashMap();
        raw.put(1, "one");
        raw.put("x", "two");
        expectThrows("bad entry", ClassCastException.class, () -> checked.putAll(raw));
        assertTrue("nothing added", checked.isEmpty());
    }

    public void testCheckedMapEntrySetSetValueChecked() {
        Map<Integer, String> checked =
                Collections.checkedMap(new HashMap<Integer, String>(), Integer.class, String.class);
        checked.put(1, "one");
        final Map.Entry<Integer, String> entry = checked.entrySet().iterator().next();
        expectThrows("entry setValue", ClassCastException.class, () -> ((Map.Entry) entry).setValue(2));
        assertEquals("unchanged", "one", entry.getValue());
    }

    public void testCheckedMapNullArguments() {
        expectThrows("null map", NullPointerException.class,
                () -> Collections.checkedMap(null, Integer.class, String.class));
        expectThrows("null key type", NullPointerException.class,
                () -> Collections.checkedMap(new HashMap<Integer, String>(), null, String.class));
        expectThrows("null value type", NullPointerException.class,
                () -> Collections.checkedMap(new HashMap<Integer, String>(), Integer.class, null));
    }

    public void testCheckedSortedMapSubMapIsChecked() {
        SortedMap<Integer, String> backing = new TreeMap<Integer, String>();
        backing.put(1, "one");
        backing.put(2, "two");
        SortedMap<Integer, String> checked = Collections.checkedSortedMap(backing, Integer.class, String.class);
        SortedMap<Integer, String> sub = checked.subMap(1, 2);
        expectThrows("sub put wrong value", ClassCastException.class, () -> ((Map) sub).put(1, 2));
        assertEquals("firstKey", Integer.valueOf(1), checked.firstKey());
        assertEquals("lastKey", Integer.valueOf(2), checked.lastKey());
        assertNull("comparator", checked.comparator());
    }

    public void testCheckedSortedSetSubSetIsChecked() {
        SortedSet<Integer> backing = new TreeSet<Integer>(listOf(1, 2, 3));
        SortedSet<Integer> checked = Collections.checkedSortedSet(backing, Integer.class);
        SortedSet<Integer> sub = checked.subSet(1, 3);
        expectThrows("sub add wrong type", ClassCastException.class, () -> ((Set) sub).add("x"));
        assertEquals("first", Integer.valueOf(1), checked.first());
        assertEquals("last", Integer.valueOf(3), checked.last());
    }

    // ------------------------------------------------------------------
    // unmodifiable (non-navigable) views
    // ------------------------------------------------------------------

    public void testUnmodifiableListIsAView() {
        List<Integer> backing = listOf(1, 2, 3);
        List<Integer> view = Collections.unmodifiableList(backing);
        backing.add(4);
        assertEquals("size", 4, view.size());
        assertEquals("get", Integer.valueOf(4), view.get(3));
    }

    public void testUnmodifiableListSubListIsAView() {
        List<Integer> backing = listOf(1, 2, 3, 4);
        List<Integer> sub = Collections.unmodifiableList(backing).subList(1, 3);
        assertEquals("sub", listOf(2, 3), sub);
        backing.set(1, 20);
        assertEquals("sub sees backing", listOf(20, 3), sub);
        expectThrows("sub set", UnsupportedOperationException.class, () -> sub.set(0, 0));
    }

    public void testUnmodifiableListIteratorRejectsMutation() {
        final List<Integer> view = Collections.unmodifiableList(listOf(1, 2));
        final ListIterator<Integer> it = view.listIterator();
        assertEquals("next", Integer.valueOf(1), it.next());
        expectThrows("set", UnsupportedOperationException.class, () -> it.set(9));
        expectThrows("add", UnsupportedOperationException.class, () -> it.add(9));
        expectThrows("remove", UnsupportedOperationException.class, () -> it.remove());
    }

    public void testUnmodifiableCollectionIteratorRemove() {
        final Collection<Integer> view = Collections.unmodifiableCollection(listOf(1, 2));
        final Iterator<Integer> it = view.iterator();
        it.next();
        expectThrows("remove", UnsupportedOperationException.class, () -> it.remove());
    }

    public void testUnmodifiableMapEntrySetIsReadOnly() {
        Map<Integer, String> backing = new TreeMap<Integer, String>();
        backing.put(1, "one");
        final Map<Integer, String> view = Collections.unmodifiableMap(backing);
        final Map.Entry<Integer, String> entry = view.entrySet().iterator().next();
        expectThrows("entry setValue", UnsupportedOperationException.class, () -> entry.setValue("x"));
        expectThrows("keySet remove", UnsupportedOperationException.class, () -> view.keySet().remove(1));
        expectThrows("values remove", UnsupportedOperationException.class, () -> view.values().remove("one"));
        expectThrows("put", UnsupportedOperationException.class, () -> view.put(2, "two"));
    }

    public void testUnmodifiableMapIsAView() {
        Map<Integer, String> backing = new TreeMap<Integer, String>();
        backing.put(1, "one");
        Map<Integer, String> view = Collections.unmodifiableMap(backing);
        backing.put(2, "two");
        assertEquals("size", 2, view.size());
        assertEquals("get", "two", view.get(2));
        assertTrue("entrySet", view.entrySet().containsAll(backing.entrySet()));
    }

    public void testUnmodifiableSortedMapHeadMapIsAView() {
        SortedMap<Integer, String> backing = new TreeMap<Integer, String>();
        backing.put(1, "one");
        backing.put(2, "two");
        backing.put(3, "three");
        SortedMap<Integer, String> view = Collections.unmodifiableSortedMap(backing);
        SortedMap<Integer, String> head = view.headMap(3);
        assertEquals("head size", 2, head.size());
        backing.put(2, "TWO");
        assertEquals("head sees update", "TWO", head.get(2));
        expectThrows("head put", UnsupportedOperationException.class, () -> head.put(0, "zero"));
    }

    public void testUnmodifiableSortedSetHeadSetIsAView() {
        SortedSet<Integer> backing = new TreeSet<Integer>(listOf(1, 2, 3));
        SortedSet<Integer> view = Collections.unmodifiableSortedSet(backing);
        SortedSet<Integer> head = view.headSet(3);
        assertEquals("head size", 2, head.size());
        backing.remove(2);
        assertFalse("head sees remove", head.contains(2));
        expectThrows("head add", UnsupportedOperationException.class, () -> head.add(0));
    }

    public void testUnmodifiableWrappersRejectNull() {
        expectThrows("collection", NullPointerException.class, () -> Collections.unmodifiableCollection(null));
        expectThrows("list", NullPointerException.class, () -> Collections.unmodifiableList(null));
        expectThrows("set", NullPointerException.class, () -> Collections.unmodifiableSet(null));
        expectThrows("map", NullPointerException.class, () -> Collections.unmodifiableMap(null));
        expectThrows("sortedMap", NullPointerException.class, () -> Collections.unmodifiableSortedMap(null));
        expectThrows("sortedSet", NullPointerException.class, () -> Collections.unmodifiableSortedSet(null));
    }

    // ------------------------------------------------------------------
    // synchronized (non-navigable) views
    // ------------------------------------------------------------------

    public void testSynchronizedListWritesThrough() {
        List<Integer> backing = listOf(1, 2);
        List<Integer> sync = Collections.synchronizedList(backing);
        sync.add(3);
        assertEquals("backing", listOf(1, 2, 3), backing);
        backing.add(4);
        assertEquals("sync", 4, sync.size());
        assertEquals("equals", backing, sync);
    }

    public void testSynchronizedListSubListSharesState() {
        List<Integer> backing = listOf(1, 2, 3, 4);
        List<Integer> sync = Collections.synchronizedList(backing);
        List<Integer> sub = sync.subList(1, 3);
        sub.set(0, 20);
        assertEquals("backing sees", Integer.valueOf(20), backing.get(1));
        backing.set(2, 30);
        assertEquals("sub sees", Integer.valueOf(30), sub.get(1));
    }

    public void testSynchronizedMapWritesThrough() {
        Map<Integer, String> backing = new HashMap<Integer, String>();
        Map<Integer, String> sync = Collections.synchronizedMap(backing);
        sync.put(1, "one");
        assertEquals("backing", "one", backing.get(1));
        backing.put(2, "two");
        assertEquals("sync", "two", sync.get(2));
        final Map.Entry<Integer, String> entry = sync.entrySet().iterator().next();
        entry.setValue("CHANGED");
        assertEquals("entry writes backing", "CHANGED", backing.get(entry.getKey()));
    }

    public void testSynchronizedSetWritesThrough() {
        Set<Integer> backing = new HashSet<Integer>(listOf(1));
        Set<Integer> sync = Collections.synchronizedSet(backing);
        sync.add(2);
        assertTrue("backing", backing.contains(2));
        backing.add(3);
        assertTrue("sync", sync.contains(3));
        assertEquals("equals", backing, sync);
    }

    public void testSynchronizedSortedMapHeadMapSharesState() {
        SortedMap<Integer, String> backing = new TreeMap<Integer, String>();
        backing.put(1, "one");
        backing.put(2, "two");
        backing.put(3, "three");
        SortedMap<Integer, String> sync = Collections.synchronizedSortedMap(backing);
        SortedMap<Integer, String> head = sync.headMap(3);
        head.put(2, "TWO");
        assertEquals("backing", "TWO", backing.get(2));
        backing.put(1, "ONE");
        assertEquals("head", "ONE", head.get(1));
    }

    public void testSynchronizedSortedSetHeadSetSharesState() {
        SortedSet<Integer> backing = new TreeSet<Integer>(listOf(1, 2, 3));
        SortedSet<Integer> sync = Collections.synchronizedSortedSet(backing);
        SortedSet<Integer> head = sync.headSet(3);
        head.remove(1);
        assertFalse("backing", backing.contains(1));
        backing.remove(2);
        assertFalse("head", head.contains(2));
    }

    public void testSynchronizedWrappersRejectNull() {
        expectThrows("collection", NullPointerException.class, () -> Collections.synchronizedCollection(null));
        expectThrows("list", NullPointerException.class, () -> Collections.synchronizedList(null));
        expectThrows("set", NullPointerException.class, () -> Collections.synchronizedSet(null));
        expectThrows("map", NullPointerException.class, () -> Collections.synchronizedMap(null));
        expectThrows("sortedMap", NullPointerException.class, () -> Collections.synchronizedSortedMap(null));
        expectThrows("sortedSet", NullPointerException.class, () -> Collections.synchronizedSortedSet(null));
    }

    // ------------------------------------------------------------------
    // serialization round trips
    // ------------------------------------------------------------------

    public void testSerializationOfEmptyListResolvesToSingleton() throws Exception {
        Object copy = roundTrip(Collections.emptyList());
        assertSame("readResolve", Collections.emptyList(), copy);
    }

    public void testSerializationOfSingletonList() throws Exception {
        List<String> original = Collections.singletonList("a");
        Object copy = roundTrip(original);
        assertEquals("equals", original, copy);
        assertEquals("size", 1, ((List) copy).size());
    }

    public void testSerializationOfNCopies() throws Exception {
        List<String> original = Collections.nCopies(3, "x");
        Object copy = roundTrip(original);
        assertEquals("equals", original, copy);
    }

    public void testSerializationOfReverseOrder() throws Exception {
        Comparator<Integer> original = Collections.reverseOrder();
        Object copy = roundTrip(original);
        assertSame("readResolve", original, copy);
    }

    public void testSerializationOfUnmodifiableList() throws Exception {
        List<Integer> original = Collections.unmodifiableList(new ArrayList<Integer>(listOf(1, 2)));
        Object copy = roundTrip(original);
        assertEquals("equals", original, copy);
        expectThrows("copy add", UnsupportedOperationException.class, () -> ((List) copy).add(3));
    }

    public void testSerializationOfSingletonMap() throws Exception {
        Map<String, Integer> original = Collections.singletonMap("a", 1);
        Object copy = roundTrip(original);
        assertEquals("equals", original, copy);
    }
}
