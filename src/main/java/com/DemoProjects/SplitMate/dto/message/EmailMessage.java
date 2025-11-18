package com.DemoProjects.SplitMate.dto.message;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * Generic email message
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmailMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    private String to;
    private String subject;
    private String body;
    private EmailType emailType; // HTML or PLAIN_TEXT
    private Map<String, Object> templateData; // For email templates
    private LocalDateTime timestamp;

    public enum EmailType {
        PLAIN_TEXT,
        HTML
    }
}