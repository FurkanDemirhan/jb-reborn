/* jbr [compat API 24]: an amount of money. */
package android.icu.util;

public class CurrencyAmount extends Measure {
    public CurrencyAmount(Number number, Currency currency) { super(number, currency); }
    public CurrencyAmount(double number, Currency currency) { this(Double.valueOf(number), currency); }
    public CurrencyAmount(Number number, java.util.Currency currency) { this(number, Currency.fromJavaCurrency(currency)); }
    public CurrencyAmount(double number, java.util.Currency currency) { this(Double.valueOf(number), currency); }
    public Currency getCurrency() { return (Currency) getUnit(); }
}
