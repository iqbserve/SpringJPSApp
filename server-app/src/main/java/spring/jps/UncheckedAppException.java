/* Authored by iqbserve.de */
package spring.jps;

/**
 */
public class UncheckedAppException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public UncheckedAppException(String pMsg, Throwable pCause) {
        super(pMsg, pCause);
    }

    public UncheckedAppException(String pMsg) {
        super(pMsg);
    }
}