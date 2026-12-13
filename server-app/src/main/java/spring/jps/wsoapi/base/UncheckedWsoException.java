/* Authored by iqbserve.de */
package spring.jps.wsoapi.base;

/**
 */
public class UncheckedWsoException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public UncheckedWsoException(String msg, Throwable cause) {
        super(msg, cause);
    }

    public UncheckedWsoException(String msg) {
        super(msg);
    }
}
