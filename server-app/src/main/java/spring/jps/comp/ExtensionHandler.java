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
    public void loadExtension(String name) {
        getExtensionCat(name);
    }

    /**
     */
    public String run(ExtensionCallContext ctx, String name, Object... args) {
        String result = "";
        ExtensionCartridge cart = getExtensionCat(name);

        try {
            Object instance = cart.getRunInstance(Optional.ofNullable(ctx));
            result = (String) cart.runMethod.invoke(instance, (Object) args);
        } catch (Exception e) {
            throw new UncheckedExtensionException(
                    String.format("Extension execution failed [%s]", name), e);
        }
        if (ctx != null) {
            ctx.result = result != null ? result : "";
            return ctx.getResult();
        }
        return result;
    }

    /********************************************************************************/
    /********************************************************************************/
    /**
     */
    protected ExtensionCartridge getExtensionCat(String name) {
        return extensions.computeIfAbsent(name, key -> {
            ExtensionDef def = readDefinition(key);
            ExtensionCartridge cart = new ExtensionCartridge(key, def);
            initExtension(cart);
            return cart;
        });
    }

    /**
     */
    protected void initExtension(ExtensionCartridge cart) {
        ExtensionDef def = cart.def;
        Path file = null;
        List<URL> urls = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        try {
            file = resolvePath(def.hasDevPath() ? def.getDevPath() : def.getBinPath(), def);
            if (def.hasDevPath()) {
                String path = file.toString();
                LOG.info("HINT use extension development path for: [{}] devPath=[{}]", def, path);
            }
            Tool.createFileURL(file, urls, def, errors);

            for (String lib : def.getLibs()) {
                file = resolvePath(lib, def);
                Tool.createFileURL(file, urls, def, errors);
            }

            if (!errors.isEmpty()) {
                throw new UncheckedExtensionException(
                        String.format("Extension binary init failed: %s", errors));
            } else {
                ClassLoader rootLoader = def.hasAppScope() ? Thread.currentThread().getContextClassLoader()
                        : ClassLoader.getPlatformClassLoader();
                cart.loader = new URLClassLoader(urls.toArray(new URL[urls.size()]), rootLoader);

                cart.clazz = cart.loader.loadClass(def.getClassName());
                cart.initConstructor();
                cart.initRunMethod();
                cart.initHttpEndpoints();
            }
            LOG.info("Extension loaded: {} : {}", cart.name, cart.def);
        } catch (UncheckedExtensionException e) {
            cart.close();
            throw e;
        } catch (Exception e) {
            cart.close();
            throw new UncheckedExtensionException(
                    String.format("Extension basic initialization failed for [%s] - %s", cart.def,
                            Tool.getStackTraceFrom(e)),
                    e);
        }
    }

    /**
     */
    protected ExtensionDef readDefinition(String name) {
        String jsonDef;
        Path defFile = null;
        ExtensionDef def = null;

        try {
            defFile = Paths.get(pathBase.toString(), name + ".json");
            if (Files.exists(defFile)) {
                jsonDef = new String(Files.readAllBytes(defFile), encoding);
                def = json.toObject(jsonDef, ExtensionDef.class);
            } else {
                throw new UncheckedExtensionException(
                        String.format("NO extension definition-file found [%s]", defFile.getFileName()));
            }
        } catch (IOException e) {
            throw new UncheckedExtensionException(
                    String.format("Error reading extension definition-file [%s]", defFile.getFileName()), e);
        }
        return def;
    }

    /**
     */
    protected Path resolvePath(String path, ExtensionDef def) {
        String pathString = path.trim();
        Path resPath = pathString.startsWith(".") ? Paths.get(pathBase.toString(), pathString.substring(1))
                : Paths.get(pathString);
        if (!Files.exists(resPath)) {
            throw new UncheckedExtensionException(
                    String.format("Unknown extension file path [%s] [%s]", resPath, def));
        }
        return resPath;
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

        protected ExtensionCartridge(String name, ExtensionDef def) {
            this.name = name;
            this.def = def;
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
        protected void initConstructor() throws SecurityException {
            useContext = false;
            contextClass = null;

            if (def.hasAppScope()) {
                if (!getConstructorForContext(ExtensionInstanceContext.class)
                        && !getConstructorForContext(Map.class)) {
                    getConstructorForContext(null);
                }
            } else {
                if (!getConstructorForContext(Map.class)) {
                    getConstructorForContext(null);
                }
            }

            if (constructor == null) {
                throw new UncheckedExtensionException(
                        String.format("Error initializing extension constructor for [%s] - No constructor found", def));
            }
        }

        /**
         */
        protected boolean getConstructorForContext(Class<?> ctxClass) {
            constructor = null;
            contextClass = ctxClass;
            try {
                if (contextClass != null) {
                    constructor = clazz.getConstructor(contextClass);
                    useContext = true;
                } else {
                    constructor = clazz.getConstructor();
                    useContext = false;
                }
            } catch (Exception _) {
                contextClass = null;
                useContext = false;
                return false;
            }
            return true;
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
            Method[] methods = clazz.getDeclaredMethods();
            for (Method method : methods) {
                if (method.isAnnotationPresent(WebServiceEndpoint.class)) {
                    WebServiceEndpoint annoDef = method
                            .getAnnotation(WebServiceEndpoint.class);
                    String urlPath = Tool.resolvePlaceholder(annoDef.path(), config.getProperties());

                    webServiceRegistry.registerServiceEndpoint(urlPath, annoDef,
                            new WebServiceExtensionCartridge(method, () -> getRunInstance(Optional.empty())));

                } else if (method.isAnnotationPresent(WebContentProducerEndpoint.class)) {
                    WebContentProducerEndpoint annoDef = method
                            .getAnnotation(WebContentProducerEndpoint.class);
                    String urlPath = Tool.resolvePlaceholder(annoDef.path(), config.getProperties());

                    webServiceRegistry.registerProducerEndpoint(urlPath, annoDef,
                            new WebServiceExtensionCartridge(method, () -> getRunInstance(Optional.empty())));

                }
            }
        }

        /**
         */
        protected Object newInstance(Optional<ExtensionCallContext> callCtx)
                throws InstantiationException, IllegalAccessException, IllegalArgumentException,
                InvocationTargetException {
            Object newInstance = null;

            Consumer<String> outputConsumer = callCtx.isPresent() ? callCtx.get().getOutputConsumer() : null;

            if (useContext) {
                if (this.contextClass == Map.class) {
                    Map<String, Object> ctx = new HashMap<>();
                    ctx.put("name", this.name);
                    ctx.put("config", this.def.config);
                    ctx.put("output", outputConsumer);
                    newInstance = constructor.newInstance(ctx);
                } else if (this.contextClass == ExtensionInstanceContext.class) {
                    ExtensionInstanceContext ctx = new ExtensionInstanceContext(outputConsumer, json,
                            config.getProperties(), Paths.get(pathBase.toString(), config.getExtensionData()),
                            encoding);
                    newInstance = constructor.newInstance(ctx);
                }
            } else {
                newInstance = constructor.newInstance();
            }

            return newInstance;
        }

        /**
         */
        protected Object getRunInstance(Optional<ExtensionCallContext> callCtx) {
            try {
                if (def.isSingleton()) {
                    if (extensionInstance == null) {
                        extensionInstance = newInstance(callCtx);
                    }
                    return extensionInstance;
                } else {
                    return newInstance(callCtx);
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
            String path = devPath.trim();
            // simulate a commenting out
            return (!path.isEmpty() && !path.startsWith("#"));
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

        public ExtensionInstanceContext(Consumer<String> outputConsumer, JsonTool jsonTool, Properties config,
                Path dataPath, Charset encoding) {
            this.outputConsumer = outputConsumer;
            this.jsonTool = jsonTool;
            this.config = config;
            this.dataPath = dataPath;
            this.encoding = encoding;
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
            R apply(I request, R response) throws Exception; // NOSONAR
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

            public String doProcessing(String request,
                    WebServiceProcessingFunction<I, R> processor) {
                try {
                    I reqObj = jsonTool.toObject(request, requestClass);
                    R response = responseSupplier.get();
                    R result = processor.apply(reqObj, response);
                    return jsonTool.toPrettyString(result);
                } catch (Exception e) {
                    R errorResponse = responseSupplier.get();
                    errorSetter.accept(errorResponse, e.toString());
                    return jsonTool.toPrettyString(errorResponse);
                }
            }
        }

    }

    /**
     */
    public static class UncheckedExtensionException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public UncheckedExtensionException(String msg) {
            super(msg);
        }

        public UncheckedExtensionException(String msg, Throwable cause) {
            super(msg, cause);
        }
    }

    /**
     */
    protected static class WebServiceExtensionCartridge extends AbstractWebServiceCartridge {

        private final Supplier<Object> instanceSupplier;
        private final Method serviceMethod;

        public WebServiceExtensionCartridge(Method serviceMethod, Supplier<Object> instanceSupplier) {
            this.serviceMethod = serviceMethod;
            this.instanceSupplier = instanceSupplier;
        }

        @Override
        public Object invoke(Object... args) throws Exception {
            return serviceMethod.invoke(instanceSupplier.get(), args);
        }

        @Override
        public Class<?>[] getArgumentTypes() {
            return serviceMethod.getParameterTypes();
        }
    }
}
