/* Authored by iqbserve.de */
package spring.jps;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.MutablePropertySources;

/**
 */
public class AppPreContextInitializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    private static final Logger LOG = LoggerFactory.getLogger(AppPreContextInitializer.class);
    private static final HelperTool Tool = HelperTool.Instance;

    private static final String PROPERTIES_NAME = "jps.properties";
    private static final String BUILD_INFO_PROPERTIES_NAME = "build.info.properties";

    private String[] appArgs = new String[] {};

    public AppPreContextInitializer(String[] appArgs) {
        this.appArgs = appArgs;
    }

    @Override
    public void initialize(ConfigurableApplicationContext ctx) {

        ConfigurableEnvironment env = ctx.getEnvironment();
        String appName = env.getProperty("spring.application.name");

        AppConfig config = initConfig(appName);
        ctx.getBeanFactory().registerSingleton("appConfig", config);

        Map<String, Object> jpsAppProps = Tool.toMap(config.getProperties());

        MutablePropertySources propertySources = env.getPropertySources();
        propertySources.addFirst(new MapPropertySource("jpsAppProps", jpsAppProps));

        LOG.info("App Precontext initializer done");
    }

    /**
     */
    private AppConfig initConfig(String appName) {
        AppConfig config = null;
        boolean saveConfig = false;
        Path appHome = Paths.get(System.getProperty("user.dir"));
        Path path = Paths.get(appHome.toString(), PROPERTIES_NAME);
        String defaultConfig = AppConfig.getDefaultConfig(appName);

        if (Files.exists(path)) {
            try (InputStream resStream = Files.newInputStream(path)) {
                config = new AppConfig(resStream);
                config.getProperties().putAll(Tool.argsToConfigValues(appArgs));
                LOG.info("Properties file found and read [{}]", Tool.lastPartsOf(path, 2));
            } catch (IOException e) {
                throw new UncheckedAppException("Error reading JPS Properties file: " + path, e);
            }
        } else {
            try (InputStream resStream = new ByteArrayInputStream(defaultConfig.getBytes())) {
                config = new AppConfig(resStream);
                saveConfig = true;
            } catch (IOException e) {
                throw new UncheckedAppException("Error reading default JPS Properties: " + defaultConfig, e);
            }
            LOG.warn("No JPS Properties file found. Use defaults [{}]", path);
        }

        config.getProperties().setProperty("app.name", appName);

        // get Build Properties
        String name = BUILD_INFO_PROPERTIES_NAME;
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        try (InputStream resStream = loader.getResourceAsStream(name)) {
            config.getBuildProperties().load(resStream);
            LOG.info("Build Properties resource file found and read [{}]", name);
        } catch (IOException e) {
            throw new UncheckedAppException("Error reading JPS Build Properties file: " + name, e);
        }

        if (saveConfig) {
            try {
                Files.writeString(path, defaultConfig, StandardOpenOption.CREATE);
            } catch (IOException e) {
                throw new UncheckedAppException("Error saving default JPS Properties file: " + path, e);
            }
            LOG.info("Default Config saved to [{}]", path);
        }
        return config;
    }
}
