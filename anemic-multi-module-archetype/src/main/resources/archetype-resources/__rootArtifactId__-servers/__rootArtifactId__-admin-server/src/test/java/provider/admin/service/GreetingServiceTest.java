package ${package}.provider.admin.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ${package}.common.BusinessException;
import org.junit.jupiter.api.Test;

class GreetingServiceTest {
    private final GreetingService service = new GreetingService();

    @Test
    void surroundingWhitespaceIsNormalized() {
        assertThat(service.greet(" Alice ")).isEqualTo("Hello, Alice");
    }

    @Test
    void reservedNameProducesBusinessRejection() {
        assertThatThrownBy(() -> service.greet("SYSTEM"))
                .isInstanceOfSatisfying(
                        BusinessException.class,
                        error -> assertThat(error.getCode()).isEqualTo("NAME_RESERVED"));
    }
}
