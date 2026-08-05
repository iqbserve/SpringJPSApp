/* Authored by iqbserve.de */
package spring.jps;

import java.io.IOException;
import java.nio.file.Path;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import spring.jps.comp.JavaScriptAppAdapter;
import spring.jps.comp.JavaScriptProvider;
import spring.jps.comp.OperatingSystemInterface;

@Configuration
public class JavaScriptProviderConfigurer {

    private static final Logger LOG = LoggerFactory.getLogger(JavaScriptProviderConfigurer.class);
    private static final HelperTool Tool = HelperTool.Instance;

    @Bean
    @ConditionalOnProperty(name = "jps.javascript.enabled", havingValue = "true", matchIfMissing = false)
    public JavaScriptProvider initJavaScriptProvider(OperatingSystemInterface osIFace, AppConfig config) {
        Path appHome = config.getHomePath();
        JavaScriptProvider javaScript = null;
        Path lScriptPath;
        try {
            Tool.ensureSubDir(config.getWorkspaceRoot(), appHome);
            lScriptPath = Tool.ensureSubDir(config.getScriptRoot(), appHome);
            javaScript = new JavaScriptProvider(lScriptPath, config.getProperties());
            javaScript.setHostAppAdapter(
                    new JavaScriptAppAdapter(javaScript, osIFace, config, appHome));
            javaScript.initialize();
            LOG.info("JPS JavaScript initialized with script root [{}]", lScriptPath);
        } catch (IOException e) {
            throw new UncheckedAppException("Error initializing JavaScriptProvider", e);
        }
        return javaScript;
    }
}
