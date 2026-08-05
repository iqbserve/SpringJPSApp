/* Authored by iqbserve.de */
package spring.jps;

import java.util.Arrays;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

/**
 */
@SpringBootApplication
public class Application {

	private static final Logger LOG = LoggerFactory.getLogger(Application.class);

	/**
	 */
	public static void main(String[] args) {

		SpringApplication app = new SpringApplication(Application.class);
		app.addInitializers(new AppPreContextInitializer(args));

		ConfigurableApplicationContext context = app.run(args);
		AppConfig config = context.getBean(AppConfig.class);
		LOG.info("{} started at: [{}], with args: {}", config.getAppName(), config.getHomePath(),
				Arrays.asList(args));

	}
}
