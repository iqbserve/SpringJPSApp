/* Authored by iqbserve.de */
package spring.jps.wsoapi.base;

import java.io.IOException;
import java.util.function.Function;

import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

public class WsoContext {

    private final WebSocketSession session;
    private final ThreadPoolTaskExecutor taskExecutor;
    private final Function<WsoCommonMessage, TextMessage> newMessageFunction;

    public WsoContext(WebSocketSession session, ThreadPoolTaskExecutor taskExecutor,
            Function<WsoCommonMessage, TextMessage> newMessageFunction) {
        this.session = session;
        this.taskExecutor = taskExecutor;
        this.newMessageFunction = newMessageFunction;
    }

    /**
     */
    public void sendMessage(WsoCommonMessage message) {
        if (session.isOpen()) {
            try {
                session.sendMessage(newMessageFunction.apply(message));
            } catch (IOException e) {
                throw new UncheckedWsoException("Error sending Wso message", e);
            }
        }
    }

    /**
     */
    public ThreadPoolTaskExecutor getTaskExecutor() {
        return taskExecutor;
    }
}