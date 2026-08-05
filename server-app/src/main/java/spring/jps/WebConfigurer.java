/* Authored by iqbserve.de */
package spring.jps;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfigurer implements WebMvcConfigurer {

    private static final Logger LOG = LoggerFactory.getLogger(WebConfigurer.class);

    private final AppConfig config;

    public WebConfigurer(AppConfig pConfig) {
        this.config = pConfig;
    }

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        String mainPage = config.getWebAppMainPage();
        if (!mainPage.isEmpty()) {
            registry.addViewController("/").setViewName(mainPage);
            registry.addViewController("/index*").setViewName(mainPage);

            LOG.info("WebInitializer: Main page set to [{}]", mainPage);
        } else {
            LOG.warn("WebInitializer: No main page configured. Please set 'jps.webapp.main.page' property.");
        }
    }
}
