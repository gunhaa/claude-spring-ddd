package com.example.app.common.error;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CommonExceptionTest {

    @Test
    @DisplayName("공통 오류 코드만 주면 오류 코드의 기본 메시지를 쓰고 원인은 없다")
    void constructor_withErrorCode_usesDefaultMessage() {
        // given
        CommonErrorCode code = CommonErrorCode.RESOURCE_NOT_FOUND;

        // when
        CommonException ex = new CommonException(code);

        // then
        CommonErrorCode actual = ex.getErrorCode();
        assertThat(actual).isEqualTo(code);
        assertThat(ex.getMessage()).isEqualTo(code.message());
        assertThat(ex.getCause()).isNull();
    }

    @Test
    @DisplayName("원인을 주면 오류 코드의 기본 메시지를 쓰고 원인을 보존한다")
    void constructor_withCause_usesDefaultMessageAndKeepsCause() {
        // given
        CommonErrorCode code = CommonErrorCode.INTERNAL_ERROR;
        IllegalStateException cause = new IllegalStateException("원인");

        // when
        CommonException ex = new CommonException(code, cause);

        // then
        assertThat(ex.getErrorCode()).isEqualTo(code);
        assertThat(ex.getMessage()).isEqualTo(code.message());
        assertThat(ex.getCause()).isSameAs(cause);
    }

    @Test
    @DisplayName("CommonException은 DomainException이 아닌 RuntimeException이고 상속할 수 있으며 생성자는 모두 public이다")
    void commonException_isExtendableRuntimeExceptionWithPublicConstructors() {
        // given
        Class<CommonException> type = CommonException.class;

        // when
        Constructor<?>[] constructors = type.getDeclaredConstructors();

        // then
        assertThat(RuntimeException.class).isAssignableFrom(type);
        assertThat(DomainException.class.isAssignableFrom(type)).isFalse();
        assertThat(Modifier.isAbstract(type.getModifiers())).isFalse();
        assertThat(Modifier.isFinal(type.getModifiers())).isFalse();
        assertThat(constructors).hasSize(2);
        assertThat(constructors).allMatch(c -> Modifier.isPublic(c.getModifiers()));
    }

    @Test
    @DisplayName("미인증·권한 없음 공통 오류 코드는 같은 이름의 ErrorType이다")
    void commonErrorCode_authFailures_haveMatchingType() {
        assertThat(CommonErrorCode.UNAUTHENTICATED.type()).isEqualTo(ErrorType.UNAUTHENTICATED);
        assertThat(CommonErrorCode.FORBIDDEN.type()).isEqualTo(ErrorType.FORBIDDEN);
    }

    @Test
    @DisplayName("공통 오류 코드의 code는 enum 상수 이름이다")
    void commonErrorCode_code_isEnumName() {
        assertThat(CommonErrorCode.INVALID_INPUT.code()).isEqualTo("INVALID_INPUT");
    }
}
