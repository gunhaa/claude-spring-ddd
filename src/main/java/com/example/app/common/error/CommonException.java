package com.example.app.common.error;

/**
 * 특정 Bounded Context에 속하지 않는 공통 실패(미인증, 권한 없음 등)를 나타내는 예외. {@link DomainException}과 별개이며
 * HTTP 응답 변환은 {@code GlobalExceptionHandler}가 맡는다.
 */
public class CommonException extends RuntimeException {

    private final CommonErrorCode errorCode;

    public CommonException(CommonErrorCode errorCode) {
        super(errorCode.message());
        this.errorCode = errorCode;
    }

    /** 원인 예외가 있을 때 쓴다. 메시지는 {@link CommonErrorCode#message()}이고, 원인은 응답에 나가지 않으며 5xx일 때만 스택과 함께 로그에 남는다. */
    public CommonException(CommonErrorCode errorCode, Throwable cause) {
        super(errorCode.message(), cause);
        this.errorCode = errorCode;
    }

    public CommonErrorCode getErrorCode() {
        return errorCode;
    }
}
