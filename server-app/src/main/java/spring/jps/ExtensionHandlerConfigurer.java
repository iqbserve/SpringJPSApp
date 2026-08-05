/* Authored by iqbserve.de */
package spring.jps;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import spring.jps.comp.ExtensionHandler;
import spring.jps.webapi.WebServiceRegistry;

@Configuration
public class ExtensionHandlerConfigurer {

    private static final Logger LOG = LoggerFactory.getLogger(ExtensionHandlerConfigurer.class);
    private static final HelperTool Tool = HelperTool.Instance;

    @Bean
    @ConditionalOnProperty(name = "jps.extensions.enabled", havingValue = "true", matchIfMissing = false)
    public ExtensionHandler initExtensionHandler(WebServiceRegistry webServiceRegistry, JsonTool json,
            AppConfig config) {
        Path appHome = config.getHomePath();
        ExtensionHandler extensionHandler = null;

        List<String> lErrors = new ArrayList<>();
        try {
            Path rootPath = Tool.ensureSubDir(config.getExtensionRoot(), appHome);
            Tool.ensureSubDir(config.getExtensionBin(), rootPath);
            Tool.ensureSubDir(config.getExtensionData(), rootPath);
            Tool.ensureSubDir(config.getWorkspaceRoot(), appHome);

            Path filePath = Paths.get(rootPath.toString(), "ExtensionDefFileTemplate.json");
            if (!Files.exists(filePath)) {
                String template = json.toPrettyString(new ExtensionHandler.ExtensionDef());
                Files.writeString(filePath, template, StandardOpenOption.CREATE);
            }

            filePath = Paths.get(rootPath.toString(), config.getExtensionsAutoloadFileName());
            if (!Files.exists(filePath)) {
                Files.writeString(filePath, "[]", StandardOpenOption.CREATE);
            }

            extensionHandler = new ExtensionHandler(rootPath, config, webServiceRegistry, json);

            String lAutoloadSrc = new String(Files.readAllBytes(filePath));
            List<String> lAutoLoadList = Arrays.asList(json.toObject(lAutoloadSrc, String[].class));
            for (String name : lAutoLoadList) {
                try {
                    extensionHandler.loadExtension(name);
                } catch (Exception e) {
                    lErrors.add(e.toString());
                }
            }

            if (!lErrors.isEmpty()) {
                String lMsg = String.format("Extension initialization error(s): %s", lErrors);
                LOG.error(lMsg);
            }

            LOG.info("Extension handler initialized: [{}]", Tool.lastPartsOf(rootPath, 2));
        } catch (Exception e) {
            throw new UncheckedAppException("Error initializing extension handler", e);
        }
        return extensionHandler;
    }
}
