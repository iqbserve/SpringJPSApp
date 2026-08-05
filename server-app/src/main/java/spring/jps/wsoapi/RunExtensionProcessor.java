/* Authored by iqbserve.de */
package spring.jps.wsoapi;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import spring.jps.HelperTool;
import spring.jps.comp.ExtensionHandler;
import spring.jps.comp.ExtensionHandler.ExtensionCallContext;
import spring.jps.wsoapi.base.WsoCommonMessage;
import spring.jps.wsoapi.base.WsoContext;
import spring.jps.wsoapi.base.WsoMessageProcessor;

/**
 * Wso Processor for "runext" commands.
 */
public class RunExtensionProcessor implements WsoMessageProcessor {

    private static final Logger LOG = LoggerFactory.getLogger(RunExtensionProcessor.class);
    private static final HelperTool Tool = HelperTool.Instance;

    private final Optional<ExtensionHandler> extensionHandler;

    public RunExtensionProcessor(Optional<ExtensionHandler> pExtensionHandler) {
        this.extensionHandler = pExtensionHandler;
    }

    @Override
    public boolean isResponsibleFor(WsoCommonMessage message) {
        return "runext".equals(message.getCommand());
    }

    @Override
    public void processWsoMessage(WsoCommonMessage request, WsoContext context) {
        context.getTaskExecutor().execute(() -> {
            WsoCommonMessage responseMsg = new WsoCommonMessage(request.getReference());
            if (extensionHandler.isPresent()) {
                try {
                    WsoCommonMessage outputMsg = new WsoCommonMessage(request.getReference());
                    ExtensionCallContext lExtCallCtx = new ExtensionCallContext((String output) -> {
                        outputMsg.setBodydata(output);
                        context.sendMessage(outputMsg);
                    });

                    String returnValue = extensionHandler.get().run(lExtCallCtx,
                            request.getFunctionModule(),
                            (Object[]) Tool.parseArgsFrom(request.getArgsSrc(), request.getAttachments()));

                    responseMsg.setSuccess(returnValue);
                } catch (Exception e) {
                    String errorText = String.format("ERROR running extension command [%s] [%s] [%s]",
                            request.getCommand(),
                            request.getFunctionModule(), Tool.getStackTraceFrom(e));
                    LOG.error(errorText);
                    responseMsg.setError(errorText);
                } finally {
                    context.sendMessage(responseMsg);
                }
            } else {
                String errorText = String.format("No ExtensionHandler available");
                LOG.error(errorText);
                responseMsg.setError(errorText);
                context.sendMessage(responseMsg);
            }
        });
    }
}
