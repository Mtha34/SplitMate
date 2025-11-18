package com.DemoProjects.SplitMate.dto.response;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class GroupResponse {
    private Long id;
    private String name;
    private String description;
    private String createdByName;
    private LocalDateTime createdAt;
    private List<MemberInfo> members;

    @Data
    public static class MemberInfo {
        private Long userId;
        private String name;
        private String email;
    }
}