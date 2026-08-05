/* Authored by iqbserve.de */
package spring.jps.wsoapi;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import spring.jps.HelperTool;
import spring.jps.comp.JavaScriptProvider;
import spring.jps.comp.JavaScriptProvider.JSCallContext;
import spring.jps.wsoapi.base.WsoCommonMessage;
import spring.jps.wsoapi.base.WsoContext;
import spring.jps.wsoapi.base.WsoMessageProcessor;

/**
 * Wso Processor for "runjs" commands.
 */
public class RunJavaScriptProcessor implements WsoMessageProcessor {

    private static final Logger LOG = LoggerFactory.getLogger(RunJavaScriptProcessor.class);
    private static final HelperTool Tool = HelperTool.Instance;

    private final Optional<JavaScriptProvider> javaScript;

    public RunJavaScriptProcessor(Optional<JavaScriptProvider> javaScript) {
        this.javaScript = javaScript;
    }

    @Override
    public boolean isResponsibleFor(WsoCommonMessage message) {
        return "runjs".equals(message.getCommand());
    }

    @Override
    public void processWsoMessage(WsoCommonMessage request, WsoContext context) {
        context.getTaskExecutor().execute(() -> {
            WsoCommonMessage responseMsg = new WsoCommonMessage(request.getReference());
            if (javaScript.isPresent()) {
                try {
                    WsoCommonMessage outputMsg = new WsoCommonMessage(request.getReference());
                    JSCallContext jsCallCtx = new JSCallContext((String output) -> {
                        outputMsg.setBodydata(output);
                        context.sendMessage(outputMsg);
                    });

                    javaScript.get().run(jsCallCtx,
                            request.getFunctionModule(),
                            Tool.parseArgsFrom(request.getArgsSrc(), request.getAttachments()));

                    responseMsg.setSuccess("JavaScript run done");
                } catch (Exception e) {
                    String errorText = String.format("ERROR running js command [%s] [%s] [%s]", request.getCommand(),
                            request.getFunctionModule(), Tool.getStackTraceFrom(e));
                    LOG.error(errorText);
                    responseMsg.setError(errorText);
                } finally {
                    context.sendMessage(responseMsg);
                }
            } else {
                String errorText = String.format("No JavaScriptProvider available");
                LOG.error(errorText);
                responseMsg.setError(errorText);
                context.sendMessage(responseMsg);
            }
        });
    }
}
