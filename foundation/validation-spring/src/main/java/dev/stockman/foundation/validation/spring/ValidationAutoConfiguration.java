package dev.stockman.foundation.validation.spring;

import dev.stockman.foundation.validation.core.Validator;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
@ConditionalOnClass(jakarta.validation.Validator.class)
public class ValidationAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public Validator springValidator(jakarta.validation.Validator validator) {
        return new SpringValidator(validator);
    }
}
