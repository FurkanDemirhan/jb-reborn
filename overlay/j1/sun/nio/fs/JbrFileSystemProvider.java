/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package sun.nio.fs;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.*;
import java.nio.file.attribute.*;
import java.nio.file.spi.FileSystemProvider;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * jbr [J1c]: the default ("file") FileSystemProvider of java.nio.file on Dalvik 4.2, written over java.io.File and
 * RandomAccessFile (the OpenJDK provider needs libopenjdk JNI). Covers what apps and AndroidX use: paths, streams, byte
 * channels, create/delete/copy/move (rename = atomic on one filesystem), directory streams, basic attributes, temp files.
 * Not supported: POSIX/ACL attribute views beyond "basic", watch services, file stores.
 */
public final class JbrFileSystemProvider extends FileSystemProvider {
    final JbrFileSystem fs = new JbrFileSystem(this);

    @Override public String getScheme() { return "file"; }
    @Override public FileSystem newFileSystem(URI uri, Map<String, ?> env) { throw new FileSystemAlreadyExistsException(); }
    @Override public FileSystem getFileSystem(URI uri) { return fs; }
    @Override public Path getPath(URI uri) {
        if (!"file".equalsIgnoreCase(uri.getScheme())) throw new IllegalArgumentException("URI scheme is not \"file\"");
        return fs.getPath(new File(uri).getPath());
    }

    static File file(Path p) {
        if (!(p instanceof JbrPath)) throw new ProviderMismatchException();
        return new File(p.toString());
    }

    @Override
    public SeekableByteChannel newByteChannel(Path path, Set<? extends OpenOption> options, FileAttribute<?>... attrs) throws IOException {
        File f = file(path);
        boolean write = options.contains(StandardOpenOption.WRITE) || options.contains(StandardOpenOption.APPEND);
        boolean create = options.contains(StandardOpenOption.CREATE) || options.contains(StandardOpenOption.CREATE_NEW);
        if (options.contains(StandardOpenOption.CREATE_NEW) && f.exists()) throw new FileAlreadyExistsException(path.toString());
        if (!f.exists() && !(write && create)) throw new NoSuchFileException(path.toString());
        if (f.isDirectory() && write) throw new FileSystemException(path.toString(), null, "Is a directory");
        RandomAccessFile raf = new RandomAccessFile(f, write ? "rw" : "r");
        if (options.contains(StandardOpenOption.TRUNCATE_EXISTING) && write) raf.setLength(0);
        final FileChannel ch = raf.getChannel();
        if (options.contains(StandardOpenOption.APPEND)) ch.position(ch.size());
        final boolean append = options.contains(StandardOpenOption.APPEND);
        final boolean deleteOnClose = options.contains(StandardOpenOption.DELETE_ON_CLOSE);
        final File target = f;
        return new SeekableByteChannel() {
            public int read(ByteBuffer dst) throws IOException { return ch.read(dst); }
            public int write(ByteBuffer src) throws IOException { if (append) ch.position(ch.size()); return ch.write(src); }
            public long position() throws IOException { return ch.position(); }
            public SeekableByteChannel position(long p) throws IOException { ch.position(p); return this; }
            public long size() throws IOException { return ch.size(); }
            public SeekableByteChannel truncate(long size) throws IOException { ch.truncate(size); return this; }
            public boolean isOpen() { return ch.isOpen(); }
            public void close() throws IOException { ch.close(); if (deleteOnClose) target.delete(); }
        };
    }

    // jbr [AC221]: core.jar's AsynchronousFileChannel.open is the real (thread pool) implementation
    @Override
    public java.nio.channels.AsynchronousFileChannel newAsynchronousFileChannel(Path path, Set<? extends OpenOption> options,
            java.util.concurrent.ExecutorService executor, FileAttribute<?>... attrs) throws IOException {
        file(path);
        return java.nio.channels.AsynchronousFileChannel.open(path, options, executor, attrs);
    }

    // jbr [AC196]: FileChannel.open(Path, Set, attrs) is already real in core.jar
    @Override
    public FileChannel newFileChannel(Path path, Set<? extends OpenOption> options, FileAttribute<?>... attrs) throws IOException {
        file(path);
        return FileChannel.open(path, options, attrs);
    }

    // jbr [AC196]: links through libcore.io.Os, by reflection (libcore.* is not visible to the J1 compile)
    @Override
    public void createSymbolicLink(Path link, Path target, FileAttribute<?>... attrs) throws IOException {
        file(link);
        file(target);
        if (attrs.length > 0) throw new UnsupportedOperationException("Initial file attributes not supported when creating symbolic link");
        os("symlink", link, target, target.toString(), link.toString());
    }

    @Override
    public void createLink(Path link, Path existing) throws IOException {
        file(link);
        file(existing);
        os("link", link, existing, existing.toString(), link.toString());
    }

    @Override
    public Path readSymbolicLink(Path link) throws IOException {
        file(link);
        return new JbrPath(fs, (String) os("readlink", link, null, link.toString()));
    }

    private static Object os(String name, Path first, Path other, String... args) throws IOException {
        try {
            Object os = Class.forName("libcore.io.Libcore").getField("os").get(null);
            Class<?>[] types = new Class<?>[args.length];
            Arrays.fill(types, String.class);
            return Class.forName("libcore.io.Os").getMethod(name, types).invoke(os, (Object[]) args);
        } catch (java.lang.reflect.InvocationTargetException e) {
            throw linkError(e.getCause(), first.toString(), other == null ? null : other.toString());
        } catch (ReflectiveOperationException e) {
            throw new UnsupportedOperationException(e);
        }
    }

    private static IOException linkError(Throwable cause, String file, String other) {
        int errno = 0;
        try {
            errno = cause.getClass().getField("errno").getInt(cause);   // android.system.ErrnoException
        } catch (ReflectiveOperationException ignored) {
        }
        switch (errno) {   // Linux numbers
            case 1: case 13: return new AccessDeniedException(file, other, cause.getMessage());
            case 2: return new NoSuchFileException(file, other, cause.getMessage());
            case 17: return new FileAlreadyExistsException(file, other, cause.getMessage());
            case 22: if (other == null) return new NotLinkException(file, null, cause.getMessage());
        }
        return new FileSystemException(file, other, cause.getMessage());
    }

    @Override
    public InputStream newInputStream(Path path, OpenOption... options) throws IOException {
        File f = file(path);
        if (!f.exists()) throw new NoSuchFileException(path.toString());
        if (f.isDirectory()) throw new FileSystemException(path.toString(), null, "Is a directory");
        return new FileInputStream(f);
    }

    @Override
    public OutputStream newOutputStream(Path path, OpenOption... options) throws IOException {
        File f = file(path);
        List<OpenOption> o = Arrays.asList(options);
        if (o.contains(StandardOpenOption.CREATE_NEW) && f.exists()) throw new FileAlreadyExistsException(path.toString());
        boolean create = o.isEmpty() || o.contains(StandardOpenOption.CREATE) || o.contains(StandardOpenOption.CREATE_NEW);
        if (!f.exists() && !create) throw new NoSuchFileException(path.toString());
        File parent = f.getAbsoluteFile().getParentFile();
        if (parent != null && !parent.isDirectory()) throw new NoSuchFileException(path.toString());
        return new FileOutputStream(f, o.contains(StandardOpenOption.APPEND));
    }

    @Override
    public DirectoryStream<Path> newDirectoryStream(final Path dir, final DirectoryStream.Filter<? super Path> filter) throws IOException {
        File d = file(dir);
        if (!d.exists()) throw new NoSuchFileException(dir.toString());
        if (!d.isDirectory()) throw new NotDirectoryException(dir.toString());
        String[] names = d.list();
        final List<Path> entries = new ArrayList<Path>();
        if (names != null) {
            for (String n : names) {
                Path p = dir.resolve(n);
                if (filter == null || filter.accept(p)) entries.add(p);
            }
        }
        return new DirectoryStream<Path>() {
            private boolean used;
            public Iterator<Path> iterator() {
                if (used) throw new IllegalStateException("Iterator already obtained");
                used = true; return entries.iterator();
            }
            public void close() { }
        };
    }

    @Override
    public void createDirectory(Path dir, FileAttribute<?>... attrs) throws IOException {
        File d = file(dir);
        if (d.exists()) throw new FileAlreadyExistsException(dir.toString());
        File parent = d.getAbsoluteFile().getParentFile();
        if (parent != null && !parent.isDirectory()) throw new NoSuchFileException(dir.toString());
        if (!d.mkdir()) throw new FileSystemException(dir.toString(), null, "mkdir failed");
    }

    @Override
    public void delete(Path path) throws IOException {
        File f = file(path);
        if (!f.exists() && !isBrokenLink(f)) throw new NoSuchFileException(path.toString());
        if (f.isDirectory() && !isLink(f)) { String[] l = f.list(); if (l != null && l.length > 0) throw new DirectoryNotEmptyException(path.toString()); }
        if (!f.delete()) throw new FileSystemException(path.toString(), null, "delete failed");
    }

    // jbr [AC196]: delete() removes a link itself, not the directory behind it
    private static boolean isLink(File f) throws IOException {
        File parent = f.getAbsoluteFile().getParentFile();
        if (parent == null) return false;
        File c = new File(parent.getCanonicalFile(), f.getName());
        return !c.getCanonicalPath().equals(c.getAbsolutePath());
    }

    private static boolean isBrokenLink(File f) {
        try { return !f.exists() && f.getParentFile() != null && Arrays.asList(f.getAbsoluteFile().getParentFile().list()).contains(f.getName()); }
        catch (RuntimeException e) { return false; }
    }

    @Override
    public void copy(Path source, Path target, CopyOption... options) throws IOException {
        File s = file(source), t = file(target);
        List<CopyOption> o = Arrays.asList(options);
        if (!s.exists()) throw new NoSuchFileException(source.toString());
        if (t.exists()) {
            if (isSameFile(source, target)) return;
            if (!o.contains(StandardCopyOption.REPLACE_EXISTING)) throw new FileAlreadyExistsException(target.toString());
            delete(target);
        }
        if (s.isDirectory()) { if (!t.mkdir()) throw new FileSystemException(target.toString(), null, "mkdir failed"); return; }
        InputStream in = new FileInputStream(s);
        try {
            OutputStream out = new FileOutputStream(t);
            try { byte[] b = new byte[16384]; for (int n; (n = in.read(b)) > 0; ) out.write(b, 0, n); } finally { out.close(); }
        } finally { in.close(); }
        if (o.contains(StandardCopyOption.COPY_ATTRIBUTES)) t.setLastModified(s.lastModified());
    }

    @Override
    public void move(Path source, Path target, CopyOption... options) throws IOException {
        File s = file(source), t = file(target);
        List<CopyOption> o = Arrays.asList(options);
        if (!s.exists()) throw new NoSuchFileException(source.toString());
        if (t.exists() && !isSameFile(source, target)) {
            if (!o.contains(StandardCopyOption.REPLACE_EXISTING) && !o.contains(StandardCopyOption.ATOMIC_MOVE))
                throw new FileAlreadyExistsException(target.toString());
            if (t.isDirectory()) delete(target);   // rename(2) replaces files atomically, but not directories
        }
        if (s.renameTo(t)) return;   // rename(2): atomic within one filesystem
        if (o.contains(StandardCopyOption.ATOMIC_MOVE)) throw new AtomicMoveNotSupportedException(source.toString(), target.toString(), "rename failed");
        copy(source, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
        delete(source);
    }

    @Override
    public boolean isSameFile(Path a, Path b) throws IOException {
        if (a.equals(b)) return true;
        return file(a).getCanonicalPath().equals(file(b).getCanonicalPath());
    }

    @Override public boolean isHidden(Path path) { Path n = path.getFileName(); return n != null && n.toString().startsWith("."); }
    @Override public FileStore getFileStore(Path path) throws IOException { throw new UnsupportedOperationException("FileStore not supported"); }

    @Override
    public void checkAccess(Path path, AccessMode... modes) throws IOException {
        File f = file(path);
        if (!f.exists()) throw new NoSuchFileException(path.toString());
        for (AccessMode m : modes) {
            boolean ok = m == AccessMode.READ ? f.canRead() : m == AccessMode.WRITE ? f.canWrite() : f.canExecute();
            if (!ok) throw new AccessDeniedException(path.toString());
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public <V extends FileAttributeView> V getFileAttributeView(final Path path, Class<V> type, LinkOption... options) {
        if (type != BasicFileAttributeView.class) return null;
        return (V) new BasicFileAttributeView() {
            public String name() { return "basic"; }
            public BasicFileAttributes readAttributes() throws IOException { return JbrFileSystemProvider.this.readAttributes(path, BasicFileAttributes.class); }
            public void setTimes(FileTime m, FileTime a, FileTime c) throws IOException { if (m != null) file(path).setLastModified(m.toMillis()); }
        };
    }

    @Override
    @SuppressWarnings("unchecked")
    public <A extends BasicFileAttributes> A readAttributes(Path path, Class<A> type, LinkOption... options) throws IOException {
        if (type != BasicFileAttributes.class) throw new UnsupportedOperationException(type.getName());
        final File f = file(path);
        if (!f.exists()) throw new NoSuchFileException(path.toString());
        final boolean dir = f.isDirectory(), reg = f.isFile();
        final boolean link = !f.getAbsolutePath().equals(canonical(f)) && Arrays.asList(LinkOption.values()).size() > 0 && options.length > 0;
        final long size = f.length(), mtime = f.lastModified();
        final Object key = canonical(f);
        return (A) new BasicFileAttributes() {
            public FileTime lastModifiedTime() { return FileTime.fromMillis(mtime); }
            public FileTime lastAccessTime() { return FileTime.fromMillis(mtime); }
            public FileTime creationTime() { return FileTime.fromMillis(mtime); }
            public boolean isRegularFile() { return reg && !link; }
            public boolean isDirectory() { return dir && !link; }
            public boolean isSymbolicLink() { return link; }
            public boolean isOther() { return !reg && !dir && !link; }
            public long size() { return size; }
            public Object fileKey() { return key; }
        };
    }

    private static String canonical(File f) { try { return f.getCanonicalPath(); } catch (IOException e) { return f.getAbsolutePath(); } }

    @Override
    public Map<String, Object> readAttributes(Path path, String attributes, LinkOption... options) throws IOException {
        BasicFileAttributes a = readAttributes(path, BasicFileAttributes.class, options);
        Map<String, Object> m = new HashMap<String, Object>();
        String list = attributes.startsWith("basic:") ? attributes.substring(6) : attributes;
        for (String n : list.split(",")) {
            n = n.trim();
            boolean all = n.equals("*");
            if (all || n.equals("size")) m.put("size", a.size());
            if (all || n.equals("lastModifiedTime")) m.put("lastModifiedTime", a.lastModifiedTime());
            if (all || n.equals("lastAccessTime")) m.put("lastAccessTime", a.lastAccessTime());
            if (all || n.equals("creationTime")) m.put("creationTime", a.creationTime());
            if (all || n.equals("isRegularFile")) m.put("isRegularFile", a.isRegularFile());
            if (all || n.equals("isDirectory")) m.put("isDirectory", a.isDirectory());
            if (all || n.equals("isSymbolicLink")) m.put("isSymbolicLink", a.isSymbolicLink());
            if (all || n.equals("isOther")) m.put("isOther", a.isOther());
            if (all || n.equals("fileKey")) m.put("fileKey", a.fileKey());
        }
        return m;
    }

    @Override
    public void setAttribute(Path path, String attribute, Object value, LinkOption... options) throws IOException {
        String n = attribute.startsWith("basic:") ? attribute.substring(6) : attribute;
        if (n.equals("lastModifiedTime")) { file(path).setLastModified(((FileTime) value).toMillis()); return; }
        throw new UnsupportedOperationException("attribute " + attribute);
    }

    // ------------------------------------------------------------------ FileSystem
    static final class JbrFileSystem extends FileSystem {
        private final JbrFileSystemProvider provider;
        JbrFileSystem(JbrFileSystemProvider p) { provider = p; }
        @Override public FileSystemProvider provider() { return provider; }
        @Override public void close() { throw new UnsupportedOperationException(); }
        @Override public boolean isOpen() { return true; }
        @Override public boolean isReadOnly() { return false; }
        @Override public String getSeparator() { return "/"; }
        @Override public Iterable<Path> getRootDirectories() { return Collections.<Path>singletonList(new JbrPath(this, "/")); }
        @Override public Iterable<FileStore> getFileStores() { return Collections.<FileStore>emptyList(); }
        @Override public Set<String> supportedFileAttributeViews() { return Collections.singleton("basic"); }
        @Override public Path getPath(String first, String... more) {
            StringBuilder sb = new StringBuilder(first);
            for (String s : more) { if (s.length() == 0) continue; if (sb.length() > 0) sb.append('/'); sb.append(s); }
            if (sb.indexOf("\u0000") >= 0) throw new InvalidPathException(sb.toString(), "Nul character not allowed");
            return new JbrPath(this, sb.toString());
        }
        @Override public PathMatcher getPathMatcher(String syntaxAndPattern) {
            int colon = syntaxAndPattern.indexOf(':');
            if (colon <= 0) throw new IllegalArgumentException();
            String syntax = syntaxAndPattern.substring(0, colon), pattern = syntaxAndPattern.substring(colon + 1);
            final java.util.regex.Pattern re;
            if (syntax.equalsIgnoreCase("regex")) re = java.util.regex.Pattern.compile(pattern);
            else if (syntax.equalsIgnoreCase("glob")) re = java.util.regex.Pattern.compile(globToRegex(pattern));
            else throw new UnsupportedOperationException("Syntax '" + syntax + "' not recognized");
            return new PathMatcher() { public boolean matches(Path p) { return re.matcher(p.toString()).matches(); } };
        }
        @Override public UserPrincipalLookupService getUserPrincipalLookupService() { throw new UnsupportedOperationException(); }
        @Override public WatchService newWatchService() { throw new UnsupportedOperationException("WatchService not supported"); }

        static String globToRegex(String g) {
            StringBuilder r = new StringBuilder("^"); boolean inGroup = false;
            for (int i = 0; i < g.length(); i++) {
                char c = g.charAt(i);
                switch (c) {
                    case '*': if (i + 1 < g.length() && g.charAt(i + 1) == '*') { r.append(".*"); i++; } else r.append("[^/]*"); break;
                    case '?': r.append("[^/]"); break;
                    case '{': r.append("(?:"); inGroup = true; break;
                    case '}': r.append(')'); inGroup = false; break;
                    case ',': r.append(inGroup ? "|" : ","); break;
                    case '\\': if (i + 1 < g.length()) r.append(java.util.regex.Pattern.quote(String.valueOf(g.charAt(++i)))); break;
                    case '[': r.append('['); break;
                    case ']': r.append(']'); break;
                    default: if ("().+^$|".indexOf(c) >= 0) r.append('\\'); r.append(c);
                }
            }
            return r.append('$').toString();
        }
    }

    // ------------------------------------------------------------------ Path
    static final class JbrPath implements Path {
        private final JbrFileSystem fs;
        private final String path;   // normalized: no duplicate or trailing slashes (except "/")
        private String[] names;

        JbrPath(JbrFileSystem fs, String input) {
            this.fs = fs;
            StringBuilder sb = new StringBuilder(input.length()); char prev = 0;
            for (int i = 0; i < input.length(); i++) { char c = input.charAt(i); if (c == '/' && prev == '/') continue; sb.append(c); prev = c; }
            if (sb.length() > 1 && sb.charAt(sb.length() - 1) == '/') sb.setLength(sb.length() - 1);
            path = sb.toString();
        }
        private String[] names() {
            if (names == null) {
                if (path.length() == 0) names = new String[] { "" };
                else { String p = path.startsWith("/") ? path.substring(1) : path; names = p.length() == 0 ? new String[0] : p.split("/"); }
            }
            return names;
        }
        private JbrPath of(String s) { return new JbrPath(fs, s); }

        @Override public FileSystem getFileSystem() { return fs; }
        @Override public boolean isAbsolute() { return path.startsWith("/"); }
        @Override public Path getRoot() { return isAbsolute() ? of("/") : null; }
        @Override public Path getFileName() { String[] n = names(); return n.length == 0 ? null : of(n[n.length - 1]); }
        @Override public Path getParent() {
            String[] n = names();
            if (n.length == 0 || (n.length == 1 && !isAbsolute())) return null;
            int i = path.lastIndexOf('/');
            return i == 0 ? of("/") : of(path.substring(0, i));
        }
        @Override public int getNameCount() { return names().length; }
        @Override public Path getName(int index) { String[] n = names(); if (index < 0 || index >= n.length) throw new IllegalArgumentException(); return of(n[index]); }
        @Override public Path subpath(int begin, int end) {
            String[] n = names(); if (begin < 0 || end > n.length || begin >= end) throw new IllegalArgumentException();
            StringBuilder sb = new StringBuilder(); for (int i = begin; i < end; i++) { if (sb.length() > 0) sb.append('/'); sb.append(n[i]); }
            return of(sb.toString());
        }
        @Override public boolean startsWith(Path other) {
            JbrPath o = (JbrPath) other;
            if (o.isAbsolute() != isAbsolute()) return false;
            String[] a = names(), b = o.names();
            if (b.length > a.length) return false;
            for (int i = 0; i < b.length; i++) if (!a[i].equals(b[i])) return false;
            return true;
        }
        @Override public boolean startsWith(String other) { return startsWith(fs.getPath(other)); }
        @Override public boolean endsWith(Path other) {
            JbrPath o = (JbrPath) other;
            if (o.isAbsolute()) return o.path.equals(path);
            String[] a = names(), b = o.names();
            if (b.length > a.length) return false;
            for (int i = 0; i < b.length; i++) if (!a[a.length - b.length + i].equals(b[i])) return false;
            return true;
        }
        @Override public boolean endsWith(String other) { return endsWith(fs.getPath(other)); }
        @Override public Path normalize() {
            ArrayDeque<String> out = new ArrayDeque<String>();
            for (String n : names()) {
                if (n.equals(".") || n.length() == 0) continue;
                if (n.equals("..") && !out.isEmpty() && !out.peekLast().equals("..")) { out.pollLast(); continue; }
                if (n.equals("..") && isAbsolute()) continue;
                out.addLast(n);
            }
            StringBuilder sb = new StringBuilder(isAbsolute() ? "/" : "");
            for (String n : out) { if (sb.length() > 1 || (sb.length() == 1 && !isAbsolute())) sb.append('/'); sb.append(n); }
            return of(sb.toString());
        }
        @Override public Path resolve(Path other) {
            JbrPath o = (JbrPath) other;
            if (o.isAbsolute()) return o;
            if (o.path.length() == 0) return this;
            if (path.length() == 0) return o;
            return of(path.equals("/") ? "/" + o.path : path + "/" + o.path);
        }
        @Override public Path resolve(String other) { return resolve(fs.getPath(other)); }
        @Override public Path resolveSibling(Path other) { Path p = getParent(); return p == null ? other : p.resolve(other); }
        @Override public Path resolveSibling(String other) { return resolveSibling(fs.getPath(other)); }
        @Override public Path relativize(Path other) {
            JbrPath o = (JbrPath) other;
            if (o.isAbsolute() != isAbsolute()) throw new IllegalArgumentException("'other' is different type of Path");
            String[] a = path.length() == 0 ? new String[0] : names(), b = o.path.length() == 0 ? new String[0] : o.names();
            int i = 0; while (i < a.length && i < b.length && a[i].equals(b[i])) i++;
            StringBuilder sb = new StringBuilder();
            for (int k = i; k < a.length; k++) { if (sb.length() > 0) sb.append('/'); sb.append(".."); }
            for (int k = i; k < b.length; k++) { if (sb.length() > 0) sb.append('/'); sb.append(b[k]); }
            return of(sb.toString());
        }
        @Override public URI toUri() { return new File(toAbsolutePath().toString()).toURI(); }
        @Override public Path toAbsolutePath() { return isAbsolute() ? this : of(new File(path).getAbsolutePath()); }
        @Override public Path toRealPath(LinkOption... options) throws IOException {
            File f = new File(path);
            if (!f.exists()) throw new NoSuchFileException(path);
            return of(options.length > 0 ? f.getAbsoluteFile().toString() : f.getCanonicalPath());
        }
        @Override public File toFile() { return new File(path); }
        @Override public WatchKey register(WatchService w, WatchEvent.Kind<?>[] events, WatchEvent.Modifier... modifiers) { throw new UnsupportedOperationException("WatchService not supported"); }
        @Override public WatchKey register(WatchService w, WatchEvent.Kind<?>... events) { throw new UnsupportedOperationException("WatchService not supported"); }
        @Override public Iterator<Path> iterator() {
            List<Path> l = new ArrayList<Path>(); for (int i = 0; i < getNameCount(); i++) l.add(getName(i)); return l.iterator();
        }
        @Override public int compareTo(Path other) { return path.compareTo(((JbrPath) other).path); }
        @Override public boolean equals(Object o) { return o instanceof JbrPath && ((JbrPath) o).path.equals(path); }
        @Override public int hashCode() { return path.hashCode(); }
        @Override public String toString() { return path; }
    }
}
