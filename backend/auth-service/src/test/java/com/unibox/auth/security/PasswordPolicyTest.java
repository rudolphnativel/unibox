package com.unibox.auth.security;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.unibox.auth.exception.WeakPasswordException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PasswordPolicyTest {

    private final PasswordPolicy policy = new PasswordPolicy();

    @Test
    void acceptsALongUncommonPassword() {
        assertThatCode(() -> policy.check("violet-harbour-lantern-42", "jane@example.com"))
                .doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(strings = {"short", "elevenchars"})
    void rejectsPasswordsUnderTwelveCharacters(String password) {
        assertThatThrownBy(() -> policy.check(password, "jane@example.com"))
                .isInstanceOf(WeakPasswordException.class);
    }

    @Test
    void rejectsPasswordsOverTheMaximumLength() {
        assertThatThrownBy(() -> policy.check("a".repeat(129), "jane@example.com"))
                .isInstanceOf(WeakPasswordException.class);
    }

    @Test
    void rejectsCommonPasswordsWhateverTheCase() {
        assertThatThrownBy(() -> policy.check("Password1234", "jane@example.com"))
                .isInstanceOf(WeakPasswordException.class)
                .hasMessageContaining("too common");
    }

    @Test
    void rejectsPasswordsContainingTheEmailLocalPart() {
        assertThatThrownBy(() -> policy.check("my-name-is-janedoe!", "janedoe@example.com"))
                .isInstanceOf(WeakPasswordException.class)
                .hasMessageContaining("email");
    }
}
