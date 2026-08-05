/* Authored by iqbserve.de */
package spring.jps.comp;

import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.function.BiConsumer;
import java.util.function.BinaryOperator;
import java.util.function.Consumer;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

import spring.jps.AppConfig;
import spring.jps.HelperTool;
import spring.jps.JsonTool;
import spring.jps.webapi.AbstractWebServiceCartridge;
import spring.jps.webapi.WebServiceRegistry;
import spring.jps.webapi.WebServiceRegistry.WebContentProducerEndpoint;
import spring.jps.webapi.WebServiceRegistry.WebServiceEndpoint;

/**
 * <pre>
 * Extensions are the way to dynamically load java "modules" 
 * that provide functionality that can be offered as command functions
 * and/or as HTTP rest service endpoints.
 * 
 * Each extension is defined in a JSON file located in the extensions directory.
 * The name of the JSON file is the name of the extension.
 * </pre>
 * 
 */
public class ExtensionHandler {

    protected static final Logger LOG = LoggerFactory.getLogger(ExtensionHandler.class);
    protected static final HelperTool Tool = HelperTool.Instance;

    protected final Path pathBase;
    protected final AppConfig config;
    protected final Charset encoding;
    protected final Map<String, ExtensionCartridge> extensions;

    protected final WebServiceRegistry webServiceRegistry;
    protected final JsonTool json;

    /**
     */
    public ExtensionHandler(Path extensionRoot, AppConfig config, WebServiceRegistry webServiceRegistry,
            JsonTool jsonTool) {
        this.pathBase = extensionRoot;
        this.config = config;
        this.webServiceRegistry = webServiceRegistry;
        this.json = jsonTool;
        this.encoding = Charset.forName(config.getStandardEncoding());
        this.extensions = new HashMap<>();
    }

    /**
     */
    public void loadExtension(String pName) {
        getExtensionCat(pName);
    }

    /**
     */
    public String run(ExtensionCallContext pCtx, String pExtensionName, Object... pArgs) {
        String lResult = "";
        ExtensionCartridge lCat = getExtensionCat(pExtensionName);

        try {
            Object lInstance = lCat.getRunInstance(Optional.ofNullable(pCtx));
            lResult = (String) lCat.runMethod.invoke(lInstance, (Object) pArgs);
        } catch (Exception e) {
            throw new UncheckedExtensionException(
                    String.format("Extension execution failed [%s]", pExtensionName), e);
        }
        pCtx.result = lResult != null ? lResult : "";
        return pCtx.getResult();
    }

    /********************************************************************************/
    /********************************************************************************/
    /**
     */
    protected ExtensionCartridge getExtensionCat(String pName) {
        if (!extensions.containsKey(pName)) {
            ExtensionDef lDef = readDefinition(pName);
            ExtensionCartridge lCat = new ExtensionCartridge(pName, lDef);
            initExtension(lCat);
            extensions.put(pName, lCat);
        }
        return extensions.get(pName);
    }

    /**
     */
    protected void initExtension(ExtensionCartridge pCat) {
        ExtensionDef lDef = pCat.def;
        Path lFile = null;
        List<URL> lUrls = new ArrayList<>();
        List<String> lErrors = new ArrayList<>();

        try {
            lFile = resolvePath(lDef.hasDevPath() ? lDef.getDevPath() : lDef.getBinPath(), lDef);
            if (lDef.hasDevPath()) {
                String lPath = lFile.toString();
                LOG.info("HINT use extension development path for: [{}] devPath=[{}]", lDef, lPath);
            }
            Tool.createFileURL(lFile, lUrls, lDef, lErrors);

            for (String lib : lDef.getLibs()) {
                lFile = resolvePath(lib, lDef);
                Tool.createFileURL(lFile, lUrls, lDef, lErrors);
            }

            if (!lErrors.isEmpty()) {
                throw new UncheckedExtensionException(
                        String.format("Extension binary init failed: %s", lErrors));
            } else {
                ClassLoader lRootLoader = lDef.hasAppScope() ? Thread.currentThread().getContextClassLoader()
                        : ClassLoader.getPlatformClassLoader();
                pCat.loader = new URLClassLoader(lUrls.toArray(new URL[lUrls.size()]), lRootLoader);

                pCat.clazz = pCat.loader.loadClass(lDef.getClassName());
                pCat.initConstructor();
                pCat.initRunMethod();
                pCat.initHttpEndpoints();
            }
            LOG.info("Extension loaded: {} : {}", pCat.name, pCat.def);
        } catch (UncheckedExtensionException e) {
            pCat.close();
            throw e;
        } catch (Exception e) {
            pCat.close();
            throw new UncheckedExtensionException(
                    String.format("Extension basic initialization failed for [%s] - %s", pCat.def,
                            Tool.getStackTraceFrom(e)),
                    e);
        }
    }

    /**
     */
    protected ExtensionDef readDefinition(String pName) {
        String lJson;
        Path lDefFile = null;
        ExtensionDef lDef = null;

        try {
            lDefFile = Paths.get(pathBase.toString(), pName + ".json");
            if (Files.exists(lDefFile)) {
                lJson = new String(Files.readAllBytes(lDefFile), encoding);
                lDef = json.toObject(lJson, ExtensionDef.class);
            } else {
                throw new UncheckedExtensionException(
                        String.format("NO extension definition-file found [%s]", lDefFile.getFileName()));
            }
        } catch (IOException e) {
            throw new UncheckedExtensionException(
                    String.format("Error reading extension definition-file [%s]", lDefFile.getFileName()), e);
        }
        return lDef;
    }

    /**
     */
    protected Path resolvePath(String pPath, ExtensionDef pDef) {
        String lPathString = pPath.trim();
        Path lPath = lPathString.startsWith(".") ? Paths.get(pathBase.toString(), lPathString.substring(1))
                : Paths.get(lPathString);
        if (!Files.exists(lPath)) {
            throw new UncheckedExtensionException(
                    String.format("Unknown extension file path [%s] [%s]", lPath, pDef));
        }
        return lPath;
    }

    /**
     */
    protected class ExtensionCartridge {
        protected String name;
        protected ExtensionDef def;
        protected URLClassLoader loader;
        protected Class<?> clazz;
        protected Constructor<?> constructor = null;
        protected boolean useContext = false;
        protected Class<?> contextClass;

        protected Method runMethod = null;
        protected Object extensionInstance = null;

        protected ExtensionCartridge(String pName, ExtensionDef pDef) {
            name = pName;
            def = pDef;
        }

        /**
         */
        public String toString() {
            return String.format("[%s] - [%s]", name, def);
        }

        /**
         */
        protected void close() {
            try {
                if (loader != null) {
                    loader.close();
                }
            } catch (Exception e) {
                throw new UncheckedExtensionException(
                        String.format("Closing Extension classloader failed [%s]", def), e);
            } finally {
                loader = null;
                extensionInstance = null;
            }
        }

        /**
         */
        protected void initConstructor() throws NoSuchMethodException, SecurityException {
            useContext = false;
            contextClass = null;

            try {
                if (def.hasAppScope()) {
                    try {
                        contextClass = ExtensionInstanceContext.class;
                        constructor = clazz.getConstructor(contextClass);
                        useContext = true;
                    } catch (Throwable e) {
                        try {
                            contextClass = Map.class;
                            constructor = clazz.getConstructor(contextClass);
                            useContext = true;
                        } catch (Throwable e2) {
                            contextClass = null;
                            constructor = clazz.getConstructor();
                        }
                    }
                } else {
                    try {
                        contextClass = Map.class;
                        constructor = clazz.getConstructor(contextClass);
                        useContext = true;
                    } catch (Throwable e2) {
                        contextClass = null;
                        constructor = clazz.getConstructor();
                    }
                }
            } catch (Throwable e) {
                throw new UncheckedExtensionException(
                        String.format("Error initializing extension constructor for [%s] - %s", def,
                                Tool.getStackTraceFrom(e)),
                        e);
            }
        }

        /**
         */
        protected void initRunMethod() throws NoSuchMethodException, SecurityException {
            if (def.hasRunMethod()) {
                runMethod = clazz.getMethod(def.getRunMethod(), String[].class);
            } else {
                runMethod = null;
            }
        }

        /**
         */
        protected void initHttpEndpoints() {
            Method[] lMethodes = clazz.getDeclaredMethods();
            for (Method lMethod : lMethodes) {
                if (lMethod.isAnnotationPresent(WebServiceEndpoint.class)) {
                    WebServiceEndpoint annoDef = lMethod
                            .getAnnotation(WebServiceEndpoint.class);
                    String urlPath = Tool.resolvePlaceholder(annoDef.path(), config.getProperties());

                    webServiceRegistry.registerServiceEndpoint(urlPath, annoDef,
                            new WebServiceExtensionCartridge(lMethod, () -> getRunInstance(Optional.empty())));

                } else if (lMethod.isAnnotationPresent(WebContentProducerEndpoint.class)) {
                    WebContentProducerEndpoint annoDef = lMethod
                            .getAnnotation(WebContentProducerEndpoint.class);
                    String urlPath = Tool.resolvePlaceholder(annoDef.path(), config.getProperties());

                    webServiceRegistry.registerProducerEndpoint(urlPath, annoDef,
                            new WebServiceExtensionCartridge(lMethod, () -> getRunInstance(Optional.empty())));

                }
            }
        }

        /**
         */
        protected Object newInstance(Optional<ExtensionCallContext> pCtx)
                throws InstantiationException, IllegalAccessException, IllegalArgumentException,
                InvocationTargetException {
            Object lInstance = null;

            Consumer<String> outputConsumer = pCtx.isPresent() ? pCtx.get().getOutputConsumer() : null;

            if (useContext) {
                if (this.contextClass == Map.class) {
                    Map<String, Object> ctx = new HashMap<>();
                    ctx.put("name", this.name);
                    ctx.put("config", this.def.config);
                    ctx.put("output", outputConsumer);
                    lInstance = constructor.newInstance(ctx);
                } else if (this.contextClass == ExtensionInstanceContext.class) {
                    ExtensionInstanceContext ctx = new ExtensionInstanceContext(outputConsumer, json,
                            config.getProperties(), Paths.get(pathBase.toString(), config.getExtensionData()),
                            encoding);
                    lInstance = constructor.newInstance(ctx);
                }
            } else {
                lInstance = constructor.newInstance();
            }

            return lInstance;
        }

        /**
         */
        protected Object getRunInstance(Optional<ExtensionCallContext> pCtx) {
            try {
                if (def.isSingleton()) {
                    if (extensionInstance == null) {
                        extensionInstance = newInstance(pCtx);
                    }
                    return extensionInstance;
                } else {
                    return newInstance(pCtx);
                }
            } catch (Exception e) {
                throw new UncheckedExtensionException(
                        String.format("Extension instance creation failed [%s]", def), e);
            }
        }
    }

    /**
     */
    public static class ExtensionDef {
        protected String binPath = "";
        protected String devPath = "";
        protected List<String> libs = new ArrayList<>();
        protected String className = "";
        protected String runMethod = "";
        protected String scope = "";
        protected boolean singleton = false;

        protected Map<String, String> config = new HashMap<>();

        public String getBinPath() {
            return binPath;
        }

        @JsonProperty("singleton")
        public boolean isSingleton() {
            return singleton;
        }

        public String getDevPath() {
            return devPath;
        }

        public boolean hasDevPath() {
            String lPath = devPath.trim();
            // simulate a commenting out
            return (!lPath.isEmpty() && !lPath.startsWith("#"));
        }

        public boolean hasAppScope() {
            return scope.trim().equalsIgnoreCase("app");
        }

        public boolean hasRunMethod() {
            return !runMethod.trim().isEmpty();
        }

        public String getClassName() {
            return className;
        }

        public List<String> getLibs() {
            return libs;
        }

        public String getRunMethod() {
            return runMethod;
        }

        public String getScope() {
            return scope;
        }

        @Override
        public String toString() {
            BinaryOperator<String> field = (name, value) -> name + "=" + value;
            return String.format("[%s]",
                    String.join(", ",
                            field.apply("className", this.className),
                            field.apply("runMethod", this.runMethod),
                            field.apply("scope", this.scope)));
        }

        @JsonIgnore
        public boolean isEmpty() {
            return (binPath.isEmpty() || className.isEmpty());
        }

    }

    /**
     */
    public static class ExtensionCallContext {

        // the output consumer is used to forward extension output
        private Consumer<String> outputConsumer = null;
        private String result = null;

        public ExtensionCallContext() {
        }

        public ExtensionCallContext(Consumer<String> outputConsumer) {
            this.outputConsumer = outputConsumer;
        }

        public Consumer<String> getOutputConsumer() {
            return outputConsumer;
        }

        public String getResult() {
            return result;
        }

        public void setResult(String result) {
            this.result = result;
        }
    }

    /**
     */
    public static class ExtensionInstanceContext {
        // the output consumer is used to forward extension output
        private Consumer<String> outputConsumer = null;
        private final JsonTool jsonTool;
        private final Properties config;
        private final Path dataPath;
        private final Charset encoding;

        public ExtensionInstanceContext(Consumer<String> outputConsumer, JsonTool pJsonTool, Properties pConfig,
                Path pDataPath, Charset pEncoding) {
            this.outputConsumer = outputConsumer;
            this.jsonTool = pJsonTool;
            this.config = pConfig;
            this.dataPath = pDataPath;
            this.encoding = pEncoding;
        }

        public Consumer<String> getOutputConsumer() {
            return outputConsumer;
        }

        public JsonTool getJsonTool() {
            return jsonTool;
        }

        public Properties getConfig() {
            return config;
        }

        public Path getDataPath() {
            return dataPath;
        }

        public Charset getEncoding() {
            return encoding;
        }

        /**
         * An abstract functional template for web service extension methods
         */
        @FunctionalInterface
        public static interface WebServiceProcessingFunction<I, R> {
            R apply(I request, R response) throws Exception;
        }

        public static class WebServiceProcessor<I, R> {
            private final JsonTool jsonTool;
            private final Class<I> requestClass;
            private final Supplier<R> responseSupplier;
            private final BiConsumer<R, String> errorSetter;

            public WebServiceProcessor(
                    JsonTool jsonTool,
                    Class<I> requestClass,
                    Supplier<R> responseSupplier,
                    BiConsumer<R, String> errorSetter) {
                this.jsonTool = jsonTool;
                this.requestClass = requestClass;
                this.responseSupplier = responseSupplier;
                this.errorSetter = errorSetter;
            }

            public String doProcessing(String request, WebServiceProcessingFunction<I, R> processor) {
                try {
                    I reqObj = jsonTool.toObject(request, requestClass);
                    R response = responseSupplier.get();
                    R result = processor.apply(reqObj, response);
                    return jsonTool.toPrettyString(result);
                } catch (Throwable t) {
                    R errorResponse = responseSupplier.get();
                    errorSetter.accept(errorResponse, t.toString());
                    return jsonTool.toPrettyString(errorResponse);
                }
            }
        }

    }

    /**
     */
    public static class UncheckedExtensionException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public UncheckedExtensionException(String pMsg) {
            super(pMsg);
        }

        public UncheckedExtensionException(String pMsg, Throwable pCause) {
            super(pMsg, pCause);
        }
    }

    /**
     */
    protected static class WebServiceExtensionCartridge extends AbstractWebServiceCartridge {

        private final Supplier<Object> instanceSupplier;
        private final Method serviceMethod;

        public WebServiceExtensionCartridge(Method pMethod, Supplier<Object> pInstanceSupplier) {
            this.serviceMethod = pMethod;
            this.instanceSupplier = pInstanceSupplier;
        }

        @Override
        public Object invoke(Object... pArgs) throws Exception {
            return serviceMethod.invoke(instanceSupplier.get(), pArgs);
        }

        @Override
        public Class<?>[] getArgumentTypes() {
            return serviceMethod.getParameterTypes();
        }
    }
}
