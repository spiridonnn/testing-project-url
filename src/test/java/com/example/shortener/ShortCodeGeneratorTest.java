package com.example.shortener;

import com.example.shortener.service.ShortCodeGenerator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ShortCodeGeneratorTest {

    private final ShortCodeGenerator generator = new ShortCodeGenerator();

    @Test
    void generatesCodeOfRequestedLengthWithAllowedCharacters() {
        String code = generator.generate(10);
        assertThat(code).hasSize(10).matches("[0-9a-zA-Z]+");
    }

    @Test
    void defaultLengthIsSeven() {
        assertThat(generator.generate()).hasSize(ShortCodeGenerator.DEFAULT_LENGTH);
    }
}
