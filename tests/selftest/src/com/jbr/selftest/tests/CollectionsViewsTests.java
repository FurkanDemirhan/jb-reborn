package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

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
import java.util.LinkedHashMap;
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

/**
 * Self-tests for java.util.Collections: empty/singleton/nCopies values,
 * synchronized/unmodifiable/checked views (including the navigable views),
 * and the Java 6/7 utility algorithms.
 */
@SuppressWarnings({"unchecked", "rawtypes"})
public class CollectionsViewsTests {

    private static Block throwing(final Runnable r) {
        return new Block() {
            @Override public void run() {
                r.run();
            }
        };
    }

    // ------------------------------------------------------------------
    // Empty values
    // ------------------------------------------------------------------

    public void testEmptyListSizeAndContains() {
        List<String> list = Collections.emptyList();
        assertEquals("emptyList size", 0, list.size());
        assertTrue("emptyList isEmpty", list.isEmpty());
        assertFalse("emptyList contains", list.contains("x"));
    }

    public void testEmptyListGetThrows() {
        assertThrows("emptyList get", IndexOutOfBoundsException.class,
                throwing(() -> Collections.emptyList().get(0)));
    }

    public void testEmptyListAddThrows() {
        assertThrows("emptyList add", UnsupportedOperationException.class,
                throwing(() -> Collections.emptyList().add("x")));
    }

    public void testEmptyListIterator() {
        Iterator<String> it = Collections.<String>emptyList().iterator();
        assertFalse("emptyList iterator hasNext", it.hasNext());
        assertThrows("emptyList iterator next", NoSuchElementException.class,
                throwing(() -> it.next()));
    }

    public void testEmptyListEqualsEmptyArrayList() {
        assertEquals("emptyList equals empty ArrayList",
                new ArrayList<String>(), Collections.emptyList());
        assertEquals("emptyList hashCode",
                new ArrayList<String>().hashCode(), Collections.emptyList().hashCode());
    }

    public void testEmptySetSizeAndContains() {
        Set<String> set = Collections.emptySet();
        assertEquals("emptySet size", 0, set.size());
        assertFalse("emptySet contains", set.contains("x"));
    }

    public void testEmptySetIterator() {
        Iterator<String> it = Collections.<String>emptySet().iterator();
        assertFalse("emptySet iterator hasNext", it.hasNext());
        assertThrows("emptySet iterator next", NoSuchElementException.class,
                throwing(() -> it.next()));
    }

    public void testEmptySetAddThrows() {
        assertThrows("emptySet add", UnsupportedOperationException.class,
                throwing(() -> Collections.emptySet().add("x")));
    }

    public void testEmptyMapSizeAndLookup() {
        Map<String, Integer> map = Collections.emptyMap();
        assertEquals("emptyMap size", 0, map.size());
        assertTrue("emptyMap isEmpty", map.isEmpty());
        assertNull("emptyMap get", map.get("k"));
        assertFalse("emptyMap containsKey", map.containsKey("k"));
        assertFalse("emptyMap containsValue", map.containsValue(1));
    }

    public void testEmptyMapViewsAreEmpty() {
        Map<String, Integer> map = Collections.emptyMap();
        assertTrue("emptyMap entrySet empty", map.entrySet().isEmpty());
        assertTrue("emptyMap keySet empty", map.keySet().isEmpty());
        assertTrue("emptyMap values empty", map.values().isEmpty());
    }

    public void testEmptyMapPutThrows() {
        assertThrows("emptyMap put", UnsupportedOperationException.class,
                throwing(() -> Collections.emptyMap().put("k", 1)));
    }

    public void testEmptyEnumeration() {
        Enumeration<String> e = Collections.emptyEnumeration();
        assertFalse("emptyEnumeration hasMoreElements", e.hasMoreElements());
        assertThrows("emptyEnumeration nextElement", NoSuchElementException.class,
                throwing(() -> e.nextElement()));
    }

    public void testEmptyIteratorRemoveThrows() {
        Iterator<String> it = Collections.emptyIterator();
        assertThrows("emptyIterator remove", IllegalStateException.class,
                throwing(() -> it.remove()));
    }

    public void testEmptyListIteratorSecond() {
        ListIterator<String> it = Collections.emptyListIterator();
        assertFalse("emptyListIterator hasNext", it.hasNext());
        assertFalse("emptyListIterator hasPrevious", it.hasPrevious());
        assertEquals("emptyListIterator nextIndex", 0, it.nextIndex());
        assertEquals("emptyListIterator previousIndex", -1, it.previousIndex());
        assertThrows("emptyListIterator next", NoSuchElementException.class,
                throwing(() -> it.next()));
        assertThrows("emptyListIterator previous", NoSuchElementException.class,
                throwing(() -> it.previous()));
    }

    public void testEmptySortedSet() {
        SortedSet<String> s = Collections.emptySortedSet();
        assertNull("emptySortedSet comparator", s.comparator());
        assertThrows("emptySortedSet first", NoSuchElementException.class,
                throwing(() -> s.first()));
        assertThrows("emptySortedSet last", NoSuchElementException.class,
                throwing(() -> s.last()));
        assertTrue("emptySortedSet headSet empty", s.headSet("z").isEmpty());
    }

    public void testEmptyNavigableSet() {
        NavigableSet<String> s = Collections.emptyNavigableSet();
        assertNull("emptyNavigableSet lower", s.lower("a"));
        assertNull("emptyNavigableSet floor", s.floor("a"));
        assertNull("emptyNavigableSet ceiling", s.ceiling("a"));
        assertNull("emptyNavigableSet higher", s.higher("a"));
        assertThrows("emptyNavigableSet pollFirst", UnsupportedOperationException.class,
                throwing(() -> s.pollFirst()));
        assertThrows("emptyNavigableSet pollLast", UnsupportedOperationException.class,
                throwing(() -> s.pollLast()));
        assertTrue("emptyNavigableSet descending empty", s.descendingSet().isEmpty());
        assertTrue("emptyNavigableSet subSet empty",
                s.subSet("a", true, "b", true).isEmpty());
    }

    public void testEmptySortedMap() {
        SortedMap<String, Integer> m = Collections.emptySortedMap();
        assertNull("emptySortedMap comparator", m.comparator());
        assertThrows("emptySortedMap firstKey", NoSuchElementException.class,
                throwing(() -> m.firstKey()));
        assertThrows("emptySortedMap lastKey", NoSuchElementException.class,
                throwing(() -> m.lastKey()));
        assertTrue("emptySortedMap headMap empty", m.headMap("z").isEmpty());
    }

    public void testEmptyNavigableMap() {
        NavigableMap<String, Integer> m = Collections.emptyNavigableMap();
        assertNull("emptyNavigableMap lowerKey", m.lowerKey("a"));
        assertNull("emptyNavigableMap floorKey", m.floorKey("a"));
        assertNull("emptyNavigableMap ceilingKey", m.ceilingKey("a"));
        assertNull("emptyNavigableMap higherKey", m.higherKey("a"));
        assertNull("emptyNavigableMap firstEntry", m.firstEntry());
        assertNull("emptyNavigableMap lastEntry", m.lastEntry());
        assertThrows("emptyNavigableMap pollFirstEntry", UnsupportedOperationException.class,
                throwing(() -> m.pollFirstEntry()));
        assertTrue("emptyNavigableMap descending empty", m.descendingMap().isEmpty());
        assertTrue("emptyNavigableMap navigableKeySet empty", m.navigableKeySet().isEmpty());
    }

    // ------------------------------------------------------------------
    // Singleton values
    // ------------------------------------------------------------------

    public void testSingletonSet() {
        Set<String> s = Collections.singleton("a");
        assertEquals("singleton size", 1, s.size());
        assertTrue("singleton contains", s.contains("a"));
        assertFalse("singleton not contains", s.contains("b"));
        Iterator<String> it = s.iterator();
        assertTrue("singleton iterator hasNext", it.hasNext());
        assertEquals("singleton iterator next", "a", it.next());
        assertFalse("singleton iterator exhausted", it.hasNext());
    }

    public void testSingletonSetNull() {
        Set<String> s = Collections.singleton(null);
        assertTrue("singleton null contains", s.contains(null));
        assertFalse("singleton null not contains", s.contains("a"));
    }

    public void testSingletonSetImmutable() {
        assertThrows("singleton add", UnsupportedOperationException.class,
                throwing(() -> Collections.singleton("a").add("b")));
        Iterator<String> it = Collections.singleton("a").iterator();
        it.next();
        assertThrows("singleton iterator remove", UnsupportedOperationException.class,
                throwing(() -> it.remove()));
    }

    public void testSingletonList() {
        List<String> l = Collections.singletonList("a");
        assertEquals("singletonList size", 1, l.size());
        assertEquals("singletonList get", "a", l.get(0));
        assertThrows("singletonList get out of bounds", IndexOutOfBoundsException.class,
                throwing(() -> l.get(1)));
    }

    public void testSingletonListImmutable() {
        List<String> l = Collections.singletonList("a");
        assertThrows("singletonList add", UnsupportedOperationException.class,
                throwing(() -> l.add("b")));
        assertThrows("singletonList set", UnsupportedOperationException.class,
                throwing(() -> l.set(0, "b")));
    }

    public void testSingletonMap() {
        Map<String, Integer> m = Collections.singletonMap("k", 1);
        assertEquals("singletonMap size", 1, m.size());
        assertEquals("singletonMap get", Integer.valueOf(1), m.get("k"));
        assertNull("singletonMap get missing", m.get("x"));
        assertTrue("singletonMap containsKey", m.containsKey("k"));
        assertTrue("singletonMap containsValue", m.containsValue(1));
        Map.Entry<String, Integer> e = m.entrySet().iterator().next();
        assertEquals("singletonMap entry key", "k", e.getKey());
        assertEquals("singletonMap entry value", Integer.valueOf(1), e.getValue());
    }

    public void testSingletonMapImmutable() {
        Map<String, Integer> m = Collections.singletonMap("k", 1);
        assertThrows("singletonMap put", UnsupportedOperationException.class,
                throwing(() -> m.put("x", 2)));
        Iterator<Map.Entry<String, Integer>> it = m.entrySet().iterator();
        Map.Entry<String, Integer> e = it.next();
        assertThrows("singletonMap entry setValue", UnsupportedOperationException.class,
                throwing(() -> e.setValue(2)));
        assertThrows("singletonMap entry iterator remove", UnsupportedOperationException.class,
                throwing(() -> it.remove()));
    }

    // ------------------------------------------------------------------
    // nCopies
    // ------------------------------------------------------------------

    public void testNCopiesSizeAndGet() {
        List<String> l = Collections.nCopies(3, "a");
        assertEquals("nCopies size", 3, l.size());
        assertEquals("nCopies get 0", "a", l.get(0));
        assertEquals("nCopies get 2", "a", l.get(2));
        assertEquals("nCopies equals", Arrays.asList("a", "a", "a"), l);
    }

    public void testNCopiesContainsAndIndex() {
        List<String> l = Collections.nCopies(3, "a");
        assertTrue("nCopies contains", l.contains("a"));
        assertFalse("nCopies not contains", l.contains("b"));
        assertEquals("nCopies indexOf", 0, l.indexOf("a"));
        assertEquals("nCopies lastIndexOf", 2, l.lastIndexOf("a"));
    }

    public void testNCopiesNegativeThrows() {
        assertThrows("nCopies negative", IllegalArgumentException.class,
                throwing(() -> Collections.nCopies(-1, "a")));
    }

    public void testNCopiesGetOutOfBounds() {
        List<String> l = Collections.nCopies(2, "a");
        assertThrows("nCopies get negative", IndexOutOfBoundsException.class,
                throwing(() -> l.get(-1)));
        assertThrows("nCopies get too large", IndexOutOfBoundsException.class,
                throwing(() -> l.get(2)));
    }

    public void testNCopiesZero() {
        List<String> l = Collections.nCopies(0, "a");
        assertEquals("nCopies zero size", 0, l.size());
        assertTrue("nCopies zero isEmpty", l.isEmpty());
        assertEquals("nCopies zero equals emptyList", Collections.emptyList(), l);
        assertThrows("nCopies zero get", IndexOutOfBoundsException.class,
                throwing(() -> l.get(0)));
    }

    public void testNCopiesImmutable() {
        List<String> l = Collections.nCopies(2, "a");
        assertThrows("nCopies add", UnsupportedOperationException.class,
                throwing(() -> l.add("b")));
        assertThrows("nCopies set", UnsupportedOperationException.class,
                throwing(() -> l.set(0, "b")));
    }

    // ------------------------------------------------------------------
    // Unmodifiable views
    // ------------------------------------------------------------------

    public void testUnmodifiableCollectionIsView() {
        List<String> backing = new ArrayList<String>(Arrays.asList("a"));
        Collection<String> view = Collections.unmodifiableCollection(backing);
        assertEquals("unmodifiableCollection size before", 1, view.size());
        backing.add("b");
        assertEquals("unmodifiableCollection size after backing add", 2, view.size());
        assertTrue("unmodifiableCollection contains new", view.contains("b"));
    }

    public void testUnmodifiableCollectionMutationThrows() {
        Collection<String> view = Collections.unmodifiableCollection(new ArrayList<String>());
        assertThrows("unmodifiableCollection add", UnsupportedOperationException.class,
                throwing(() -> view.add("x")));
        assertThrows("unmodifiableCollection clear", UnsupportedOperationException.class,
                throwing(() -> view.clear()));
    }

    public void testUnmodifiableListOperations() {
        List<String> backing = new ArrayList<String>(Arrays.asList("a", "b", "a"));
        List<String> view = Collections.unmodifiableList(backing);
        assertEquals("unmodifiableList get", "a", view.get(0));
        assertEquals("unmodifiableList indexOf", 0, view.indexOf("a"));
        assertEquals("unmodifiableList lastIndexOf", 2, view.lastIndexOf("a"));
        assertThrows("unmodifiableList set", UnsupportedOperationException.class,
                throwing(() -> view.set(0, "z")));
    }

    public void testUnmodifiableListSubListIsView() {
        List<String> backing = new ArrayList<String>(Arrays.asList("a", "b", "c"));
        List<String> view = Collections.unmodifiableList(backing);
        List<String> sub = view.subList(0, 2);
        backing.set(0, "z");
        assertEquals("unmodifiableList subList sees backing set", "z", sub.get(0));
        assertThrows("unmodifiableList subList add", UnsupportedOperationException.class,
                throwing(() -> sub.add("x")));
    }

    public void testUnmodifiableListIteratorRemoveThrows() {
        List<String> view = Collections.unmodifiableList(
                new ArrayList<String>(Arrays.asList("a")));
        Iterator<String> it = view.iterator();
        it.next();
        assertThrows("unmodifiableList iterator remove", UnsupportedOperationException.class,
                throwing(() -> it.remove()));
        ListIterator<String> lit = view.listIterator();
        lit.next();
        assertThrows("unmodifiableList listIterator set", UnsupportedOperationException.class,
                throwing(() -> lit.set("b")));
    }

    public void testUnmodifiableSetIsView() {
        Set<String> backing = new HashSet<String>(Arrays.asList("a"));
        Set<String> view = Collections.unmodifiableSet(backing);
        backing.add("b");
        assertTrue("unmodifiableSet sees backing add", view.contains("b"));
        assertThrows("unmodifiableSet add", UnsupportedOperationException.class,
                throwing(() -> view.add("c")));
    }

    public void testUnmodifiableMapIsView() {
        Map<String, Integer> backing = new HashMap<String, Integer>();
        backing.put("a", 1);
        Map<String, Integer> view = Collections.unmodifiableMap(backing);
        backing.put("b", 2);
        assertEquals("unmodifiableMap sees backing put", Integer.valueOf(2), view.get("b"));
        assertThrows("unmodifiableMap put", UnsupportedOperationException.class,
                throwing(() -> view.put("c", 3)));
        Map.Entry<String, Integer> e = view.entrySet().iterator().next();
        assertThrows("unmodifiableMap entry setValue", UnsupportedOperationException.class,
                throwing(() -> e.setValue(9)));
    }

    public void testUnmodifiableMapKeySetAndValuesAreViews() {
        Map<String, Integer> backing = new HashMap<String, Integer>();
        backing.put("a", 1);
        Map<String, Integer> view = Collections.unmodifiableMap(backing);
        backing.put("b", 2);
        assertTrue("unmodifiableMap keySet view", view.keySet().contains("b"));
        assertTrue("unmodifiableMap values view", view.values().contains(2));
        assertThrows("unmodifiableMap keySet remove", UnsupportedOperationException.class,
                throwing(() -> view.keySet().remove("a")));
    }

    public void testUnmodifiableSortedMapHeadMapIsView() {
        SortedMap<String, Integer> backing = new TreeMap<String, Integer>();
        backing.put("a", 1);
        SortedMap<String, Integer> view = Collections.unmodifiableSortedMap(backing);
        backing.put("b", 2);
        SortedMap<String, Integer> head = view.headMap("c");
        assertTrue("unmodifiableSortedMap headMap sees backing", head.containsKey("b"));
        assertThrows("unmodifiableSortedMap headMap put", UnsupportedOperationException.class,
                throwing(() -> head.put("d", 4)));
    }

    public void testUnmodifiableSortedSetHeadSetIsView() {
        SortedSet<String> backing = new TreeSet<String>(Arrays.asList("a"));
        SortedSet<String> view = Collections.unmodifiableSortedSet(backing);
        backing.add("b");
        SortedSet<String> head = view.headSet("c");
        assertTrue("unmodifiableSortedSet headSet sees backing", head.contains("b"));
        assertThrows("unmodifiableSortedSet headSet add", UnsupportedOperationException.class,
                throwing(() -> head.add("d")));
    }

    public void testUnmodifiableNavigableMapQueries() {
        NavigableMap<String, Integer> backing = new TreeMap<String, Integer>();
        backing.put("b", 2);
        backing.put("d", 4);
        NavigableMap<String, Integer> view = Collections.unmodifiableNavigableMap(backing);
        assertEquals("unmodifiableNavigableMap lowerKey", "b", view.lowerKey("c"));
        assertEquals("unmodifiableNavigableMap floorKey", "b", view.floorKey("b"));
        assertEquals("unmodifiableNavigableMap ceilingKey", "d", view.ceilingKey("c"));
        assertEquals("unmodifiableNavigableMap higherKey", "d", view.higherKey("b"));
        assertEquals("unmodifiableNavigableMap firstKey", "b", view.firstKey());
        assertEquals("unmodifiableNavigableMap lastKey", "d", view.lastKey());
    }

    public void testUnmodifiableNavigableMapEntriesAreImmutable() {
        NavigableMap<String, Integer> backing = new TreeMap<String, Integer>();
        backing.put("b", 2);
        NavigableMap<String, Integer> view = Collections.unmodifiableNavigableMap(backing);
        Map.Entry<String, Integer> e = view.lowerEntry("c");
        assertEquals("unmodifiableNavigableMap lowerEntry key", "b", e.getKey());
        assertThrows("unmodifiableNavigableMap lowerEntry setValue",
                UnsupportedOperationException.class, throwing(() -> e.setValue(9)));
    }

    public void testUnmodifiableNavigableMapPollThrows() {
        NavigableMap<String, Integer> view = Collections.unmodifiableNavigableMap(
                new TreeMap<String, Integer>());
        assertThrows("unmodifiableNavigableMap pollFirstEntry",
                UnsupportedOperationException.class, throwing(() -> view.pollFirstEntry()));
        assertThrows("unmodifiableNavigableMap pollLastEntry",
                UnsupportedOperationException.class, throwing(() -> view.pollLastEntry()));
    }

    public void testUnmodifiableNavigableMapDescendingMapIsView() {
        NavigableMap<String, Integer> backing = new TreeMap<String, Integer>();
        backing.put("b", 2);
        NavigableMap<String, Integer> view = Collections.unmodifiableNavigableMap(backing);
        NavigableMap<String, Integer> desc = view.descendingMap();
        backing.put("a", 1);
        assertEquals("unmodifiableNavigableMap descending sees backing",
                Integer.valueOf(1), desc.get("a"));
        assertThrows("unmodifiableNavigableMap descending put",
                UnsupportedOperationException.class, throwing(() -> desc.put("z", 9)));
    }

    public void testUnmodifiableNavigableMapSubMapIsView() {
        NavigableMap<String, Integer> backing = new TreeMap<String, Integer>();
        backing.put("b", 2);
        NavigableMap<String, Integer> view = Collections.unmodifiableNavigableMap(backing);
        NavigableMap<String, Integer> sub = view.subMap("b", true, "z", false);
        backing.put("c", 3);
        assertTrue("unmodifiableNavigableMap subMap sees backing", sub.containsKey("c"));
        assertThrows("unmodifiableNavigableMap subMap put",
                UnsupportedOperationException.class, throwing(() -> sub.put("x", 9)));
    }

    public void testUnmodifiableNavigableSetQueries() {
        NavigableSet<String> backing = new TreeSet<String>(Arrays.asList("b", "d"));
        NavigableSet<String> view = Collections.unmodifiableNavigableSet(backing);
        assertEquals("unmodifiableNavigableSet lower", "b", view.lower("c"));
        assertEquals("unmodifiableNavigableSet floor", "b", view.floor("b"));
        assertEquals("unmodifiableNavigableSet ceiling", "d", view.ceiling("c"));
        assertEquals("unmodifiableNavigableSet higher", "d", view.higher("b"));
        assertEquals("unmodifiableNavigableSet first", "b", view.first());
        assertEquals("unmodifiableNavigableSet last", "d", view.last());
    }

    public void testUnmodifiableNavigableSetPollThrows() {
        NavigableSet<String> view = Collections.unmodifiableNavigableSet(
                new TreeSet<String>());
        assertThrows("unmodifiableNavigableSet pollFirst",
                UnsupportedOperationException.class, throwing(() -> view.pollFirst()));
        assertThrows("unmodifiableNavigableSet pollLast",
                UnsupportedOperationException.class, throwing(() -> view.pollLast()));
    }

    public void testUnmodifiableNavigableSetDescendingSetIsView() {
        NavigableSet<String> backing = new TreeSet<String>(Arrays.asList("b"));
        NavigableSet<String> view = Collections.unmodifiableNavigableSet(backing);
        NavigableSet<String> desc = view.descendingSet();
        backing.add("a");
        assertTrue("unmodifiableNavigableSet descending sees backing", desc.contains("a"));
        assertThrows("unmodifiableNavigableSet descending add",
                UnsupportedOperationException.class, throwing(() -> desc.add("z")));
    }

    public void testUnmodifiableNavigableSetSubSetIsView() {
        NavigableSet<String> backing = new TreeSet<String>(Arrays.asList("b"));
        NavigableSet<String> view = Collections.unmodifiableNavigableSet(backing);
        NavigableSet<String> sub = view.subSet("b", true, "z", false);
        backing.add("c");
        assertTrue("unmodifiableNavigableSet subSet sees backing", sub.contains("c"));
        assertThrows("unmodifiableNavigableSet subSet add",
                UnsupportedOperationException.class, throwing(() -> sub.add("x")));
    }

    // ------------------------------------------------------------------
    // Synchronized views
    // ------------------------------------------------------------------

    public void testSynchronizedCollectionIsView() {
        Collection<String> backing = new ArrayList<String>();
        Collection<String> view = Collections.synchronizedCollection(backing);
        view.add("a");
        assertTrue("synchronizedCollection add reaches backing", backing.contains("a"));
        backing.add("b");
        assertTrue("synchronizedCollection sees backing", view.contains("b"));
    }

    public void testSynchronizedListSubListSharesView() {
        List<String> backing = new ArrayList<String>(Arrays.asList("a", "b"));
        List<String> view = Collections.synchronizedList(backing);
        List<String> sub = view.subList(0, 2);
        view.set(0, "z");
        assertEquals("synchronizedList subList sees set", "z", sub.get(0));
        sub.set(1, "y");
        assertEquals("synchronizedList sees subList set", "y", backing.get(1));
    }

    public void testSynchronizedSetIsView() {
        Set<String> backing = new HashSet<String>();
        Set<String> view = Collections.synchronizedSet(backing);
        view.add("a");
        assertTrue("synchronizedSet add reaches backing", backing.contains("a"));
        backing.add("b");
        assertTrue("synchronizedSet sees backing", view.contains("b"));
    }

    public void testSynchronizedMapIsView() {
        Map<String, Integer> backing = new HashMap<String, Integer>();
        Map<String, Integer> view = Collections.synchronizedMap(backing);
        view.put("a", 1);
        assertEquals("synchronizedMap put reaches backing",
                Integer.valueOf(1), backing.get("a"));
        backing.put("b", 2);
        assertEquals("synchronizedMap sees backing", Integer.valueOf(2), view.get("b"));
        Map.Entry<String, Integer> e = view.entrySet().iterator().next();
        e.setValue(9);
        assertTrue("synchronizedMap entry setValue reaches backing",
                backing.containsValue(9));
    }

    public void testSynchronizedMapKeySetView() {
        Map<String, Integer> backing = new HashMap<String, Integer>();
        backing.put("a", 1);
        Map<String, Integer> view = Collections.synchronizedMap(backing);
        view.keySet().remove("a");
        assertFalse("synchronizedMap keySet remove reaches backing", backing.containsKey("a"));
    }

    public void testSynchronizedSortedMapHeadMapIsView() {
        SortedMap<String, Integer> backing = new TreeMap<String, Integer>();
        SortedMap<String, Integer> view = Collections.synchronizedSortedMap(backing);
        view.put("b", 2);
        SortedMap<String, Integer> head = view.headMap("c");
        backing.put("a", 1);
        assertEquals("synchronizedSortedMap headMap sees backing",
                Integer.valueOf(1), head.get("a"));
        head.put("aa", 11);
        assertEquals("synchronizedSortedMap headMap put reaches backing",
                Integer.valueOf(11), backing.get("aa"));
    }

    public void testSynchronizedSortedSetHeadSetIsView() {
        SortedSet<String> backing = new TreeSet<String>();
        SortedSet<String> view = Collections.synchronizedSortedSet(backing);
        view.add("b");
        SortedSet<String> head = view.headSet("c");
        backing.add("a");
        assertTrue("synchronizedSortedSet headSet sees backing", head.contains("a"));
        head.add("aa");
        assertTrue("synchronizedSortedSet headSet add reaches backing",
                backing.contains("aa"));
    }

    public void testSynchronizedNavigableMapQueriesAndPoll() {
        NavigableMap<String, Integer> backing = new TreeMap<String, Integer>();
        backing.put("b", 2);
        backing.put("d", 4);
        NavigableMap<String, Integer> view = Collections.synchronizedNavigableMap(backing);
        assertEquals("synchronizedNavigableMap lowerKey", "b", view.lowerKey("c"));
        assertEquals("synchronizedNavigableMap firstEntry key", "b",
                view.firstEntry().getKey());
        view.pollFirstEntry();
        assertFalse("synchronizedNavigableMap pollFirstEntry removes",
                backing.containsKey("b"));
    }

    public void testSynchronizedNavigableMapDescendingMapIsView() {
        NavigableMap<String, Integer> backing = new TreeMap<String, Integer>();
        NavigableMap<String, Integer> view = Collections.synchronizedNavigableMap(backing);
        backing.put("a", 1);
        NavigableMap<String, Integer> desc = view.descendingMap();
        desc.put("c", 3);
        assertEquals("synchronizedNavigableMap descending put reaches backing",
                Integer.valueOf(3), backing.get("c"));
        backing.put("e", 5);
        assertEquals("synchronizedNavigableMap descending sees backing",
                Integer.valueOf(5), desc.get("e"));
    }

    public void testSynchronizedNavigableSetQueriesAndPoll() {
        NavigableSet<String> backing = new TreeSet<String>(Arrays.asList("b", "d"));
        NavigableSet<String> view = Collections.synchronizedNavigableSet(backing);
        assertEquals("synchronizedNavigableSet lower", "b", view.lower("c"));
        view.pollFirst();
        assertFalse("synchronizedNavigableSet pollFirst removes", backing.contains("b"));
    }

    public void testSynchronizedNavigableSetDescendingSetIsView() {
        NavigableSet<String> backing = new TreeSet<String>(Arrays.asList("b"));
        NavigableSet<String> view = Collections.synchronizedNavigableSet(backing);
        NavigableSet<String> desc = view.descendingSet();
        desc.add("c");
        assertTrue("synchronizedNavigableSet descending add reaches backing",
                backing.contains("c"));
        backing.add("e");
        assertTrue("synchronizedNavigableSet descending sees backing", desc.contains("e"));
    }

    public void testSynchronizedViewsNullThrows() {
        assertThrows("synchronizedCollection null", NullPointerException.class,
                throwing(() -> Collections.synchronizedCollection(null)));
        assertThrows("synchronizedList null", NullPointerException.class,
                throwing(() -> Collections.synchronizedList(null)));
        assertThrows("synchronizedMap null", NullPointerException.class,
                throwing(() -> Collections.synchronizedMap(null)));
        assertThrows("synchronizedNavigableMap null", NullPointerException.class,
                throwing(() -> Collections.synchronizedNavigableMap(null)));
    }

    // ------------------------------------------------------------------
    // Checked views
    // ------------------------------------------------------------------

    public void testCheckedCollectionAcceptsCorrectType() {
        List<String> backing = new ArrayList<String>();
        Collection<String> checked = Collections.checkedCollection(backing, String.class);
        assertTrue("checkedCollection add correct type", checked.add("a"));
        assertTrue("checkedCollection reaches backing", backing.contains("a"));
    }

    public void testCheckedCollectionRejectsWrongType() {
        Collection raw = Collections.checkedCollection(new ArrayList<String>(), String.class);
        assertThrows("checkedCollection add wrong type", ClassCastException.class,
                throwing(() -> raw.add(Integer.valueOf(1))));
    }

    public void testCheckedCollectionAllowsNull() {
        List<String> backing = new ArrayList<String>();
        Collection<String> checked = Collections.checkedCollection(backing, String.class);
        checked.add(null);
        assertTrue("checkedCollection allows null", backing.contains(null));
    }

    public void testCheckedCollectionIsView() {
        List<String> backing = new ArrayList<String>();
        Collection<String> checked = Collections.checkedCollection(backing, String.class);
        checked.add("a");
        backing.add("b");
        assertTrue("checkedCollection sees backing", checked.contains("b"));
    }

    public void testCheckedListSetRejectsWrongType() {
        List raw = Collections.checkedList(new ArrayList<String>(Arrays.asList("a")),
                String.class);
        assertThrows("checkedList set wrong type", ClassCastException.class,
                throwing(() -> raw.set(0, Integer.valueOf(1))));
        assertThrows("checkedList add wrong type", ClassCastException.class,
                throwing(() -> raw.add(0, Integer.valueOf(1))));
    }

    public void testCheckedListIteratorAddRejectsWrongType() {
        List<String> checked = Collections.checkedList(new ArrayList<String>(), String.class);
        ListIterator rawIt = checked.listIterator();
        assertThrows("checkedList listIterator add wrong type", ClassCastException.class,
                throwing(() -> rawIt.add(Integer.valueOf(1))));
    }

    public void testCheckedListSubListIsChecked() {
        List<String> backing = new ArrayList<String>(Arrays.asList("a", "b"));
        List<String> checked = Collections.checkedList(backing, String.class);
        List<String> sub = checked.subList(0, 2);
        assertThrows("checkedList subList add wrong type", ClassCastException.class,
                throwing(() -> ((List) sub).add(Integer.valueOf(1))));
    }

    public void testCheckedSetRejectsWrongType() {
        Set raw = Collections.checkedSet(new HashSet<String>(), String.class);
        assertThrows("checkedSet add wrong type", ClassCastException.class,
                throwing(() -> raw.add(Integer.valueOf(1))));
    }

    public void testCheckedMapRejectsWrongKey() {
        Map raw = Collections.checkedMap(new HashMap<String, Integer>(),
                String.class, Integer.class);
        assertThrows("checkedMap put wrong key", ClassCastException.class,
                throwing(() -> raw.put(Integer.valueOf(1), Integer.valueOf(2))));
    }

    public void testCheckedMapRejectsWrongValue() {
        Map raw = Collections.checkedMap(new HashMap<String, Integer>(),
                String.class, Integer.class);
        assertThrows("checkedMap put wrong value", ClassCastException.class,
                throwing(() -> raw.put("k", "v")));
    }

    public void testCheckedMapEntrySetValueRejectsWrongType() {
        Map<String, Integer> backing = new HashMap<String, Integer>();
        backing.put("k", 1);
        Map<String, Integer> checked = Collections.checkedMap(backing,
                String.class, Integer.class);
        Map.Entry<String, Integer> e = checked.entrySet().iterator().next();
        assertThrows("checkedMap entry setValue wrong type", ClassCastException.class,
                throwing(() -> ((Map.Entry) e).setValue("v")));
    }

    public void testCheckedMapIsView() {
        Map<String, Integer> backing = new HashMap<String, Integer>();
        Map<String, Integer> checked = Collections.checkedMap(backing,
                String.class, Integer.class);
        checked.put("a", 1);
        assertEquals("checkedMap put reaches backing", Integer.valueOf(1), backing.get("a"));
        backing.put("b", 2);
        assertEquals("checkedMap sees backing", Integer.valueOf(2), checked.get("b"));
    }

    public void testCheckedSortedMapSubMapIsChecked() {
        SortedMap<String, Integer> backing = new TreeMap<String, Integer>();
        SortedMap<String, Integer> checked = Collections.checkedSortedMap(backing,
                String.class, Integer.class);
        SortedMap<String, Integer> sub = checked.subMap("a", "z");
        assertThrows("checkedSortedMap subMap wrong value", ClassCastException.class,
                throwing(() -> ((Map) sub).put("k", "v")));
    }

    public void testCheckedSortedSetSubSetIsChecked() {
        SortedSet<String> backing = new TreeSet<String>();
        SortedSet<String> checked = Collections.checkedSortedSet(backing, String.class);
        SortedSet<String> sub = checked.subSet("a", "z");
        assertThrows("checkedSortedSet subSet wrong type", ClassCastException.class,
                throwing(() -> ((Set) sub).add(Integer.valueOf(1))));
    }

    public void testCheckedQueueRejectsWrongType() {
        Queue raw = Collections.checkedQueue(new LinkedList<String>(), String.class);
        assertThrows("checkedQueue offer wrong type", ClassCastException.class,
                throwing(() -> raw.offer(Integer.valueOf(1))));
    }

    public void testCheckedNavigableMapRejectsWrongType() {
        NavigableMap<String, Integer> backing = new TreeMap<String, Integer>();
        NavigableMap<String, Integer> checked = Collections.checkedNavigableMap(backing,
                String.class, Integer.class);
        assertThrows("checkedNavigableMap put wrong value", ClassCastException.class,
                throwing(() -> ((Map) checked).put("k", "v")));
    }

    public void testCheckedNavigableSetRejectsWrongType() {
        NavigableSet<String> backing = new TreeSet<String>();
        NavigableSet<String> checked = Collections.checkedNavigableSet(backing, String.class);
        assertThrows("checkedNavigableSet add wrong type", ClassCastException.class,
                throwing(() -> ((Set) checked).add(Integer.valueOf(1))));
    }

    // ------------------------------------------------------------------
    // Algorithms
    // ------------------------------------------------------------------

    public void testBinarySearchFound() {
        List<Integer> list = Arrays.asList(10, 20, 30, 40);
        assertEquals("binarySearch found 10", 0, Collections.binarySearch(list, 10));
        assertEquals("binarySearch found 30", 2, Collections.binarySearch(list, 30));
    }

    public void testBinarySearchNotFound() {
        List<Integer> list = Arrays.asList(10, 20, 30);
        assertEquals("binarySearch below", -1, Collections.binarySearch(list, 5));
        assertEquals("binarySearch between", -3, Collections.binarySearch(list, 25));
        assertEquals("binarySearch above", -4, Collections.binarySearch(list, 35));
    }

    public void testBinarySearchEmpty() {
        assertEquals("binarySearch empty", -1,
                Collections.binarySearch(new ArrayList<Integer>(), 1));
    }

    public void testBinarySearchNullListThrows() {
        assertThrows("binarySearch null list", NullPointerException.class,
                throwing(() -> Collections.binarySearch((List<Integer>) null, 1)));
    }

    public void testBinarySearchNonRandomAccess() {
        List<Integer> list = new LinkedList<Integer>(Arrays.asList(10, 20, 30));
        assertEquals("binarySearch linked found", 1, Collections.binarySearch(list, 20));
        assertEquals("binarySearch linked missing", -3, Collections.binarySearch(list, 25));
    }

    public void testBinarySearchComparator() {
        List<String> list = Arrays.asList("a", "ccc", "bbbb");
        Comparator<String> byLength = new Comparator<String>() {
            @Override public int compare(String a, String b) {
                return a.length() - b.length();
            }
        };
        assertEquals("binarySearch comparator found", 1,
                Collections.binarySearch(list, "ddd", byLength));
        assertEquals("binarySearch comparator missing", -2,
                Collections.binarySearch(list, "ee", byLength));
    }

    public void testBinarySearchComparatorNullUsesNatural() {
        List<Integer> list = Arrays.asList(1, 2, 3);
        assertEquals("binarySearch null comparator", 1,
                Collections.binarySearch(list, 2, null));
    }

    public void testCopyBasic() {
        List<String> src = Arrays.asList("a", "b");
        List<String> dst = new ArrayList<String>(Arrays.asList("x", "y", "z"));
        Collections.copy(dst, src);
        assertEquals("copy first", Arrays.asList("a", "b", "z"), dst);
    }

    public void testCopyDestinationSmallerThrows() {
        assertThrows("copy destination smaller", IndexOutOfBoundsException.class,
                throwing(() -> Collections.copy(new ArrayList<String>(),
                        Arrays.asList("a"))));
    }

    public void testCopyEmptySource() {
        List<String> dst = new ArrayList<String>(Arrays.asList("x", "y"));
        Collections.copy(dst, Collections.<String>emptyList());
        assertEquals("copy empty source", Arrays.asList("x", "y"), dst);
    }

    public void testEnumerationRoundTrip() {
        List<String> list = Arrays.asList("a", "b");
        Enumeration<String> e = Collections.enumeration(list);
        assertTrue("enumeration hasMore", e.hasMoreElements());
        assertEquals("enumeration first", "a", e.nextElement());
        assertEquals("enumeration second", "b", e.nextElement());
        assertFalse("enumeration exhausted", e.hasMoreElements());
        assertThrows("enumeration next after end", NoSuchElementException.class,
                throwing(() -> e.nextElement()));
    }

    public void testEnumerationEmpty() {
        Enumeration<String> e = Collections.enumeration(Collections.<String>emptyList());
        assertFalse("enumeration empty hasMore", e.hasMoreElements());
    }

    public void testFill() {
        List<String> list = new ArrayList<String>(Arrays.asList("a", "b"));
        Collections.fill(list, "x");
        assertEquals("fill all", Arrays.asList("x", "x"), list);
    }

    public void testFillEmpty() {
        List<String> list = new ArrayList<String>();
        Collections.fill(list, "x");
        assertTrue("fill empty unchanged", list.isEmpty());
    }

    public void testFillUnmodifiableThrows() {
        List<String> list = Collections.unmodifiableList(
                new ArrayList<String>(Arrays.asList("a")));
        assertThrows("fill unmodifiable", UnsupportedOperationException.class,
                throwing(() -> Collections.fill(list, "x")));
    }

    public void testMaxNatural() {
        assertEquals("max natural", "c", Collections.max(Arrays.asList("a", "c", "b")));
    }

    public void testMaxComparator() {
        Comparator<String> byLength = new Comparator<String>() {
            @Override public int compare(String a, String b) {
                return a.length() - b.length();
            }
        };
        assertEquals("max comparator", "ccc",
                Collections.max(Arrays.asList("a", "ccc", "bb"), byLength));
    }

    public void testMaxEmptyThrows() {
        assertThrows("max empty", NoSuchElementException.class,
                throwing(() -> Collections.max(new ArrayList<String>())));
    }

    public void testMinNatural() {
        assertEquals("min natural", "a", Collections.min(Arrays.asList("b", "a", "c")));
    }

    public void testMinComparator() {
        Comparator<String> byLength = new Comparator<String>() {
            @Override public int compare(String a, String b) {
                return a.length() - b.length();
            }
        };
        assertEquals("min comparator", "a",
                Collections.min(Arrays.asList("ccc", "a", "bb"), byLength));
    }

    public void testMinEmptyThrows() {
        assertThrows("min empty", NoSuchElementException.class,
                throwing(() -> Collections.min(new ArrayList<String>())));
    }

    public void testReverseEven() {
        List<String> list = new ArrayList<String>(Arrays.asList("a", "b", "c", "d"));
        Collections.reverse(list);
        assertEquals("reverse even", Arrays.asList("d", "c", "b", "a"), list);
    }

    public void testReverseOdd() {
        List<String> list = new ArrayList<String>(Arrays.asList("a", "b", "c"));
        Collections.reverse(list);
        assertEquals("reverse odd", Arrays.asList("c", "b", "a"), list);
    }

    public void testReverseEmpty() {
        List<String> list = new ArrayList<String>();
        Collections.reverse(list);
        assertTrue("reverse empty unchanged", list.isEmpty());
    }

    public void testReverseUnmodifiableThrows() {
        List<String> list = Collections.unmodifiableList(
                new ArrayList<String>(Arrays.asList("a", "b")));
        assertThrows("reverse unmodifiable", UnsupportedOperationException.class,
                throwing(() -> Collections.reverse(list)));
    }

    public void testReverseOrderNatural() {
        Comparator<String> c = Collections.reverseOrder();
        assertTrue("reverseOrder natural a before b", c.compare("a", "b") > 0);
        assertTrue("reverseOrder natural b after a", c.compare("b", "a") < 0);
        assertEquals("reverseOrder natural equal", 0, c.compare("a", "a"));
    }

    public void testReverseOrderComparator() {
        Comparator<String> byLength = new Comparator<String>() {
            @Override public int compare(String a, String b) {
                return a.length() - b.length();
            }
        };
        Comparator<String> rev = Collections.reverseOrder(byLength);
        assertTrue("reverseOrder comparator", rev.compare("a", "ccc") > 0);
    }

    public void testReverseOrderDoubleReverse() {
        Comparator<String> byLength = new Comparator<String>() {
            @Override public int compare(String a, String b) {
                return a.length() - b.length();
            }
        };
        Comparator<String> rr = Collections.reverseOrder(Collections.reverseOrder(byLength));
        assertEquals("double reverse a b", byLength.compare("a", "ccc"),
                rr.compare("a", "ccc"));
        assertEquals("double reverse c a", byLength.compare("ccc", "a"),
                rr.compare("ccc", "a"));
    }

    public void testShuffleKeepsElements() {
        List<Integer> list = new ArrayList<Integer>(Arrays.asList(1, 2, 3, 4, 5));
        Collections.shuffle(list, new Random(7));
        assertEquals("shuffle size", 5, list.size());
        Collections.sort(list);
        assertEquals("shuffle keeps elements", Arrays.asList(1, 2, 3, 4, 5), list);
    }

    public void testShuffleSeededDeterministic() {
        List<Integer> a = new ArrayList<Integer>(Arrays.asList(1, 2, 3, 4, 5));
        List<Integer> b = new ArrayList<Integer>(Arrays.asList(1, 2, 3, 4, 5));
        Collections.shuffle(a, new Random(42));
        Collections.shuffle(b, new Random(42));
        assertEquals("shuffle same seed", a, b);
    }

    public void testShuffleEmptyAndSingle() {
        List<String> empty = new ArrayList<String>();
        Collections.shuffle(empty, new Random(1));
        assertTrue("shuffle empty unchanged", empty.isEmpty());
        List<String> single = new ArrayList<String>(Arrays.asList("a"));
        Collections.shuffle(single, new Random(1));
        assertEquals("shuffle single unchanged", Arrays.asList("a"), single);
    }

    public void testShuffleUnmodifiableThrows() {
        List<String> list = Collections.unmodifiableList(
                new ArrayList<String>(Arrays.asList("a", "b")));
        assertThrows("shuffle unmodifiable", UnsupportedOperationException.class,
                throwing(() -> Collections.shuffle(list)));
    }

    public void testSortNatural() {
        List<String> list = new ArrayList<String>(Arrays.asList("c", "a", "b"));
        Collections.sort(list);
        assertEquals("sort natural", Arrays.asList("a", "b", "c"), list);
    }

    public void testSortComparator() {
        List<String> list = new ArrayList<String>(Arrays.asList("ccc", "a", "bb"));
        Comparator<String> byLength = new Comparator<String>() {
            @Override public int compare(String a, String b) {
                return a.length() - b.length();
            }
        };
        Collections.sort(list, byLength);
        assertEquals("sort comparator", Arrays.asList("a", "bb", "ccc"), list);
    }

    public void testSortStable() {
        List<Item> items = new ArrayList<Item>();
        items.add(new Item("b", 1));
        items.add(new Item("a", 2));
        items.add(new Item("b", 3));
        Collections.sort(items, new Comparator<Item>() {
            @Override public int compare(Item x, Item y) {
                return x.key.compareTo(y.key);
            }
        });
        assertEquals("stable sort first", 2, items.get(0).id);
        assertEquals("stable sort second", 1, items.get(1).id);
        assertEquals("stable sort third", 3, items.get(2).id);
    }

    public void testSortNullComparatorUsesNatural() {
        List<Integer> list = new ArrayList<Integer>(Arrays.asList(3, 1, 2));
        Collections.sort(list, null);
        assertEquals("sort null comparator", Arrays.asList(1, 2, 3), list);
    }

    public void testSortUnmodifiableThrows() {
        List<String> list = Collections.unmodifiableList(
                new ArrayList<String>(Arrays.asList("b", "a")));
        assertThrows("sort unmodifiable", UnsupportedOperationException.class,
                throwing(() -> Collections.sort(list)));
    }

    public void testSwap() {
        List<String> list = new ArrayList<String>(Arrays.asList("a", "b"));
        Collections.swap(list, 0, 1);
        assertEquals("swap", Arrays.asList("b", "a"), list);
    }

    public void testSwapSameIndex() {
        List<String> list = new ArrayList<String>(Arrays.asList("a", "b"));
        Collections.swap(list, 1, 1);
        assertEquals("swap same index", Arrays.asList("a", "b"), list);
    }

    public void testSwapOutOfBounds() {
        List<String> list = new ArrayList<String>(Arrays.asList("a", "b"));
        assertThrows("swap negative", IndexOutOfBoundsException.class,
                throwing(() -> Collections.swap(list, -1, 0)));
        assertThrows("swap too large", IndexOutOfBoundsException.class,
                throwing(() -> Collections.swap(list, 0, 2)));
    }

    public void testSwapNullList() {
        assertThrows("swap null list", NullPointerException.class,
                throwing(() -> Collections.swap(null, 0, 0)));
    }

    public void testReplaceAll() {
        List<String> list = new ArrayList<String>(Arrays.asList("a", "b", "a"));
        assertTrue("replaceAll found", Collections.replaceAll(list, "a", "x"));
        assertEquals("replaceAll result", Arrays.asList("x", "b", "x"), list);
    }

    public void testReplaceAllNoMatch() {
        List<String> list = new ArrayList<String>(Arrays.asList("a", "b"));
        assertFalse("replaceAll no match", Collections.replaceAll(list, "c", "x"));
        assertEquals("replaceAll no match unchanged", Arrays.asList("a", "b"), list);
    }

    public void testReplaceAllNull() {
        List<String> list = new ArrayList<String>(Arrays.asList("a", null, "b", null));
        assertTrue("replaceAll null found", Collections.replaceAll(list, null, "x"));
        assertEquals("replaceAll null result",
                Arrays.asList("a", "x", "b", "x"), list);
    }

    public void testRotatePositive() {
        List<Integer> list = new ArrayList<Integer>();
        for (int i = 0; i < 10; i++) {
            list.add(i);
        }
        Collections.rotate(list, 3);
        assertEquals("rotate positive",
                Arrays.asList(7, 8, 9, 0, 1, 2, 3, 4, 5, 6), list);
    }

    public void testRotateNegative() {
        List<Integer> list = new ArrayList<Integer>();
        for (int i = 0; i < 10; i++) {
            list.add(i);
        }
        Collections.rotate(list, -7);
        assertEquals("rotate negative",
                Arrays.asList(7, 8, 9, 0, 1, 2, 3, 4, 5, 6), list);
    }

    public void testRotateMultipleOfSize() {
        List<Integer> list = new ArrayList<Integer>(Arrays.asList(1, 2, 3));
        Collections.rotate(list, 3);
        assertEquals("rotate multiple of size", Arrays.asList(1, 2, 3), list);
        Collections.rotate(list, 0);
        assertEquals("rotate zero", Arrays.asList(1, 2, 3), list);
    }

    public void testRotateEmpty() {
        List<Integer> list = new ArrayList<Integer>();
        Collections.rotate(list, 4);
        assertTrue("rotate empty unchanged", list.isEmpty());
    }

    public void testRotateLinkedList() {
        List<Integer> list = new LinkedList<Integer>(Arrays.asList(1, 2, 3, 4, 5));
        Collections.rotate(list, 2);
        assertEquals("rotate LinkedList", Arrays.asList(4, 5, 1, 2, 3), list);
    }

    public void testIndexOfSubList() {
        List<Integer> list = Arrays.asList(1, 2, 3, 1, 2);
        assertEquals("indexOfSubList first", 0,
                Collections.indexOfSubList(list, Arrays.asList(1, 2)));
        assertEquals("indexOfSubList middle", 1,
                Collections.indexOfSubList(list, Arrays.asList(2, 3)));
        assertEquals("indexOfSubList not found", -1,
                Collections.indexOfSubList(list, Arrays.asList(3, 2)));
    }

    public void testIndexOfSubListEmpty() {
        assertEquals("indexOfSubList empty", 0,
                Collections.indexOfSubList(Arrays.asList(1, 2), new ArrayList<Integer>()));
    }

    public void testIndexOfSubListLarger() {
        assertEquals("indexOfSubList larger", -1,
                Collections.indexOfSubList(Arrays.asList(1),
                        Arrays.asList(1, 2)));
    }

    public void testLastIndexOfSubList() {
        List<Integer> list = Arrays.asList(1, 2, 3, 1, 2);
        assertEquals("lastIndexOfSubList", 3,
                Collections.lastIndexOfSubList(list, Arrays.asList(1, 2)));
        assertEquals("lastIndexOfSubList middle", 1,
                Collections.lastIndexOfSubList(list, Arrays.asList(2, 3)));
    }

    public void testLastIndexOfSubListEmpty() {
        assertEquals("lastIndexOfSubList empty", 2,
                Collections.lastIndexOfSubList(Arrays.asList(1, 2),
                        new ArrayList<Integer>()));
    }

    public void testListFromEnumeration() {
        Enumeration<String> e = Collections.enumeration(Arrays.asList("a", "b"));
        ArrayList<String> list = Collections.list(e);
        assertEquals("list from enumeration", Arrays.asList("a", "b"), list);
        assertTrue("list from enumeration is ArrayList", list instanceof ArrayList);
    }

    public void testListFromEmptyEnumeration() {
        ArrayList<String> list = Collections.list(
                Collections.<String>emptyEnumeration());
        assertTrue("list from empty enumeration", list.isEmpty());
    }

    public void testFrequency() {
        List<String> list = Arrays.asList("a", "b", "a", null);
        assertEquals("frequency a", 2, Collections.frequency(list, "a"));
        assertEquals("frequency null", 1, Collections.frequency(list, null));
        assertEquals("frequency missing", 0, Collections.frequency(list, "c"));
    }

    public void testFrequencyEmpty() {
        assertEquals("frequency empty", 0,
                Collections.frequency(new ArrayList<String>(), "a"));
    }

    public void testFrequencyNullCollectionThrows() {
        assertThrows("frequency null collection", NullPointerException.class,
                throwing(() -> Collections.frequency(null, "a")));
    }

    public void testAddAll() {
        List<String> list = new ArrayList<String>();
        assertTrue("addAll changed", Collections.addAll(list, "a", "b"));
        assertEquals("addAll result", Arrays.asList("a", "b"), list);
    }

    public void testAddAllNoChange() {
        Set<String> set = new HashSet<String>(Arrays.asList("a"));
        assertFalse("addAll no change", Collections.addAll(set, "a"));
    }

    public void testAddAllEmptyVarargs() {
        List<String> list = new ArrayList<String>();
        assertFalse("addAll empty varargs", Collections.addAll(list));
        assertTrue("addAll empty varargs leaves empty", list.isEmpty());
    }

    public void testDisjoint() {
        assertTrue("disjoint empty", Collections.disjoint(
                new ArrayList<String>(), Arrays.asList("a")));
        assertTrue("disjoint different", Collections.disjoint(
                Arrays.asList("a", "b"), Arrays.asList("c", "d")));
        assertFalse("disjoint common", Collections.disjoint(
                Arrays.asList("a", "b"), Arrays.asList("b", "c")));
    }

    public void testDisjointNullElement() {
        assertFalse("disjoint null common", Collections.disjoint(
                Arrays.asList((String) null), Arrays.asList((String) null)));
        assertTrue("disjoint null different", Collections.disjoint(
                Arrays.asList((String) null), Arrays.asList("a")));
    }

    public void testNewSetFromMap() {
        Map<String, Boolean> map = new LinkedHashMap<String, Boolean>();
        Set<String> set = Collections.newSetFromMap(map);
        assertTrue("newSetFromMap add new", set.add("a"));
        assertFalse("newSetFromMap add duplicate", set.add("a"));
        assertEquals("newSetFromMap size", 1, set.size());
        assertTrue("newSetFromMap map value", map.get("a"));
        assertTrue("newSetFromMap remove", set.remove("a"));
        assertFalse("newSetFromMap map after remove", map.containsKey("a"));
    }

    public void testNewSetFromMapIsView() {
        Map<String, Boolean> map = new LinkedHashMap<String, Boolean>();
        Set<String> set = Collections.newSetFromMap(map);
        map.put("b", Boolean.TRUE);
        assertTrue("newSetFromMap sees map", set.contains("b"));
        set.add("c");
        assertTrue("newSetFromMap reaches map", map.containsKey("c"));
        set.clear();
        assertTrue("newSetFromMap clear clears map", map.isEmpty());
    }

    public void testNewSetFromMapNonEmptyThrows() {
        Map<String, Boolean> map = new LinkedHashMap<String, Boolean>();
        map.put("a", Boolean.TRUE);
        assertThrows("newSetFromMap non-empty", IllegalArgumentException.class,
                throwing(() -> Collections.newSetFromMap(map)));
    }

    public void testAsLifoQueue() {
        Deque<Integer> deque = new ArrayDeque<Integer>();
        Queue<Integer> queue = Collections.asLifoQueue(deque);
        assertTrue("asLifoQueue offer 1", queue.offer(1));
        assertTrue("asLifoQueue offer 2", queue.offer(2));
        assertEquals("asLifoQueue peek", Integer.valueOf(2), queue.peek());
        assertEquals("asLifoQueue poll", Integer.valueOf(2), queue.poll());
        assertEquals("asLifoQueue poll second", Integer.valueOf(1), queue.poll());
        assertNull("asLifoQueue poll empty", queue.poll());
    }

    public void testAsLifoQueueAddUsesPush() {
        Deque<Integer> deque = new ArrayDeque<Integer>();
        Queue<Integer> queue = Collections.asLifoQueue(deque);
        queue.add(1);
        queue.add(2);
        assertEquals("asLifoQueue add uses push", Integer.valueOf(2), deque.peekFirst());
        assertEquals("asLifoQueue size", 2, queue.size());
    }

    public void testAsLifoQueueEmptyThrows() {
        Queue<String> queue = Collections.asLifoQueue(new ArrayDeque<String>());
        assertThrows("asLifoQueue element empty", NoSuchElementException.class,
                throwing(() -> queue.element()));
        assertThrows("asLifoQueue remove empty", NoSuchElementException.class,
                throwing(() -> queue.remove()));
    }

    private static final class Item {
        final String key;
        final int id;

        Item(String key, int id) {
            this.key = key;
            this.id = id;
        }
    }
}
