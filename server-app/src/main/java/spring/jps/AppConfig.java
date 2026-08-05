/* Authored by iqbserve.de */
package spring.jps;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;

/**
 */
public class AppConfig {

    public static String[] ListEntryToArray(String pEntry, String pDelim) {
        return Arrays.stream(pEntry.trim().split(pDelim)).map(String::trim).toArray(String[]::new);
    }

    // CONFIG DEFAULT folder names under the home directory
    private static final String FALSE = "false";
    private static final String TRUE = "true";
    private static final String WEB_FILE_ROOT = "http";
    private static final String SCRIPT_ROOT = "scripts";
    private static final String DATA_ROOT = "data";
    private static final String EXTENSION_ROOT = "extensions";
    private static final String EXTENSION_BIN = "bin";
    private static final String EXTENSION_DATA = "data";
    private static final String EXTENSION_AUTOLOAD_FILE = "extensions-auto-load.json";
    private static final String WORKSPACE_ROOT = "workspace";

    protected static String getDefaultConfig(String pAppName) {
        return String.join("\n",
                "##",
                "## " + pAppName + " Config Properties",
                "##", "", DEFAULT_CONFIG);
    }

    private static final String DEFAULT_CONFIG = String.join("\n",
            "#JPS Server port", "jps.server.port=9090", "",
            "#JPS Web files root folder", "jps.web.root=" + WEB_FILE_ROOT, "",
            "#JPS extensions enabled", "jps.extensions.enabled=" + TRUE, "",
            "#JPS extensions root folder name", "jps.extension.root=" + EXTENSION_ROOT, "",
            "#JPS extensions bin folder name", "jps.extension.bin=" + EXTENSION_BIN, "",
            "#JPS extensions data folder name", "jps.extension.data=" + EXTENSION_DATA, "",
            "#JPS Extensions auto load file name", "jps.extensions.autoload.file=" + EXTENSION_AUTOLOAD_FILE, "",
            "#JPS workspace root folder", "jps.workspace.root=" + WORKSPACE_ROOT, "",
            "#JPS data root folder", "jps.data.root=" + DATA_ROOT, "",
            "#WebApp main Page", "jps.webapp.main.page=workbench.html", "",
            "#JavaScriptProvider script root folder", "jps.script.root=" + SCRIPT_ROOT, "",
            "#JavaScript auto-load script", "jps.js.auto.load.script=js-auto-load.js", "",
            "#JavaScript enabled", "jps.javascript.enabled=" + TRUE, "",
            "#JavaScript debug enabled", "jps.javascript.debug.enabled=" + FALSE, "",
            "#WebSocket url root", "jps.websocket.url.root=/wsoapi", "",
            "#WebSocket max upstream size", "jps.websocket.max.upstream.size=65000", "",
            "#WebService url root", "jps.webservice.url.root=/webapi", "",
            "#Standard encoding", "jps.standard.encoding=UTF-8", "",
            "#Windows shell encoding", "jps.win.shell.encoding=Cp850", "",
            "#Unix shell encoding", "jps.unix.shell.encoding=ISO8859_1", "",
            "#HTTP CORS",
            "jps.http.cors.allow.origin=localhost",
            "jps.http.cors.allow.methods=GET, POST, OPTIONS",
            "jps.http.cors.allow.headers=Origin, Content-Type, Authorization", "",
            "#JVM debug option",
            "jvm.debug.option=-agentlib:jdwp=transport=dt_socket,address=localhost:9009,server=y,suspend=y", "");

    protected Properties props = new Properties();
    protected Properties buildProps = new Properties();
    protected Path appHome = null;

    AppConfig(InputStream pPropsIn) throws IOException {
        props.load(pPropsIn);
    }

    public String getAppName() {
        return props.getProperty("app.name", "");
    }

    public Path getHomePath() {
        if (appHome == null) {
            appHome = Paths.get(props.getProperty("app.home", System.getProperty("user.dir")));
        }
        return appHome;
    }

    public Properties getProperties() {
        return props;
    }

    public Properties getBuildProperties() {
        return buildProps;
    }

    public void searchDynamicOption(String pKey, String pDefault) {
        // overwriting: if -D present -> use it or leave current
        props.put(pKey, System.getProperty(pKey, props.getProperty(pKey, pDefault)));
    }

    public int getJPSCommandWorkerPoolSize() {
        return Integer.valueOf(props.getProperty("command.worker.pool.size", "10"));
    }

    public String getWebRoot() {
        return props.getProperty("jps.web.root", WEB_FILE_ROOT);
    }

    public String getDataRoot() {
        return props.getProperty("jps.data.root", DATA_ROOT);
    }

    public String getExtensionRoot() {
        return props.getProperty("jps.extension.root", EXTENSION_ROOT);
    }

    public String getExtensionBin() {
        return props.getProperty("jps.extension.bin", EXTENSION_BIN);
    }

    public String getExtensionData() {
        return props.getProperty("jps.extension.data", EXTENSION_DATA);
    }

    public String getExtensionsAutoloadFileName() {
        return props.getProperty("jps.extensions.autoload.file", EXTENSION_AUTOLOAD_FILE);
    }

    public String getWorkspaceRoot() {
        return props.getProperty("jps.workspace.root", WORKSPACE_ROOT);
    }

    public String getWebAppMainPage() {
        return props.getProperty("jps.webapp.main.page", "/workbench.html");
    }

    public String getScriptRoot() {
        return props.getProperty("jps.script.root", SCRIPT_ROOT);
    }

    public String getJsAutoLoadScript() {
        return props.getProperty("jps.js.auto.load.script", "js-auto-load.js");
    }

    public String getStandardEncoding() {
        return props.getProperty("jps.standard.encoding", "UTF-8");
    }

    public String getWinShellEncoding() {
        return props.getProperty("jps.win.shell.encoding", "Cp850");
    }

    public String getUnixShellEncoding() {
        return props.getProperty("jps.unix.shell.encoding", "ISO8859_1");
    }

    public String getWebSocketUrlRoot() {
        return props.getProperty("jps.websocket.url.root", "/wsoapi");
    }

    public long getWebSocketMaxUpstreamSize() {
        return Long.valueOf(props.getProperty("jps.websocket.max.upstream.size", "65000"));
    }

    public String getWebServiceUrlRoot() {
        return props.getProperty("jps.webservice.url.root", "/webapi");
    }

    public boolean isExtensionsEnabled() {
        return Boolean.parseBoolean(props.getProperty("jps.extensions.enabled", FALSE));
    }

    public boolean isJavaScriptEnabled() {
        return Boolean.parseBoolean(props.getProperty("jps.javascript.enabled", FALSE));
    }

    public boolean isJavaScriptDebugEnabled() {
        return Boolean.parseBoolean(props.getProperty("jps.javascript.debug.enabled", FALSE));
    }

    protected Set<String> httpCorsAllowOrigin = null;

    public Set<String> httpCorsAllowOrigin() {
        if (httpCorsAllowOrigin == null) {
            String[] values = ListEntryToArray(props.getProperty("jps.http.cors.allow.origin", ""), ",");
            httpCorsAllowOrigin = new HashSet<>(Arrays.asList(values));
        }
        return httpCorsAllowOrigin;
    }

    public String httpCorsAllowMethods() {
        return props.getProperty("jps.http.cors.allow.methods", "");
    }

    public String httpCorsAllowHeaders() {
        return props.getProperty("jps.http.cors.allow.headers", "");
    }
}