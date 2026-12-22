package com.superhub.manager.net;

public class ApiException extends Exception {
    public final int code;

    public ApiException(int code, String message) {
        super(message);
        this.code = code;
    }

    public boolean isAccess() {
        return code == 401 || code == 403;
    }
}
