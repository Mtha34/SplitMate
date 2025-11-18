package com.DemoProjects.SplitMate.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class CreateGroupRequest {
    @NotBlank
    @Size(min = 3, max = 100)
    private String name;

    private String description;

    @NotNull
    private Long createdBy;

    @NotEmpty
    private List<Long> memberIds;
}