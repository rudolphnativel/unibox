package com.unibox.auth.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.unibox.auth.dto.request.RegisterRequest;
import com.unibox.auth.dto.response.UserResponse;
import com.unibox.auth.entity.User;

import org.junit.jupiter.api.Test;

import java.lang.reflect.RecordComponent;
import java.util.Arrays;

class UserMapperTest {

    private final UserMapper mapper = new UserMapperImpl();

    @Test
    void normalisesTheEmailAndNeverCopiesThePassword() {
        User user = mapper.toEntity(new RegisterRequest("  Jane@Example.COM ", "secret-password"));

        assertThat(user.getEmail()).isEqualTo("jane@example.com");
        assertThat(user.getPasswordHash()).isNull();
    }

    @Test
    void responseExposesNoCredential() {
        assertThat(Arrays.stream(UserResponse.class.getRecordComponents()))
                .extracting(RecordComponent::getName)
                .containsExactly("id", "email", "createdAt");
    }

    @Test
    void mapsAUserToItsResponse() {
        User user = new User();
        user.setEmail("jane@example.com");
        user.setPasswordHash("hash");

        UserResponse response = mapper.toResponse(user);

        assertThat(response.email()).isEqualTo("jane@example.com");
    }
}
