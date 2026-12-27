package com.gdxstudio.runtime;

/** Error claro de formato, validación o carga de un .ui.json. */
public class UiException extends RuntimeException {
    public UiException(String message) {
        super(message);
    }

    public UiException(String message, Throwable cause) {
        super(message, cause);
    }
}
