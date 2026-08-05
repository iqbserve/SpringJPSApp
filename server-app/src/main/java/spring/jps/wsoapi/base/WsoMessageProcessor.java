/* Authored by iqbserve.de */
package spring.jps.wsoapi.base;

public interface WsoMessageProcessor {

    /**
     */
    public boolean isResponsibleFor(WsoCommonMessage message);

    /**
     */
    public void processWsoMessage(WsoCommonMessage message, WsoContext context);
}
