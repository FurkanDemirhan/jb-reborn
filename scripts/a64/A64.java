// Type-aware handle analysis of Java sources with javac's tree API (JDK 9+).
// Seeds = native positions/fields that jni.py found holding pointers; "handle" spreads over int assignments,
// arguments, returns, comparisons and overrides. Where it meets something that cannot become long = a sink.
// usage: java -cp <dir> A64 --spec spec.tsv --files list.txt --classpath cp --boot boot.jar --out result.json [--rewrite]
//        java -cp <dir> A64 --natives --files list.txt ...   (dump "class TAB name TAB signature" of native methods)
import com.sun.source.tree.*;
import com.sun.source.util.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import javax.lang.model.element.*;
import javax.lang.model.type.*;
import javax.lang.model.util.*;
import javax.tools.*;

public class A64 {
    static Trees trees;
    static Elements elements;
    static Types types;

    static final class Node {
        TreePath decl;               // null = not in the analysed sources
        final Set<Node> out = new LinkedHashSet<>(), in = new LinkedHashSet<>();   // value flow
        String pinned;               // reason it cannot change type
        boolean handle, consumer, producer;
        Element el;
        Node via;                    // who made it a handle
    }

    static final Map<Element, Node> nodes = new LinkedHashMap<>();
    static final List<String[]> sinks = new ArrayList<>();            // category, file, line, text
    static final List<Object[]> pinnedEdges = new ArrayList<>();      // Node, category, TreePath (expr)
    static final List<Object[]> uses = new ArrayList<>();             // Node, category, TreePath

    static final Map<Element, TreePath> decls = new HashMap<>();

    static Node node(Element e) {
        return nodes.computeIfAbsent(e, k -> {
            Node n = new Node();
            n.el = k;
            n.decl = decls.get(k);        // trees.getPath() walks the class for every call
            if (n.decl == null) n.pinned = "outside sources";
            if (k instanceof VariableElement && ((VariableElement) k).getConstantValue() != null) n.pinned = "constant";
            return n;
        });
    }

    static boolean isInt(TypeMirror t) {
        return t != null && t.getKind() == TypeKind.INT;
    }

    public static void main(String[] args) throws Exception {
        Map<String, String> opt = new HashMap<>();
        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("--rewrite") || args[i].equals("--natives")) opt.put(args[i], "");
            else opt.put(args[i], args[++i]);
        }
        JavaCompiler c = ToolProvider.getSystemJavaCompiler();
        StandardJavaFileManager fm = c.getStandardFileManager(null, null, StandardCharsets.UTF_8);
        List<String> names = Files.readAllLines(Paths.get(opt.get("--files")));
        names.removeIf(String::isEmpty);
        List<String> o = new ArrayList<>(Arrays.asList("-source", "8", "-target", "8", "-nowarn", "-proc:none",
                "-encoding", "UTF-8", "-Xmaxerrs", "100000", "-XDshould-stop.at=FLOW", "-implicit:none",
                "-bootclasspath", opt.get("--boot"), "-classpath", opt.getOrDefault("--classpath", "")));
        int[] errors = {0};
        JavacTask task = (JavacTask) c.getTask(null, fm, d -> {
            if (d.getKind() == Diagnostic.Kind.ERROR && errors[0]++ < 15) System.err.println(d);
        }, o, null, fm.getJavaFileObjectsFromStrings(names));
        trees = Trees.instance(task);
        elements = task.getElements();
        types = task.getTypes();
        List<CompilationUnitTree> units = new ArrayList<>();
        task.parse().forEach(units::add);
        task.analyze();
        System.err.println("javac: " + units.size() + " files, " + errors[0] + " errors");

        // native declarations: class -> "name TAB sig" -> method
        Map<String, Map<String, ExecutableElement>> natives = new TreeMap<>();
        for (CompilationUnitTree u : units)
            new TreePathScanner<Void, Void>() {
                @Override public Void visitMethod(MethodTree t, Void v) {
                    Element e = trees.getElement(getCurrentPath());
                    if (e instanceof ExecutableElement && e.getModifiers().contains(Modifier.NATIVE)) {
                        ExecutableElement m = (ExecutableElement) e;
                        String cls = elements.getBinaryName((TypeElement) m.getEnclosingElement()).toString().replace('.', '/');
                        natives.computeIfAbsent(cls, k -> new LinkedHashMap<>()).put(m.getSimpleName() + "\t" + sig(m), m);
                    }
                    return super.visitMethod(t, v);
                }
            }.scan(u, null);
        if (opt.containsKey("--natives")) {
            try (PrintWriter w = new PrintWriter(opt.get("--out"), "UTF-8")) {
                natives.forEach((k, m) -> m.keySet().forEach(s -> w.println(k + "\t" + s)));
            }
            return;
        }

        for (CompilationUnitTree u : units)
            new TreePathScanner<Void, Void>() {
                void declare() {
                    Element e = trees.getElement(getCurrentPath());
                    if (e != null) decls.put(e, getCurrentPath());
                }
                @Override public Void visitMethod(MethodTree t, Void v) { declare(); return super.visitMethod(t, v); }
                @Override public Void visitVariable(VariableTree t, Void v) { declare(); return super.visitVariable(t, v); }
            }.scan(u, null);

        List<String[]> spec = new ArrayList<>();
        for (String l : Files.readAllLines(Paths.get(opt.get("--spec")))) spec.add(l.split("\t", -1));

        // a table belongs to the class(es) declaring most of its (name, signature) pairs
        Map<String, List<String[]>> tables = new LinkedHashMap<>();
        for (String[] s : spec)
            if (s[0].equals("M")) tables.computeIfAbsent(s[1], k -> new ArrayList<>()).add(s);
        List<String> unmatched = new ArrayList<>(), classes = new ArrayList<>();
        int methods = 0, positions = 0;
        for (Map.Entry<String, List<String[]>> t : tables.entrySet()) {
            int best = 0;
            List<String> owners = new ArrayList<>();
            for (Map.Entry<String, Map<String, ExecutableElement>> k : natives.entrySet()) {
                int n = 0;
                for (String[] s : t.getValue())
                    if (k.getValue().containsKey(s[2] + "\t" + s[3])) n++;
                if (n > best) { best = n; owners.clear(); }
                if (n == best && n > 0) owners.add(k.getKey());
            }
            String hint = t.getValue().get(0)[5];              // the class the C++ registers the table for, if it says so
            if (natives.containsKey(hint)) owners = Collections.singletonList(hint);
            if (owners.isEmpty()) unmatched.add(t.getKey());
            for (String cls : owners) {
                classes.add(t.getKey() + "\t" + cls);
                for (String[] s : t.getValue()) {
                    ExecutableElement m = natives.get(cls).get(s[2] + "\t" + s[3]);
                    if (m == null || s[4].isEmpty()) continue;
                    methods++;
                    for (String p : s[4].split(",")) {
                        Node n = node(p.equals("R") ? m : m.getParameters().get(Integer.parseInt(p)));
                        if (p.equals("R")) n.producer = true; else n.consumer = true;
                        positions++;
                    }
                }
            }
        }
        for (String[] s : spec)            // F TAB file TAB field TAB class
            if (s[0].equals("F")) {
                List<String> cands = new ArrayList<>();
                if (!s[3].isEmpty()) cands.add(s[3]);
                for (String tc : classes)
                    if (tc.startsWith(s[1] + ":")) cands.add(tc.split("\t")[1]);
                for (String cls : cands) {
                    TypeElement te = elements.getTypeElement(cls.replace('/', '.').replace('$', '.'));
                    if (te == null) continue;
                    boolean found = false;
                    for (Element f : ElementFilter.fieldsIn(te.getEnclosedElements()))
                        if (f.getSimpleName().contentEquals(s[2]) && isInt(f.asType())) { node(f).consumer = node(f).producer = true; found = true; }
                    if (found) break;
                }
            }

        for (CompilationUnitTree u : units) new Edges().scan(u, null);

        // spread: backwards from what consumes a pointer, then forwards from that and from what produces one (never
        // backwards again, or generic helpers would drag every int in); a field found either way is a pointer in both directions, so repeat.
        for (boolean more = true; more; ) {
            spread(true);
            spread(false);
            more = false;
            for (Node n : new ArrayList<>(nodes.values()))
                if (n.handle && n.el.getKind() == ElementKind.FIELD && !(n.consumer && n.producer)) n.consumer = n.producer = more = true;
        }

        for (Object[] x : pinnedEdges)
            if (((Node) x[0]).handle && !x[1].equals("constant")) sink((String) x[1], (TreePath) x[2]);
        for (Object[] x : uses)
            if (((Node) x[0]).handle) sink((String) x[1], (TreePath) x[2]);

        write(opt.get("--out"), methods, positions, unmatched, classes);
        if (opt.containsKey("--rewrite")) rewrite();
    }

    static void spread(boolean backwards) {
        Set<Node> seen = new HashSet<>();
        Deque<Node> q = new ArrayDeque<>();
        for (Node n : nodes.values())
            if ((backwards ? n.consumer : n.producer || n.handle) && n.pinned == null) { n.handle = true; seen.add(n); q.add(n); }
        while (!q.isEmpty()) {                 // breadth first, so "via" gives the shortest reason
            Node from = q.poll();
            for (Node m : backwards ? from.in : from.out)
                if (m.pinned == null && seen.add(m)) {
                    if (!m.handle) m.via = from;
                    m.handle = true;
                    q.add(m);
                }
        }
    }

    static String sig(ExecutableElement m) {
        StringBuilder b = new StringBuilder("(");
        for (VariableElement p : m.getParameters()) b.append(desc(p.asType()));
        return b.append(')').append(desc(m.getReturnType())).toString();
    }

    static String desc(TypeMirror t) {
        switch (t.getKind()) {
            case BOOLEAN: return "Z";
            case BYTE: return "B";
            case CHAR: return "C";
            case SHORT: return "S";
            case INT: return "I";
            case LONG: return "J";
            case FLOAT: return "F";
            case DOUBLE: return "D";
            case VOID: return "V";
            case ARRAY: return "[" + desc(((ArrayType) t).getComponentType());
            default:
                Element e = types.asElement(types.erasure(t));
                return e instanceof TypeElement ? "L" + elements.getBinaryName((TypeElement) e).toString().replace('.', '/') + ";" : "L?;";
        }
    }

    static int line(TreePath p) {
        long pos = trees.getSourcePositions().getStartPosition(p.getCompilationUnit(), p.getLeaf());
        return pos < 0 ? 0 : (int) p.getCompilationUnit().getLineMap().getLineNumber(pos);
    }

    static String file(TreePath p) {
        String s = p.getCompilationUnit().getSourceFile().toUri().getPath();
        return s;
    }

    static void sink(String cat, TreePath p) {
        String t = p.getLeaf().toString().replace('\n', ' ');
        sinks.add(new String[] {cat, file(p), String.valueOf(line(p)), t.length() > 100 ? t.substring(0, 100) : t});
    }

    /** generic int carriers: a handle passed through them must be handled by hand */
    static String carrier(ExecutableElement m) {
        if (m.getModifiers().contains(Modifier.NATIVE)) return null;
        String owner = m.getEnclosingElement().toString(), name = m.getSimpleName().toString();
        if (owner.startsWith("java.") || owner.startsWith("javax."))
            return owner.startsWith("java.util") ? "collection" : "library call";
        if (owner.equals("android.os.Parcel") && name.matches("(write|read).*")) return "parcel";
        if (owner.startsWith("android.util.Sparse") || owner.startsWith("android.util.LongSparse")) return "collection";
        if (owner.equals("android.os.Message") || owner.equals("android.os.Handler")) return "message";
        if (owner.matches("android\\.(os\\.Bundle|content\\.Intent)") && name.matches("(put|get).*")) return "parcel";
        if (owner.matches("android\\.(util\\.(Slog|Log|EventLog|TypedValue)|graphics\\.Color|view\\.View\\.MeasureSpec)")) return "library call";
        return null;
    }

    static final class Edges extends TreePathScanner<Void, Void> {
        /** int variables / method results this expression may evaluate to; carriers become pinned pseudo-nodes */
        List<Node> exprNodes(TreePath p) {
            List<Node> out = new ArrayList<>();
            Tree t = p.getLeaf();
            switch (t.getKind()) {
                case PARENTHESIZED:
                    return exprNodes(new TreePath(p, ((ParenthesizedTree) t).getExpression()));
                case TYPE_CAST:
                    List<Node> in = exprNodes(new TreePath(p, ((TypeCastTree) t).getExpression()));
                    for (Node n : in) uses.add(new Object[] {n, "explicit cast", p});
                    return out;
                case CONDITIONAL_EXPRESSION:
                    ConditionalExpressionTree c = (ConditionalExpressionTree) t;
                    out.addAll(exprNodes(new TreePath(p, c.getTrueExpression())));
                    out.addAll(exprNodes(new TreePath(p, c.getFalseExpression())));
                    return out;
                case ASSIGNMENT:
                    return exprNodes(new TreePath(p, ((AssignmentTree) t).getVariable()));
                case IDENTIFIER:
                case MEMBER_SELECT: {
                    Element e = trees.getElement(p);
                    if (e instanceof VariableElement && isInt(e.asType())) {
                        Node n = node(e);
                        if (e.getEnclosingElement().toString().equals("android.os.Message")) n.pinned = "message";
                        out.add(n);
                    }
                    return out;
                }
                case METHOD_INVOCATION: {
                    Element e = trees.getElement(p);
                    if (e instanceof ExecutableElement && isInt(((ExecutableElement) e).getReturnType())) {
                        Node n = node(e);
                        String k = carrier((ExecutableElement) e);
                        if (k != null) n.pinned = k;
                        out.add(n);
                    }
                    return out;
                }
                default:
                    return out;
            }
        }

        /** every value of from may end up in to */
        void link(List<Node> to, List<Node> from, TreePath where) {
            for (Node x : to)
                for (Node y : from) {
                    if (x == y) continue;
                    y.out.add(x);
                    x.in.add(y);
                    if (x.pinned != null) pinnedEdges.add(new Object[] {y, x.pinned, where});
                    if (y.pinned != null) pinnedEdges.add(new Object[] {x, y.pinned, where});
                }
        }

        void both(List<Node> a, List<Node> b, TreePath where) {
            link(a, b, where);
            link(b, a, where);
        }

        void flow(TypeMirror to, List<Node> target, TreePath expr) {
            List<Node> from = exprNodes(expr);
            if (to == null || isInt(to)) { link(target, from, expr); return; }
            if (to.getKind() == TypeKind.DECLARED)     // boxed / Object: needs a hand-written change
                for (Node n : from) uses.add(new Object[] {n, "boxed into object", expr});
        }

        TreePath sub(Tree t) { return new TreePath(getCurrentPath(), t); }

        @Override public Void visitVariable(VariableTree t, Void v) {
            Element e = trees.getElement(getCurrentPath());
            if (e != null && t.getInitializer() != null)
                flow(e.asType(), isInt(e.asType()) ? Collections.singletonList(node(e)) : Collections.emptyList(), sub(t.getInitializer()));
            return super.visitVariable(t, v);
        }

        @Override public Void visitAssignment(AssignmentTree t, Void v) {
            TreePath l = sub(t.getVariable()), r = sub(t.getExpression());
            if (t.getVariable().getKind() == Tree.Kind.ARRAY_ACCESS)
                for (Node n : exprNodes(r)) uses.add(new Object[] {n, "array", getCurrentPath()});
            else flow(trees.getTypeMirror(l), exprNodes(l), r);
            return super.visitAssignment(t, v);
        }

        @Override public Void visitNewArray(NewArrayTree t, Void v) {
            if (t.getInitializers() != null)
                for (Tree x : t.getInitializers())
                    for (Node n : exprNodes(sub(x))) uses.add(new Object[] {n, "array", getCurrentPath()});
            return super.visitNewArray(t, v);
        }

        void args(Element e, List<? extends ExpressionTree> actual) {
            if (!(e instanceof ExecutableElement)) return;
            ExecutableElement m = (ExecutableElement) e;
            List<? extends VariableElement> ps = m.getParameters();
            String k = carrier(m);
            for (int i = 0; i < actual.size(); i++) {
                TreePath a = sub(actual.get(i));
                VariableElement p = ps.isEmpty() ? null : ps.get(Math.min(i, ps.size() - 1));
                if (p == null) continue;
                Node target = isInt(p.asType()) ? node(p) : null;
                if (target != null && k != null) target.pinned = k;
                flow(p.asType(), target == null ? Collections.emptyList() : Collections.singletonList(target), a);
            }
        }

        @Override public Void visitMethodInvocation(MethodInvocationTree t, Void v) {
            args(trees.getElement(getCurrentPath()), t.getArguments());
            return super.visitMethodInvocation(t, v);
        }

        @Override public Void visitNewClass(NewClassTree t, Void v) {
            args(trees.getElement(getCurrentPath()), t.getArguments());
            return super.visitNewClass(t, v);
        }

        @Override public Void visitReturn(ReturnTree t, Void v) {
            if (t.getExpression() != null)
                for (TreePath p = getCurrentPath(); p != null; p = p.getParentPath()) {
                    if (p.getLeaf().getKind() == Tree.Kind.LAMBDA_EXPRESSION) break;
                    if (p.getLeaf().getKind() == Tree.Kind.METHOD) {
                        Element m = trees.getElement(p);
                        if (m instanceof ExecutableElement) {
                            TypeMirror r = ((ExecutableElement) m).getReturnType();
                            flow(r, isInt(r) ? Collections.singletonList(node(m)) : Collections.emptyList(), sub(t.getExpression()));
                        }
                        break;
                    }
                }
            return super.visitReturn(t, v);
        }

        @Override public Void visitBinary(BinaryTree t, Void v) {
            TreePath l = sub(t.getLeftOperand()), r = sub(t.getRightOperand());
            List<Node> a = exprNodes(l), b = exprNodes(r);
            Object zero = t.getRightOperand() instanceof LiteralTree ? ((LiteralTree) t.getRightOperand()).getValue() : null;
            boolean z = Integer.valueOf(0).equals(zero) || Integer.valueOf(-1).equals(zero);
            switch (t.getKind()) {
                case EQUAL_TO:
                case NOT_EQUAL_TO:
                    // no link: comparing two ints says nothing about their being the same kind
                    if (z) for (Node n : a) uses.add(new Object[] {n, "zero test (== !=), safe", getCurrentPath()});
                    break;
                case GREATER_THAN:
                case GREATER_THAN_EQUAL:
                case LESS_THAN:
                case LESS_THAN_EQUAL:
                    for (Node n : a) uses.add(new Object[] {n, "sign test (> <)", getCurrentPath()});
                    for (Node n : b) uses.add(new Object[] {n, "sign test (> <)", getCurrentPath()});
                    break;
                default:
                    if (isInt(trees.getTypeMirror(getCurrentPath()))) {
                        for (Node n : a) uses.add(new Object[] {n, "arithmetic", getCurrentPath()});
                        for (Node n : b) uses.add(new Object[] {n, "arithmetic", getCurrentPath()});
                    }
            }
            return super.visitBinary(t, v);
        }

        @Override public Void visitMethod(MethodTree t, Void v) {
            Element e = trees.getElement(getCurrentPath());
            if (e instanceof ExecutableElement) {
                ExecutableElement m = (ExecutableElement) e;
                TypeElement cls = (TypeElement) m.getEnclosingElement();
                Deque<TypeMirror> sup = new ArrayDeque<>(types.directSupertypes(cls.asType()));
                Set<Element> seen = new HashSet<>();
                while (!sup.isEmpty()) {
                    TypeMirror s = sup.pop();
                    Element se = types.asElement(s);
                    if (se == null || !seen.add(se)) continue;
                    sup.addAll(types.directSupertypes(s));
                    for (ExecutableElement o : ElementFilter.methodsIn(se.getEnclosedElements())) {
                        if (!o.getSimpleName().equals(m.getSimpleName()) || !elements.overrides(m, o, cls)) continue;
                        if (node(o).decl == null || se.toString().startsWith("java.")) node(m).pinned = "override of library method";   // e.g. hashCode()
                        if (isInt(m.getReturnType())) both(one(m), one(o), getCurrentPath());
                        for (int i = 0; i < m.getParameters().size(); i++)
                            if (isInt(m.getParameters().get(i).asType()))
                                both(one(m.getParameters().get(i)), one(o.getParameters().get(i)), getCurrentPath());
                    }
                }
            }
            return super.visitMethod(t, v);
        }

        List<Node> one(Element e) {
            Node n = node(e);
            Element owner = e.getKind() == ElementKind.METHOD ? e.getEnclosingElement() : e.getEnclosingElement().getEnclosingElement();
            if (n.decl == null || owner.toString().startsWith("java.")) n.pinned = "override of library method";
            return Collections.singletonList(n);
        }
    }

    /** the declared type tree of a node, or null */
    static Tree typeTree(Node n) {
        Tree d = n.decl.getLeaf();
        return d instanceof VariableTree ? ((VariableTree) d).getType() : d instanceof MethodTree ? ((MethodTree) d).getReturnType() : null;
    }

    static String where(Node n) {
        return n == null ? "seed" : n.el.getEnclosingElement() + "." + n.el.getSimpleName();
    }

    static void write(String out, int methods, int positions, List<String> unmatched, List<String> classes) throws IOException {
        try (PrintWriter w = new PrintWriter(out, "UTF-8")) {
            w.println("S\tnative methods with pointer\t" + methods);
            w.println("S\tpointer positions\t" + positions);
            for (String s : classes) w.println("C\t" + s);
            for (String s : unmatched) w.println("U\t" + s);
            for (Node n : nodes.values()) {
                if (!n.handle) continue;
                Element e = n.el;
                String kind = e.getKind() == ElementKind.FIELD ? "field"
                        : e.getKind() == ElementKind.PARAMETER ? (e.getEnclosingElement().getModifiers().contains(Modifier.NATIVE) ? "native param" : "param")
                        : e.getKind() == ElementKind.LOCAL_VARIABLE ? "local"
                        : e.getKind() == ElementKind.METHOD ? (e.getModifiers().contains(Modifier.NATIVE) ? "native return" : "return") : e.getKind().toString();
                w.println("D\t" + kind + "\t" + file(n.decl) + "\t" + line(n.decl) + "\t" + e.getSimpleName() + "\t" + where(n.via));
            }
            for (String[] s : sinks) w.println("K\t" + String.join("\t", s));
        }
    }

    /** int -> long at every handle declaration; (int) cast where a handle must leave through a pinned return */
    static void rewrite() throws IOException {
        Map<String, TreeMap<Long, String[]>> edits = new TreeMap<>();    // file -> offset -> {old, new}
        for (Node n : nodes.values()) {
            if (!n.handle) continue;
            Tree t = typeTree(n);
            if (t == null) continue;
            CompilationUnitTree u = n.decl.getCompilationUnit();
            long a = trees.getSourcePositions().getStartPosition(u, t), b = trees.getSourcePositions().getEndPosition(u, t);
            if (a < 0 || b - a != 3) continue;       // generated member or int[] / int... : reported, not rewritten
            edits.computeIfAbsent(file(n.decl), k -> new TreeMap<>()).put(a, new String[] {"int", "long"});
        }
        for (Object[] x : pinnedEdges) {
            TreePath p = (TreePath) x[2];
            if (!((Node) x[0]).handle || !x[1].equals("override of library method") && !x[1].equals("outside sources")) continue;
            if (p.getParentPath().getLeaf().getKind() != Tree.Kind.RETURN) continue;
            long a = trees.getSourcePositions().getStartPosition(p.getCompilationUnit(), p.getLeaf());
            edits.computeIfAbsent(file(p), k -> new TreeMap<>()).put(a, new String[] {"", "(int) "});
        }
        int count = 0;
        for (Map.Entry<String, TreeMap<Long, String[]>> f : edits.entrySet()) {
            if (f.getKey().contains("/out/target/")) {        // generated (aidl, R): change the generator's input
                System.err.println("generated file needs handles, not rewritten: " + f.getKey());
                continue;
            }
            Path path = Paths.get(f.getKey());
            StringBuilder s = new StringBuilder(new String(Files.readAllBytes(path), StandardCharsets.UTF_8));
            for (Map.Entry<Long, String[]> e : f.getValue().descendingMap().entrySet()) {
                int at = e.getKey().intValue();
                String old = e.getValue()[0];
                if (!s.substring(at, at + old.length()).equals(old)) throw new IllegalStateException(path + " @" + at);
                s.replace(at, at + old.length(), e.getValue()[1]);
                count++;
            }
            Files.write(path, s.toString().getBytes(StandardCharsets.UTF_8));
        }
        System.err.println("rewrote " + count + " places in " + edits.size() + " files");
    }
}
