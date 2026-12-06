package com.example.app.common.error;

/**
 * 컨텍스트 예외({@code XxxException})의 공통 상위 클래스. 각 Bounded Context는 이 클래스를 상속한 자기 예외를 던지고, HTTP 응답 변환은
 * {@code GlobalExceptionHandler}가 맡는다.
 */
public abstract class DomainException extends RuntimeException {

    private final ErrorCode errorCode;

    protected DomainException(ErrorCode errorCode) {
        super(errorCode.message());
        this.errorCode = errorCode;
    }

    /** 외부 호출 실패처럼 원인 예외가 있을 때 쓴다. 메시지는 {@link ErrorCode#message()}이고, 원인은 응답에 나가지 않으며 5xx일 때만 스택과 함께 로그에 남는다. */
    protected DomainException(ErrorCode errorCode, Throwable cause) {
        super(errorCode.message(), cause);
        this.errorCode = errorCode;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
