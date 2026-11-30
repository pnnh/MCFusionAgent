package pnnh.mcfusionagent.rpc;

/** Maps to an RPC error envelope (not an HTTP transport failure). */
public final class RpcException extends RuntimeException {
    private final String code;

    public RpcException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
