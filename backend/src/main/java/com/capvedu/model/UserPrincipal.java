package com.capvedu.model;

public record UserPrincipal(long userId, String email, String displayName, Role role) {}
