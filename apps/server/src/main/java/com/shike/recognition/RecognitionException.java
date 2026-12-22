package com.shike.recognition;

public class RecognitionException extends RuntimeException {

    private final String code;

    public RecognitionException(String code, String message) {
        super(message);
        this.code = code;
    }

    public RecognitionException(String code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
