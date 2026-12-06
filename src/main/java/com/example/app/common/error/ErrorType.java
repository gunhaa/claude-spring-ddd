package com.example.app.common.error;

/**
 * 오류의 종류. 도메인은 HTTP를 모르므로 의미만 표현하고, HTTP 상태 코드로의 변환은 웹 계층의
 * {@code GlobalExceptionHandler}가 맡는다.
 */
public enum ErrorType {
    INVALID_INPUT,
    UNAUTHENTICATED,
    FORBIDDEN,
    NOT_FOUND,
    CONFLICT,
    INTERNAL,
    /** 외부 서비스가 일시적으로 요청을 받지 못하는 상태(예: 할당량 초과). */
    UNAVAILABLE,
    /** 외부 서비스 호출이 실패했거나 응답이 올바르지 않음. */
    EXTERNAL_FAILURE
}
