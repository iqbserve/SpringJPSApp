/* Authored by iqbserve.de */
package spring.jps.wsoapi.base;

import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import spring.jps.JsonTool;

/**
 * Central WebSocket handler for receiving messages and app related processor
 * dispatching.
 */
@Component
public class WebSocketHandler extends TextWebSocketHandler {

    private static final Logger LOG = LoggerFactory.getLogger(WebSocketHandler.class);

    private final JsonTool json;
    private final ThreadPoolTaskExecutor taskExecutor;

    private Set<WsoMessageProcessor> messageProcessors = new CopyOnWriteArraySet<>();

    public WebSocketHandler(JsonTool jsonTool, ThreadPoolTaskExecutor wsoTaskExecutor) {
        this.json = jsonTool;
        this.taskExecutor = wsoTaskExecutor;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        WebSocketSession concurrentSession = new ConcurrentWebSocketSessionDecorator(session, 2000, 4096);
        WsoContext wsoCtx = new WsoContext(concurrentSession, taskExecutor, this::newMessage);
        session.getAttributes().put("wsoContext", wsoCtx);

        wsoCtx.sendMessage(new WsoCommonMessage().setGlobalReference()
                .setSuccess("WebSocket connection established."));
        LOG.info("WebSocket connection established: [{}]", session.getId());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        WsoCommonMessage wsoRequest = parseRequestMessage(message);
        WsoMessageProcessor processor = findResponsibleProcessorFor(wsoRequest);
        WsoContext wsoCtx = (WsoContext) session.getAttributes().get("wsoContext");

        if (processor != null) {
            processor.processWsoMessage(wsoRequest, wsoCtx);
        } else {
            String errorText = String.format("No WsoMessageProcessor found for message: %s, %s",
                    wsoRequest.getCommand(), wsoRequest.getFunctionModule());
            LOG.warn(errorText);
            wsoRequest.setError(errorText);
            wsoCtx.sendMessage(wsoRequest);
        }
    }

    /**
     */
    public void addMessageProcessor(WsoMessageProcessor processor) {
        messageProcessors.add(processor);
    }

    /**
     */
    protected WsoMessageProcessor findResponsibleProcessorFor(WsoCommonMessage message) {
        for (WsoMessageProcessor processor : messageProcessors) {
            if (processor.isResponsibleFor(message)) {
                return processor;
            }
        }
        return null;
    }

    /**
     */
    protected TextMessage newMessage(WsoCommonMessage message) {
        return new TextMessage(json.toString(message));
    }

    /**
     * Parse the incoming message
     */
    protected WsoCommonMessage parseRequestMessage(TextMessage message) {
        return json.toObject(message.getPayload().trim(), WsoCommonMessage.class);
    }
}