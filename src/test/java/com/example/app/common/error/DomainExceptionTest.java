package com.example.app.common.error;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DomainExceptionTest {

    @Test
    @DisplayName("오류 코드만 주면 오류 코드의 기본 메시지를 쓰고 원인은 없다")
    void constructor_withErrorCode_usesDefaultMessage() {
        // given
        TestErrorCode code = TestErrorCode.TEST_NOT_FOUND;

        // when
        DomainException ex = new TestDomainException(code);

        // then
        assertThat(ex.getErrorCode()).isEqualTo(code);
        assertThat(ex.getMessage()).isEqualTo(code.message());
        assertThat(ex.getCause()).isNull();
    }

    @Test
    @DisplayName("원인을 주면 오류 코드의 기본 메시지를 쓰고 원인을 보존한다")
    void constructor_withCause_usesDefaultMessageAndKeepsCause() {
        // given
        TestErrorCode code = TestErrorCode.TEST_FAILURE;
        IllegalStateException cause = new IllegalStateException("원인");

        // when
        DomainException ex = new TestDomainException(code, cause);

        // then
        assertThat(ex.getErrorCode()).isEqualTo(code);
        assertThat(ex.getMessage()).isEqualTo(code.message());
        assertThat(ex.getCause()).isSameAs(cause);
    }

    @Test
    @DisplayName("DomainException은 RuntimeException을 상속한 추상 클래스이고 생성자는 모두 protected다")
    void domainException_isAbstractRuntimeExceptionWithProtectedConstructors() {
        // given
        Class<DomainException> type = DomainException.class;

        // when
        Constructor<?>[] constructors = type.getDeclaredConstructors();

        // then
        assertThat(Modifier.isAbstract(type.getModifiers())).isTrue();
        assertThat(RuntimeException.class).isAssignableFrom(type);
        assertThat(constructors).hasSize(2);
        assertThat(constructors).allMatch(c -> Modifier.isProtected(c.getModifiers()));
    }

    private static final class TestDomainException extends DomainException {

        TestDomainException(ErrorCode errorCode) {
            super(errorCode);
        }

        TestDomainException(ErrorCode errorCode, Throwable cause) {
            super(errorCode, cause);
        }
    }

    private enum TestErrorCode implements ErrorCode {
        TEST_NOT_FOUND(ErrorType.NOT_FOUND, "테스트 리소스를 찾을 수 없습니다."),
        TEST_FAILURE(ErrorType.INTERNAL, "테스트 내부 처리가 실패했습니다.");

        private final ErrorType type;
        private final String message;

        TestErrorCode(ErrorType type, String message) {
            this.type = type;
            this.message = message;
        }

        @Override
        public String code() {
            return name();
        }

        @Override
        public ErrorType type() {
            return type;
        }

        @Override
        public String message() {
            return message;
        }
    }
}
