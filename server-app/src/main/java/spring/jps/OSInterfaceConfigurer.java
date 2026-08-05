/* Authored by iqbserve.de */
package spring.jps;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import spring.jps.comp.OperatingSystemInterface;

@Configuration
public class OSInterfaceConfigurer {

    @Bean
    public OperatingSystemInterface initOsIFace(AppConfig config) {
        return new OperatingSystemInterface(config, config.getHomePath());
    }

}
