-- 테스트 전용 Entity의 테이블. src/test/resources에 있으므로 테스트 클래스패스에서만 적용되고 운영 jar에는 들어가지 않는다.
-- 버전 없는 repeatable 마이그레이션(R__)이라 src/main의 V{n} 번호와 겹치지 않는다.
-- 이름·COMMENT 규칙은 운영 테이블과 같다(CONVENTIONS.md 12절).

-- common.audit.JpaAuditingTest
CREATE TABLE IF NOT EXISTS test_time_audited_entities (
    id         BIGINT       NOT NULL AUTO_INCREMENT
        COMMENT '테스트 Entity id(대리키)',
    name       VARCHAR(255)
        COMMENT '수정 시각이 바뀌는지 확인하려고 바꾸는 임의 값',
    created_at DATETIME(6)  NOT NULL
        COMMENT '생성 시각(APP_TIME_ZONE 기준). BaseTimeEntity의 JPA Auditing이 채우는지 검증한다',
    updated_at DATETIME(6)  NOT NULL
        COMMENT '수정 시각(APP_TIME_ZONE 기준). BaseTimeEntity의 JPA Auditing이 바꾸는지 검증한다',
    PRIMARY KEY (id)
) COMMENT = '테스트 전용: BaseTimeEntity(생성·수정 시각) Auditing 검증';

CREATE TABLE IF NOT EXISTS test_created_time_audited_entities (
    id         BIGINT       NOT NULL AUTO_INCREMENT
        COMMENT '테스트 Entity id(대리키)',
    name       VARCHAR(255)
        COMMENT '수정해도 생성 시각만 남는지 확인하려고 바꾸는 임의 값',
    created_at DATETIME(6)  NOT NULL
        COMMENT '생성 시각(APP_TIME_ZONE 기준). BaseCreatedTimeEntity의 JPA Auditing이 채우는지 검증한다',
    PRIMARY KEY (id)
) COMMENT = '테스트 전용: BaseCreatedTimeEntity(생성 시각만) Auditing 검증';
