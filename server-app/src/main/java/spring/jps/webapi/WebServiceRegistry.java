/* Authored by iqbserve.de */
package spring.jps.webapi;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.http.CacheControl;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.mvc.WebContentInterceptor;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

@Service
public class WebServiceRegistry {

    private final RequestMappingHandlerMapping handlerMapping;
    private final WebContentInterceptor webContentInterceptor;

    public WebServiceRegistry(RequestMappingHandlerMapping handlerMapping,
            WebContentInterceptor webContentInterceptor) {
        this.handlerMapping = handlerMapping;
        this.webContentInterceptor = webContentInterceptor;
    }

    /**
     */
    public void registerProducerEndpoint(String urlPath, WebContentProducerEndpoint def,
            AbstractWebServiceCartridge cartridge) {
        RequestMethod method = RequestMethod.GET;

        RequestMappingInfo mappingInfo = RequestMappingInfo
                .paths(urlPath)
                .methods(method)
                .produces(def.contentType())
                .options(handlerMapping.getBuilderConfiguration())
                .build();

        handlerMapping.registerMapping(mappingInfo, cartridge, cartridge.getInvokationMethod());

        if (!def.cache()) {
            webContentInterceptor.addCacheMapping(CacheControl.noStore().mustRevalidate(), urlPath);
        }
    }

    /**
     */
    public void registerServiceEndpoint(String urlPath, WebServiceEndpoint def, AbstractWebServiceCartridge cartridge) {
        RequestMethod method = null;
        if (def.method().equalsIgnoreCase("POST")) {
            method = RequestMethod.POST;
        } else if (def.method().equalsIgnoreCase("GET")) {
            method = RequestMethod.GET;
        } else {
            throw new IllegalArgumentException("Unsupported HTTP method: " + def.method());
        }

        RequestMappingInfo mappingInfo = RequestMappingInfo
                .paths(urlPath)
                .methods(method)
                .options(handlerMapping.getBuilderConfiguration())
                .build();

        handlerMapping.registerMapping(mappingInfo, cartridge, cartridge.getInvokationMethod());
    }

    /**
     */
    public static class UncheckedWebServiceException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public UncheckedWebServiceException(String pMsg) {
            super(pMsg);
        }

        public UncheckedWebServiceException(String pMsg, Throwable pCause) {
            super(pMsg, pCause);
        }
    }

    /**
     */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.METHOD)
    public static @interface WebServiceEndpoint {
        public String path() default "/";

        public String method() default "POST";

        public String contentType() default "application/json";
    }

    /**
     */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.METHOD)
    public static @interface WebContentProducerEndpoint {
        public String path();

        public String contentType() default "text/plain";

        public boolean cache() default false;
    }
}
