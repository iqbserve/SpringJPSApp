/* Authored by iqbserve.de */
package spring.jps;

/**
 */
public class UncheckedAppException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public UncheckedAppException(String msg, Throwable cause) {
        super(msg, cause);
    }

    public UncheckedAppException(String msg) {
        super(msg);
    }
}