package com.capvedu.dto;

import java.util.List;

public record CreateSubjectRequest(String nombre, String descripcion, List<Long> nivelIds) {}
