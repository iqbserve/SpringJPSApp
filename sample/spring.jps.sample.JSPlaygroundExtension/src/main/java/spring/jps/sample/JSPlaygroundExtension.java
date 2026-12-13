/* Authored by iqbserve.de */
package spring.jps.sample;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import spring.jps.comp.ExtensionHandler.ExtensionInstanceContext;
import spring.jps.comp.ExtensionHandler.ExtensionInstanceContext.WebServiceProcessor;
import spring.jps.webapi.WebServiceRegistry.WebContentProducerEndpoint;
import spring.jps.webapi.WebServiceRegistry.WebServiceEndpoint;

/**
 */
public class JSPlaygroundExtension {
    protected static final String StatusOk = "ok";
    protected static final String StatusError = "error";

    protected static final String apiRoot = "${jps.webservice.url.root}/service/";

    protected ExtensionInstanceContext ctx;
    protected WebServiceProcessor<PlaygroundRequest, PlaygroundResponse> wsp;

    protected Map<String, PlaygroundRequest> contentBuffer = new HashMap<>();

    public JSPlaygroundExtension(ExtensionInstanceContext ctx) throws IOException {
        this.ctx = ctx;
        this.wsp = new WebServiceProcessor<>(ctx.getJsonTool(),
                PlaygroundRequest.class,
                PlaygroundResponse::new,
                PlaygroundResponse::setStatusError);
    }

    /********************************************************************************/
    /* API */
    /********************************************************************************/
    /**
     */
    @WebServiceEndpoint(path = apiRoot + "upload-playground-content")
    public String uploadPlaygroundScript(String jsonRequest) {
        return wsp.doProcessing(jsonRequest, (request, response) -> {

            contentBuffer.put(request.getContentId(), request);
            return response.setStatusOk();
        });
    }

    @WebContentProducerEndpoint(path = "/vres/playground/playground-run-code.mjs", contentType = "text/javascript", cache = false)
    public String getBufferedScript(Map<String, String> params) {
        PlaygroundRequest request = contentBuffer.remove(params.get("id"));
        String script = "";

        if (request != null) {
            script = request.getContent().get("mjs");
        }

        return script;
    }

    /********************************************************************************/
    /********************************************************************************/

    /********************************************************************************/
    /* DATA TYPES */
    /********************************************************************************/
    /**
     */
    public static class PlaygroundRequest {
        private String clientId = "";
        private String contentId = "";
        private boolean keep = false;

        private Map<String, String> content = new HashMap<>();

        public String getClientId() {
            return clientId;
        }

        public String getContentId() {
            return contentId;
        }

        public Map<String, String> getContent() {
            return content;
        }

        public boolean isKeep() {
            return keep;
        }
    }

    /**
     */
    public static class PlaygroundResponse {
        protected String status = "";
        protected String error = "";

        private PlaygroundResponse setStatus(String status) {
            this.status = status;
            return this;
        }

        public PlaygroundResponse setStatusOk() {
            return setStatus(StatusOk);
        }

        public PlaygroundResponse setStatusError(String errorMsg) {
            this.error = errorMsg;
            return setStatus(StatusError);
        }
    }
}
