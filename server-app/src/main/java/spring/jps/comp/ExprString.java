/* Authored by iqbserve.de */
package spring.jps.comp;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * <pre>
 * A simple class implementing template strings that include variable expressions.
 * </pre>
 */
public class ExprString {
    protected static String PatternStart = "${";
    protected static String PatternEnd = "}";
    // matches expressions like ${ name } accepting leading/ending whitespaces
    // BUT throwing RuntimeException - if name contains whitespaces
    protected static Pattern ExprPattern = Pattern.compile("\\$\\{\\s*([^\\s}]+)\\s*\\}");

    protected Map<String, String> values = null;
    protected ValueProvider provider = (String pKey, Object pCtx) -> "unknown";

    /**
     */
    public static String applyValues(String pTemplate, ValueProvider pProvider) {
        return applyValues(pTemplate, pProvider, null);
    }

    /**
     */
    public static String applyValues(String pTemplate, ValueProvider pProvider, Object pCtx) {
        StringBuilder lResult = new StringBuilder();
        String lPart = "";
        String lName = "";
        String lValue = "";
        Matcher lMatcher = ExprPattern.matcher(pTemplate);

        int lCurrentPos = 0;
        while (lMatcher.find()) {
            lPart = pTemplate.substring(lCurrentPos, lMatcher.start());
            lName = lMatcher.group().replace(PatternStart, "").replace(PatternEnd, "").trim();
            if (lName.contains(" ")) {
                throw new UncheckedExprStringException(
                        String.format("ExprString contains whitespace(s) [%s]", lName));
            }
            lValue = pProvider.getValueFor(lName, pCtx);
            lResult.append(lPart).append(lValue);
            lCurrentPos = lMatcher.end();
        }
        if (lCurrentPos < pTemplate.length()) {
            lPart = pTemplate.substring(lCurrentPos, pTemplate.length());
            lResult.append(lPart);
        }
        return lResult.toString();
    }

    /**
     */
    protected ExprString() {
    }

    /**
     */
    public ExprString(ValueProvider pProvider) {
        provider = pProvider;
    }

    /**
     */
    public ExprString(Map<String, String> pMap) {
        values = pMap;
        provider = (String pKey, Object pCtx) -> values.getOrDefault(pKey, "");
    }

    /**
     */
    public ExprString put(String pKey, String pVal) {
        values.put(pKey, pVal);
        return this;
    }

    /**
     */
    public ExprString clearValues() {
        if (values != null) {
            values.clear();
        }
        return this;
    }

    /**
     */
    public String applyTo(String pTemplate) {
        return applyTo(pTemplate, null);
    }

    /**
     */
    public String applyTo(String pTemplate, Object pCtx) {
        return applyValues(pTemplate, this.provider, pCtx);
    }

    /**
     * The Value Provider provides the values for the expression substitution.
     */
    public static interface ValueProvider {
        String getValueFor(String pKey, Object pCtx);
    }

    /**
    */
    public static class UncheckedExprStringException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public UncheckedExprStringException(String pMsg) {
            super(pMsg);
        }
    }
}
