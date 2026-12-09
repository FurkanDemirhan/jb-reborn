package com.jbr.selftest.tests;

import java.util.*;

import static com.jbr.selftest.JbrCheck.*;

public class CollectionsTests {

    private interface ThrowingRunnable {
        void run() throws Throwable;
    }

    private static void expectThrows(String msg, Class<? extends Throwable> expected,
            ThrowingRunnable runnable) {
        try {
            runnable.run();
        } catch (Throwable t) {
            assertTrue(msg + ": expected " + expected.getSimpleName()
                    + " but got " + t.getClass().getName(), expected.isInstance(t));
            return;
        }
        fail(msg + ": expected " + expected.getSimpleName() + " but nothing was thrown");
    }

    public void testBinarySearchFound() {
        List<String> list = Arrays.asList("a", "b", "c");
        assertEquals("binarySearch b", 1, Collections.binarySearch(list, "b"));
    }

    public void testBinarySearchMissingInsertionPoint() {
        List<Integer> list = Arrays.asList(10, 20, 30);
        assertEquals("binarySearch 25", -3, Collections.binarySearch(list, 25));
        assertEquals("binarySearch 5", -1, Collections.binarySearch(list, 5));
        assertEquals("binarySearch 35", -4, Collections.binarySearch(list, 35));
    }

    public void testBinarySearchEmpty() {
        assertEquals("empty binarySearch", -1,
                Collections.binarySearch(Collections.<String>emptyList(), "a"));
    }

    public void testBinarySearchNullList() {
        expectThrows("binarySearch null list", NullPointerException.class,
                () -> Collections.binarySearch(null, "a"));
    }

    public void testBinarySearchNonRandomAccess() {
        List<String> list = new LinkedList<String>(Arrays.asList("a", "b", "c"));
        assertEquals("linked binarySearch b", 1, Collections.binarySearch(list, "b"));
        assertEquals("linked binarySearch d", -4, Collections.binarySearch(list, "d"));
    }

    public void testBinarySearchComparator() {
        List<String> list = Arrays.asList("a", "bb", "ccc");
        Comparator<String> byLength = new Comparator<String>() {
            public int compare(String a, String b) {
                return a.length() - b.length();
            }
        };
        assertEquals("comparator binarySearch bb", 1,
                Collections.binarySearch(list, "xx", byLength));
    }

    public void testBinarySearchComparatorNullUsesNatural() {
        List<String> list = Arrays.asList("a", "b", "c");
        assertEquals("null comparator binarySearch b", 1,
                Collections.binarySearch(list, "b", null));
    }

    public void testBinarySearchComparatorNonRandomAccess() {
        List<String> list = new LinkedList<String>(Arrays.asList("a", "bb", "ccc"));
        Comparator<String> byLength = new Comparator<String>() {
            public int compare(String a, String b) {
                return a.length() - b.length();
            }
        };
        assertEquals("linked comparator binarySearch xx", 1,
                Collections.binarySearch(list, "xx", byLength));
    }

    public void testCopy() {
        List<String> dest = new ArrayList<String>(Arrays.asList("x", "y", "z"));
        Collections.copy(dest, Arrays.asList("a", "b"));
        assertEquals("copy 0", "a", dest.get(0));
        assertEquals("copy 1", "b", dest.get(1));
    }

    public void testCopyLeavesExtraDestination() {
        List<String> dest = new ArrayList<String>(Arrays.asList("x", "y", "z"));
        Collections.copy(dest, Arrays.asList("a"));
        assertEquals("copy extra", "y", dest.get(1));
        assertEquals("copy extra 2", "z", dest.get(2));
    }

    public void testCopyDestinationTooSmall() {
        expectThrows("copy too small", IndexOutOfBoundsException.class,
                () -> Collections.copy(new ArrayList<String>(), Arrays.asList("a")));
    }

    public void testCopyUnmodifiable() {
        expectThrows("copy unmodifiable", UnsupportedOperationException.class,
                () -> Collections.copy(Collections.unmodifiableList(
                        new ArrayList<String>(Arrays.asList("x"))), Arrays.asList("a")));
    }

    public void testEnumeration() {
        Enumeration<String> e = Collections.enumeration(Arrays.asList("a", "b"));
        assertTrue("enumeration has a", e.hasMoreElements());
        assertEquals("enumeration first", "a", e.nextElement());
        assertEquals("enumeration second", "b", e.nextElement());
        assertFalse("enumeration end", e.hasMoreElements());
    }

    public void testEnumerationEmpty() {
        Enumeration<String> e = Collections.enumeration(Collections.<String>emptyList());
        assertFalse("empty enumeration", e.hasMoreElements());
        expectThrows("empty enumeration next", NoSuchElementException.class, () -> e.nextElement());
    }

    public void testFill() {
        List<String> list = new ArrayList<String>(Arrays.asList("a", "b", "c"));
        Collections.fill(list, "x");
        assertEquals("fill", Arrays.asList("x", "x", "x"), list);
    }

    public void testFillEmpty() {
        List<String> list = new ArrayList<String>();
        Collections.fill(list, "x");
        assertTrue("fill empty", list.isEmpty());
    }

    public void testFillUnmodifiable() {
        expectThrows("fill unmodifiable", UnsupportedOperationException.class,
                () -> Collections.fill(Collections.unmodifiableList(
                        new ArrayList<String>(Arrays.asList("a"))), "x"));
    }

    public void testMaxNatural() {
        assertEquals("max natural", Integer.valueOf(5),
                Collections.max(Arrays.asList(1, 5, 3)));
    }

    public void testMaxComparator() {
        Comparator<String> byLength = new Comparator<String>() {
            public int compare(String a, String b) {
                return a.length() - b.length();
            }
        };
        assertEquals("max comparator", "ccc",
                Collections.max(Arrays.asList("a", "bb", "ccc"), byLength));
    }

    public void testMaxEmpty() {
        List<Integer> empty = new ArrayList<Integer>();
        expectThrows("max empty", NoSuchElementException.class, () -> Collections.max(empty));
    }

    public void testMaxNullComparator() {
        assertEquals("max null comparator", "b",
                Collections.max(Arrays.asList("a", "b"), null));
    }

    public void testMinNatural() {
        assertEquals("min natural", Integer.valueOf(1),
                Collections.min(Arrays.asList(3, 1, 5)));
    }

    public void testMinComparator() {
        Comparator<String> byLength = new Comparator<String>() {
            public int compare(String a, String b) {
                return a.length() - b.length();
            }
        };
        assertEquals("min comparator", "a",
                Collections.min(Arrays.asList("bb", "a", "ccc"), byLength));
    }

    public void testMinEmpty() {
        List<Integer> empty = new ArrayList<Integer>();
        expectThrows("min empty", NoSuchElementException.class, () -> Collections.min(empty));
    }

    public void testNCopies() {
        List<String> copies = Collections.nCopies(3, "x");
        assertEquals("nCopies size", 3, copies.size());
        assertEquals("nCopies get", "x", copies.get(1));
        assertTrue("nCopies contains", copies.contains("x"));
    }

    public void testNCopiesZero() {
        List<String> copies = Collections.nCopies(0, "x");
        assertTrue("nCopies zero empty", copies.isEmpty());
        assertEquals("nCopies zero contains", false, copies.contains("x"));
    }

    public void testNCopiesNegative() {
        expectThrows("nCopies negative", IllegalArgumentException.class,
                () -> Collections.nCopies(-1, "x"));
    }

    public void testNCopiesImmutable() {
        List<String> copies = Collections.nCopies(2, "x");
        expectThrows("nCopies add", UnsupportedOperationException.class,
                () -> copies.add("y"));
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
        assertTrue("reverse empty", list.isEmpty());
    }

    public void testReverseUnmodifiable() {
        expectThrows("reverse unmodifiable", UnsupportedOperationException.class,
                () -> Collections.reverse(Collections.unmodifiableList(
                        new ArrayList<String>(Arrays.asList("a", "b")))));
    }

    public void testReverseOrderNatural() {
        Comparator<String> c = Collections.reverseOrder();
        assertTrue("reverseOrder a vs b", c.compare("a", "b") > 0);
        assertEquals("reverseOrder equal", 0, c.compare("a", "a"));
    }

    public void testReverseOrderComparator() {
        Comparator<String> byLength = new Comparator<String>() {
            public int compare(String a, String b) {
                return a.length() - b.length();
            }
        };
        Comparator<String> reverse = Collections.reverseOrder(byLength);
        assertTrue("reverse comparator", reverse.compare("a", "bb") > 0);
    }

    public void testReverseOrderNull() {
        Comparator<String> c = Collections.reverseOrder((Comparator<String>) null);
        assertTrue("reverseOrder null", c.compare("a", "b") > 0);
    }

    public void testReverseOrderDoubleReverse() {
        Comparator<String> c = new Comparator<String>() {
            public int compare(String a, String b) {
                return a.compareTo(b);
            }
        };
        assertSame("double reverse", c, Collections.reverseOrder(Collections.reverseOrder(c)));
    }

    public void testShuffleRandomAccess() {
        List<String> list = new ArrayList<String>(Arrays.asList("a", "b", "c", "d"));
        Collections.shuffle(list, new Random(42));
        List<String> sorted = new ArrayList<String>(list);
        Collections.sort(sorted);
        assertEquals("shuffle permutation", Arrays.asList("a", "b", "c", "d"), sorted);
    }

    public void testShuffleLinkedList() {
        List<String> list = new LinkedList<String>(Arrays.asList("a", "b", "c", "d"));
        Collections.shuffle(list, new Random(42));
        List<String> sorted = new ArrayList<String>(list);
        Collections.sort(sorted);
        assertEquals("linked shuffle permutation", Arrays.asList("a", "b", "c", "d"), sorted);
    }

    public void testShuffleSingleton() {
        List<String> list = new ArrayList<String>(Arrays.asList("a"));
        Collections.shuffle(list, new Random(1));
        assertEquals("shuffle singleton", Arrays.asList("a"), list);
    }

    public void testShuffleEmpty() {
        List<String> list = new ArrayList<String>();
        Collections.shuffle(list, new Random(1));
        assertTrue("shuffle empty", list.isEmpty());
    }

    public void testShuffleUnmodifiable() {
        expectThrows("shuffle unmodifiable", UnsupportedOperationException.class,
                () -> Collections.shuffle(Collections.unmodifiableList(
                        new ArrayList<String>(Arrays.asList("a", "b"))), new Random(1)));
    }

    public void testSingletonSet() {
        Set<String> set = Collections.singleton("x");
        assertEquals("singleton size", 1, set.size());
        assertTrue("singleton contains", set.contains("x"));
        assertFalse("singleton not contains", set.contains("y"));
    }

    public void testSingletonSetIterator() {
        Iterator<String> it = Collections.singleton("x").iterator();
        assertTrue("singleton iterator has", it.hasNext());
        assertEquals("singleton iterator next", "x", it.next());
        assertFalse("singleton iterator end", it.hasNext());
        expectThrows("singleton iterator next end", NoSuchElementException.class, () -> it.next());
        expectThrows("singleton iterator remove", UnsupportedOperationException.class, () -> it.remove());
    }

    public void testSingletonList() {
        List<String> list = Collections.singletonList("x");
        assertEquals("singletonList size", 1, list.size());
        assertEquals("singletonList get", "x", list.get(0));
        expectThrows("singletonList get 1", IndexOutOfBoundsException.class, () -> list.get(1));
    }

    public void testSingletonMap() {
        Map<String, String> map = Collections.singletonMap("k", "v");
        assertEquals("singletonMap size", 1, map.size());
        assertEquals("singletonMap get", "v", map.get("k"));
        assertNull("singletonMap missing", map.get("x"));
        assertTrue("singletonMap key", map.containsKey("k"));
        assertTrue("singletonMap value", map.containsValue("v"));
    }

    public void testSingletonMapEntrySet() {
        Map.Entry<String, String> entry = Collections.singletonMap("k", "v")
                .entrySet().iterator().next();
        assertEquals("singletonMap entry key", "k", entry.getKey());
        assertEquals("singletonMap entry value", "v", entry.getValue());
        expectThrows("singletonMap entry setValue", UnsupportedOperationException.class,
                () -> entry.setValue("x"));
    }

    public void testSortNatural() {
        List<String> list = new ArrayList<String>(Arrays.asList("c", "a", "b"));
        Collections.sort(list);
        assertEquals("sort natural", Arrays.asList("a", "b", "c"), list);
    }

    public void testSortComparator() {
        List<String> list = new ArrayList<String>(Arrays.asList("bb", "a", "ccc"));
        Collections.sort(list, new Comparator<String>() {
            public int compare(String a, String b) {
                return a.length() - b.length();
            }
        });
        assertEquals("sort comparator", Arrays.asList("a", "bb", "ccc"), list);
    }

    public void testSortStable() {
        List<String> list = new ArrayList<String>(Arrays.asList("bb", "a", "cc", "d"));
        Collections.sort(list, new Comparator<String>() {
            public int compare(String a, String b) {
                return a.length() - b.length();
            }
        });
        assertEquals("sort stable", Arrays.asList("a", "d", "bb", "cc"), list);
    }

    public void testSortEmpty() {
        List<String> list = new ArrayList<String>();
        Collections.sort(list);
        assertTrue("sort empty", list.isEmpty());
    }

    public void testSortUnmodifiable() {
        expectThrows("sort unmodifiable", UnsupportedOperationException.class,
                () -> Collections.sort(Collections.unmodifiableList(
                        new ArrayList<String>(Arrays.asList("b", "a")))));
    }

    public void testSwap() {
        List<String> list = new ArrayList<String>(Arrays.asList("a", "b", "c"));
        Collections.swap(list, 0, 2);
        assertEquals("swap", Arrays.asList("c", "b", "a"), list);
    }

    public void testSwapSameIndex() {
        List<String> list = new ArrayList<String>(Arrays.asList("a", "b"));
        Collections.swap(list, 1, 1);
        assertEquals("swap same", Arrays.asList("a", "b"), list);
    }

    public void testSwapOutOfBounds() {
        List<String> list = new ArrayList<String>(Arrays.asList("a"));
        expectThrows("swap oob", IndexOutOfBoundsException.class, () -> Collections.swap(list, 0, 1));
    }

    public void testSwapNull() {
        expectThrows("swap null", NullPointerException.class, () -> Collections.swap(null, 0, 1));
    }

    public void testReplaceAllFound() {
        List<String> list = new ArrayList<String>(Arrays.asList("a", "b", "a"));
        assertTrue("replaceAll found", Collections.replaceAll(list, "a", "x"));
        assertEquals("replaceAll result", Arrays.asList("x", "b", "x"), list);
    }

    public void testReplaceAllAbsent() {
        List<String> list = new ArrayList<String>(Arrays.asList("a"));
        assertFalse("replaceAll absent", Collections.replaceAll(list, "z", "x"));
        assertEquals("replaceAll unchanged", Arrays.asList("a"), list);
    }

    public void testReplaceAllNull() {
        List<String> list = new ArrayList<String>();
        list.add(null);
        list.add("a");
        list.add(null);
        assertTrue("replaceAll null", Collections.replaceAll(list, null, "x"));
        assertEquals("replaceAll null result", Arrays.asList("x", "a", "x"), list);
    }

    public void testReplaceAllUnmodifiable() {
        expectThrows("replaceAll unmodifiable", UnsupportedOperationException.class,
                () -> Collections.replaceAll(Collections.unmodifiableList(
                        new ArrayList<String>(Arrays.asList("a"))), "a", "b"));
    }

    public void testRotatePositive() {
        List<String> list = new ArrayList<String>(Arrays.asList("a", "b", "c", "d", "e"));
        Collections.rotate(list, 2);
        assertEquals("rotate positive", Arrays.asList("d", "e", "a", "b", "c"), list);
    }

    public void testRotateNegative() {
        List<String> list = new ArrayList<String>(Arrays.asList("a", "b", "c", "d", "e"));
        Collections.rotate(list, -2);
        assertEquals("rotate negative", Arrays.asList("c", "d", "e", "a", "b"), list);
    }

    public void testRotateZero() {
        List<String> list = new ArrayList<String>(Arrays.asList("a", "b"));
        Collections.rotate(list, 0);
        assertEquals("rotate zero", Arrays.asList("a", "b"), list);
    }

    public void testRotateMultipleOfSize() {
        List<String> list = new ArrayList<String>(Arrays.asList("a", "b", "c"));
        Collections.rotate(list, 6);
        assertEquals("rotate multiple", Arrays.asList("a", "b", "c"), list);
    }

    public void testRotateEmpty() {
        List<String> list = new ArrayList<String>();
        Collections.rotate(list, 3);
        assertTrue("rotate empty", list.isEmpty());
    }

    public void testRotateLinkedList() {
        List<String> list = new LinkedList<String>(Arrays.asList("a", "b", "c", "d", "e"));
        Collections.rotate(list, 2);
        assertEquals("rotate linked", Arrays.asList("d", "e", "a", "b", "c"), list);
    }

    public void testRotateUnmodifiable() {
        expectThrows("rotate unmodifiable", UnsupportedOperationException.class,
                () -> Collections.rotate(Collections.unmodifiableList(
                        new ArrayList<String>(Arrays.asList("a", "b"))), 1));
    }

    public void testIndexOfSubListFound() {
        assertEquals("indexOfSubList", 1,
                Collections.indexOfSubList(Arrays.asList("a", "b", "c", "b", "c"),
                        Arrays.asList("b", "c")));
    }

    public void testIndexOfSubListNotFound() {
        assertEquals("indexOfSubList missing", -1,
                Collections.indexOfSubList(Arrays.asList("a", "b"), Arrays.asList("c")));
    }

    public void testIndexOfSubListEmpty() {
        assertEquals("indexOfSubList empty", 0,
                Collections.indexOfSubList(Arrays.asList("a"), Collections.<String>emptyList()));
    }

    public void testIndexOfSubListLarger() {
        assertEquals("indexOfSubList larger", -1,
                Collections.indexOfSubList(Arrays.asList("a"), Arrays.asList("a", "b")));
    }

    public void testIndexOfSubListNulls() {
        List<String> list = new ArrayList<String>();
        list.add(null);
        list.add("a");
        list.add(null);
        List<String> sub = new ArrayList<String>();
        sub.add(null);
        assertEquals("indexOfSubList nulls", 0, Collections.indexOfSubList(list, sub));
    }

    public void testLastIndexOfSubListFound() {
        assertEquals("lastIndexOfSubList", 3,
                Collections.lastIndexOfSubList(Arrays.asList("a", "b", "c", "b", "c"),
                        Arrays.asList("b", "c")));
    }

    public void testLastIndexOfSubListEmpty() {
        assertEquals("lastIndexOfSubList empty", 2,
                Collections.lastIndexOfSubList(Arrays.asList("a", "b"), Collections.<String>emptyList()));
    }

    public void testLastIndexOfSubListNotFound() {
        assertEquals("lastIndexOfSubList missing", -1,
                Collections.lastIndexOfSubList(Arrays.asList("a"), Arrays.asList("b")));
    }

    public void testLastIndexOfSubListNulls() {
        List<String> list = new ArrayList<String>();
        list.add(null);
        list.add("a");
        list.add(null);
        List<String> sub = new ArrayList<String>();
        sub.add(null);
        assertEquals("lastIndexOfSubList nulls", 2, Collections.lastIndexOfSubList(list, sub));
    }

    public void testListEnumeration() {
        ArrayList<String> result = Collections.list(
                Collections.enumeration(Arrays.asList("a", "b")));
        assertEquals("list enumeration", Arrays.asList("a", "b"), result);
    }

    public void testFrequency() {
        assertEquals("frequency", 2,
                Collections.frequency(Arrays.asList("a", "b", "a"), "a"));
    }

    public void testFrequencyNullElement() {
        List<String> list = new ArrayList<String>();
        list.add(null);
        list.add("a");
        list.add(null);
        assertEquals("frequency null", 2, Collections.frequency(list, null));
    }

    public void testFrequencyEmpty() {
        assertEquals("frequency empty", 0,
                Collections.frequency(Collections.<String>emptyList(), "a"));
    }

    public void testFrequencyNullCollection() {
        expectThrows("frequency null", NullPointerException.class,
                () -> Collections.frequency(null, "a"));
    }

    public void testAddAll() {
        List<String> list = new ArrayList<String>();
        assertTrue("addAll modified", Collections.addAll(list, "a", "b"));
        assertEquals("addAll result", Arrays.asList("a", "b"), list);
    }

    public void testAddAllEmptyVarargs() {
        List<String> list = new ArrayList<String>(Arrays.asList("a"));
        assertFalse("addAll empty", Collections.<String>addAll(list));
        assertEquals("addAll empty unchanged", Arrays.asList("a"), list);
    }

    public void testAddAllUnmodifiable() {
        expectThrows("addAll unmodifiable", UnsupportedOperationException.class,
                () -> Collections.addAll(Collections.unmodifiableList(
                        new ArrayList<String>()), "a"));
    }

    public void testDisjointTrue() {
        assertTrue("disjoint true",
                Collections.disjoint(Arrays.asList("a", "b"), Arrays.asList("c", "d")));
    }

    public void testDisjointFalse() {
        assertFalse("disjoint false",
                Collections.disjoint(Arrays.asList("a", "b"), Arrays.asList("b", "c")));
    }

    public void testDisjointEmpty() {
        assertTrue("disjoint empty",
                Collections.disjoint(Collections.<String>emptyList(), Arrays.asList("a")));
    }

    public void testDisjointNull() {
        expectThrows("disjoint null", NullPointerException.class,
                () -> Collections.disjoint(null, Arrays.asList("a")));
    }

    public void testNewSetFromMap() {
        Map<String, Boolean> map = new HashMap<String, Boolean>();
        Set<String> set = Collections.newSetFromMap(map);
        assertTrue("newSetFromMap add", set.add("a"));
        assertTrue("newSetFromMap map updated", map.containsKey("a"));
        assertFalse("newSetFromMap duplicate", set.add("a"));
        assertTrue("newSetFromMap remove", set.remove("a"));
        assertFalse("newSetFromMap map removed", map.containsKey("a"));
    }

    public void testNewSetFromMapNonEmpty() {
        Map<String, Boolean> map = new HashMap<String, Boolean>();
        map.put("a", Boolean.TRUE);
        expectThrows("newSetFromMap non-empty", IllegalArgumentException.class,
                () -> Collections.newSetFromMap(map));
    }

    public void testAsLifoQueue() {
        Deque<String> deque = new ArrayDeque<String>();
        Queue<String> queue = Collections.asLifoQueue(deque);
        queue.offer("a");
        queue.offer("b");
        assertEquals("asLifoQueue poll", "b", queue.poll());
        assertEquals("asLifoQueue poll 2", "a", queue.poll());
        assertNull("asLifoQueue empty poll", queue.poll());
    }
}
