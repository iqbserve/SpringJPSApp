/* Authored by iqbserve.de */
package spring.jps;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import spring.jps.comp.ExprString;
import spring.jps.comp.ExprString.ValueProvider;

public class HelperTool {

    public static final Pattern RegexNewLine = Pattern.compile("\\r?\\n|\\r");
    public static final Pattern RegexWhiteSpaces = Pattern.compile("\\s+");

    public static final String CDATA_START = "<![CDATA[";
    public static final String CDATA_END = "]]>";

    protected static Charset StandardEncoding = StandardCharsets.UTF_8;

    protected static void setEncoding(Charset pEncoding) {
        StandardEncoding = pEncoding;
    }

    private static final Logger LOG = LoggerFactory.getLogger(HelperTool.class);

    public static final HelperTool Instance = new HelperTool();

    /**
     */
    public Map<String, Object> toMap(Properties props) {
        Map<String, Object> map = new HashMap<>();
        for (String name : props.stringPropertyNames()) {
            map.put(name, props.getProperty(name));
        }
        return map;
    }

    /**
     */
    public Path ensureSubDir(String pName, Path pRoot) throws IOException {
        Path lPath = Paths.get(pRoot.toString(), pName);
        if (!Files.exists(lPath)) {
            Files.createDirectories(lPath);
            LOG.info("Directories created [{}]", lPath);
        }
        return lPath;
    }

    /**
     */
    public String getStackTraceFrom(Throwable t) {
        if (t instanceof InvocationTargetException te) {
            t = te.getTargetException();
        }
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        t.printStackTrace(pw);
        return sw.toString();
    }

    /**
     */
    public String createErrorInfo(String text, Throwable t) {
        return new StringBuilder(text).append(": [")
                .append(t.getMessage()).append("] - [")
                .append(getStackTraceFrom(t)).append("]").toString();
    }

    /**
     */
    public Map<String, String> argsToConfigValues(String[] args) {
        Map<String, String> values = new HashMap<>();
        if (args != null && args.length > 0) {
            String[] keyValue;
            for (String arg : args) {
                if (arg.contains("=") && arg.startsWith("-")) {
                    while (arg.startsWith("-")) {
                        arg = arg.substring(1);
                    }
                    keyValue = arg.split("=");
                    values.put(keyValue[0].trim(), keyValue[1].trim());
                }
            }
        }
        return values;
    }

    /**
     */
    public String[] rebuildQuotedWhitespaceStrings(String[] pToken) {// NOSONAR
        List<String> newToken = new ArrayList<>();
        StringBuilder lBuffer = new StringBuilder();
        String tok = "";
        boolean inQuote = false;

        for (int i = 0; i < pToken.length; i++) {
            tok = pToken[i];

            if (tok.trim().startsWith("\"") && tok.trim().endsWith("\"")) {
                newToken.add(tok);
            } else {
                if (!inQuote && tok.contains("\"")) {
                    inQuote = true;
                    lBuffer = new StringBuilder(tok);
                    continue;
                }
                if (inQuote && tok.contains("\"")) {
                    inQuote = false;
                    lBuffer.append(" ").append(tok);
                    newToken.add(lBuffer.toString());
                } else if (inQuote) {
                    lBuffer.append(" ").append(tok);
                } else {
                    newToken.add(tok);
                }
            }
        }

        if (inQuote) {
            throw new UncheckedAppException("Missing start/end quote in command line string");
        }

        return newToken.toArray(new String[newToken.size()]);
    }

    /**
     */
    public String[] parseCommandLine(String pText) {
        pText = RegexWhiteSpaces.matcher(pText).replaceAll(" ");
        pText = RegexNewLine.matcher(pText).replaceAll("").trim();

        List<String> args = new ArrayList<>();
        String startMark = CDATA_START;
        String endMark = CDATA_END;

        int startOffset = startMark.length();
        int endOffset = endMark.length();
        String block;
        int srcStart = 0;
        int start = pText.indexOf(startMark);
        int end;
        String[] token;

        while (start > -1) {
            if (start > srcStart) {
                block = pText.substring(srcStart, start);
                token = block.trim().split(" ");
                args.addAll(Arrays.asList(rebuildQuotedWhitespaceStrings(token)));
            }
            end = pText.indexOf(endMark, start);
            if (end > -1) {
                block = pText.substring(start + startOffset, end);
                args.add(block);
            } else {
                throw new UncheckedAppException("Missing block end mark [" + endMark + "] for [" + startMark + "]");
            }
            srcStart = end + endOffset;
            start = pText.indexOf(startMark, srcStart);
        }

        if (srcStart < pText.length()) {
            block = pText.substring(srcStart);
            token = block.trim().split(" ");
            args.addAll(Arrays.asList(rebuildQuotedWhitespaceStrings(token)));
        }

        return args.toArray(new String[args.size()]);
    }

    /**
     * Parse arguments for JavaScript and Extension execution.
     */
    public String[] parseArgsFrom(String pArgsSrc, Map<String, String> pMsgData) {
        String[] lArgs = parseCommandLine(pArgsSrc);

        // create an ExprString value provider
        ValueProvider lProvider = (String pKey, Object pCtx) -> {
            String value = pMsgData.getOrDefault(pKey, "");
            // also accept indices
            if (value.isEmpty() && Character.isDigit(pKey.trim().charAt(0))) {
                int idx = Integer.parseInt(pKey.trim().substring(0, 1)) - 1;
                String[] data = pMsgData.values().toArray(new String[] {});
                if (idx >= 0 && idx < data.length) {
                    value = data[idx];
                }
            }
            return value;
        };

        // replace ${name} expressions with data from the message e.g. file content
        for (int i = 0; i < lArgs.length; i++) {
            lArgs[i] = ExprString.applyValues(lArgs[i], lProvider);
        }
        return lArgs;
    }

    /**
     */
    public String resolvePlaceholder(String pText, Properties pValues) {
        return ExprString.applyValues(pText, (String pKey, Object pCtx) -> pValues.getProperty(pKey, ""));
    }

    /**
     */
    public void createFileURL(Path pFile, List<URL> pUrls, Object pInfo, List<String> pErrors)
            throws MalformedURLException {

        if (Files.exists(pFile)) {
            pUrls.add(pFile.toUri().toURL());
        } else {
            pErrors.add(String.format("File does NOT exist [%s] [%s]", pFile, pInfo));
        }
    }

    /**
     */
    public Path lastPartsOf(Path path, int n) {
        int partsCount = path.getNameCount();
        if (n < partsCount && partsCount > 1) {
            return path.subpath(partsCount - n, partsCount);
        }
        return path.getFileName();
    }

    /**
     */
    public Method findMethod(Class<?> target, String name, Class<?>... parameterTypes) {
        Method[] methods = target.getMethods();
        for (Method method : methods) {
            if (method.getName().equals(name) && Arrays.equals(method.getParameterTypes(), parameterTypes)) {
                return method;
            }
        }
        return null;
    }

}
