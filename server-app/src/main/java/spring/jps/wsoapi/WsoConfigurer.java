/* Authored by iqbserve.de */
package spring.jps.wsoapi;

import java.util.Optional;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

import spring.jps.AppConfig;
import spring.jps.comp.ExtensionHandler;
import spring.jps.comp.JavaScriptProvider;
import spring.jps.wsoapi.base.WebSocketHandler;

@Configuration
@EnableWebSocket
public class WsoConfigurer implements WebSocketConfigurer {

    private final WebSocketHandler webSocketHandler;
    private final AppConfig config;
    private final Optional<JavaScriptProvider> javaScriptProvider;
    private final Optional<ExtensionHandler> extensionHandler;

    public WsoConfigurer(WebSocketHandler webSocketHandler,
            Optional<JavaScriptProvider> javaScriptProvider,
            Optional<ExtensionHandler> extensionHandler, AppConfig config) {
        this.webSocketHandler = webSocketHandler;
        this.javaScriptProvider = javaScriptProvider;
        this.extensionHandler = extensionHandler;
        this.config = config;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(webSocketHandler, config.getWebSocketUrlRoot())
                .setAllowedOriginPatterns("*"); // Adjust CORS origins as needed for production
        registerProcessors();
    }

    /**
     */
    private void registerProcessors() {
        webSocketHandler.addMessageProcessor(new RunJavaScriptProcessor(javaScriptProvider));
        webSocketHandler.addMessageProcessor(new RunExtensionProcessor(extensionHandler));
    }
}