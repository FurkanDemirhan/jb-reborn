/* jbr [compat API 24]: an out parameter. */
package android.icu.util;

public class Output<T> {
    public T value;
    public Output() { }
    public Output(T value) { this.value = value; }
    @Override public String toString() { return value == null ? "null" : value.toString(); }
}
