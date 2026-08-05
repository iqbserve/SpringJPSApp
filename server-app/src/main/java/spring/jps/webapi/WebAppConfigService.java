/* Authored by iqbserve.de */
package spring.jps.webapi;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import spring.jps.AppConfig;
import spring.jps.HelperTool;
import spring.jps.JsonTool;

/**
 * <pre>
 * REST like web-app configuration provider service. (explicitly coded)
 * 
 * Example URL:
 * http://localhost:9090/webapi/service/get-wbapp-configuration?name=demo
 * </pre>
 */
@RestController
@RequestMapping("${jps.webservice.url.root}")
public class WebAppConfigService {

    private static final Logger LOG = LoggerFactory.getLogger(WebAppConfigService.class);

    private final JsonTool json;
    private final String webRoot;
    private final Charset encoding;
    private final AppConfig config;

    public WebAppConfigService(JsonTool jsonTool, AppConfig config) {
        this.json = jsonTool;
        this.config = config;
        this.webRoot = config.getWebRoot();
        this.encoding = Charset.forName(config.getStandardEncoding());
    }

    /**
     */
    @GetMapping("/service/get-wbapp-configuration")
    public String getWbAppConfiguration(@RequestParam(name = "name", defaultValue = "demo") String pName)
            throws IOException {
        return getConfigContent(pName);
    }

    /**
     */
    @SuppressWarnings("unchecked")
    protected String getConfigContent(String configName) throws IOException {
        Path path;
        byte[] bytes;
        String content;
        Map<Object, Object> configData;

        if ("system".equalsIgnoreCase(configName)) {
            configData = new HashMap<>();
            configData.put("sysProps", config.getProperties());
            configData.put("buildProps", config.getBuildProperties());
            content = json.toPrettyString(configData);
        } else {
            path = Paths.get(webRoot, "config", "wbapp-config-" + configName + ".json");
            bytes = Files.readAllBytes(path);
            content = new String(bytes, encoding);
            configData = (Map<Object, Object>) json.toObject(content, Object.class);
            enrichAppConfigWith("systemInfo", config.getBuildProperties(), configData);
            content = json.toPrettyString(configData);
            LOG.info("Web app configuration read from [{}]:", HelperTool.Instance.lastPartsOf(path, 2));
        }
        return content;
    }

    /**
     */
    @SuppressWarnings({ "rawtypes", "unchecked" })
    protected void enrichAppConfigWith(String pDataName, Properties pProps, Map pConfig) {
        if (pConfig.containsKey(pDataName)) {
            ((Map) pConfig.get(pDataName)).putAll(pProps);
        } else {
            pConfig.put(pDataName, pProps);
        }
    }

}
