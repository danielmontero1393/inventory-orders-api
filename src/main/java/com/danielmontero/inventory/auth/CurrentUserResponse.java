package com.danielmontero.inventory.auth;

import java.util.List;

public record CurrentUserResponse(String email, List<String> roles) {
}
