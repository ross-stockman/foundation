package dev.stockman.foundation.validation.spring;

import dev.stockman.foundation.validation.core.ValidationResult;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class SpringValidatorTest {

    @Autowired
    private SpringValidator springValidator;

    @Test
    @DisplayName("It should validate correctly when name is missing")
    void shouldValidateCorrectly() {
        TestBean bean = new TestBean("");
        ValidationResult result = springValidator.validate(bean);

        assertThat(result.isValid()).isFalse();
        assertThat(result.violations()).isNotEmpty();
        assertThat(result.violations()).first().extracting("property").isEqualTo("name");
    }

    @Test
    @DisplayName("It should be valid when name is provided")
    void shouldBeValid() {
        TestBean bean = new TestBean("John");
        ValidationResult result = springValidator.validate(bean);

        assertThat(result.isValid()).isTrue();
    }

    @Test
    @DisplayName("It should handle null bean correctly")
    void shouldHandleNullBean() {
        ValidationResult result = springValidator.validate(null);

        assertThat(result.isValid()).isTrue();
        assertThat(result.violations()).isEmpty();
    }

    record TestBean(@NotBlank String name) {}
}
