/* Authored by iqbserve.de */
package spring.jps.wsoapi.base;

/**
 */
public class UncheckedWsoException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public UncheckedWsoException(String pMsg, Throwable pCause) {
        super(pMsg, pCause);
    }

    public UncheckedWsoException(String pMsg) {
        super(pMsg);
    }
}
