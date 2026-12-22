package com.example.access_control.organization;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record AddMemberRequest(
        @NotBlank @Email String email,
        @NotBlank @Pattern(regexp = "owner|admin|member|viewer") String role
) {
}
