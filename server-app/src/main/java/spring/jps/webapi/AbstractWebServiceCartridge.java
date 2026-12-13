/* Authored by iqbserve.de */
package spring.jps.webapi;

import java.lang.reflect.Method;
import java.util.Map;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import spring.jps.webapi.WebServiceRegistry.UncheckedWebServiceException;

public abstract class AbstractWebServiceCartridge {

    private Method serviceInvokationMethod;

    protected AbstractWebServiceCartridge() {
        try {
            serviceInvokationMethod = getClass().getMethod("invokeService", Map.class, String.class);
        } catch (NoSuchMethodException e) {
            throw new UncheckedWebServiceException("Creating web service cartridge failed", e);
        }
    }

    @ResponseBody
    public String invokeService(@RequestParam Map<String, String> params,
            @RequestBody(required = false) String body) {

        Object arg = null;
        try {
            if (getArgumentTypes()[0] == String.class) {
                arg = body;
            } else if (getArgumentTypes()[0] == Map.class) {
                arg = params;
            }
            return (String) invoke(arg);
        } catch (Exception e) {
            throw new UncheckedWebServiceException("Web service invokation failed", e);
        }
    }

    @ResponseBody
    public String invokeProducer(@RequestParam Map<String, String> params) {

        try {
            return (String) invoke(params);
        } catch (Exception e) {
            throw new UncheckedWebServiceException("Content producer invokation failed", e);
        }
    }

    public Method getInvokationMethod() {
        return serviceInvokationMethod;
    }

    protected abstract Class<?>[] getArgumentTypes();

    public abstract Object invoke(Object... args) throws Exception;
}
