package com.hospital.optimizer.audit;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "audit_logs",
       indexes = {
           @Index(name = "idx_audit_user",    columnList = "username"),
           @Index(name = "idx_audit_action",  columnList = "action"),
           @Index(name = "idx_audit_created", columnList = "created_at")
       })
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String username;

    @Column(nullable = false, length = 100)
    @Enumerated(EnumType.STRING)
    private AuditAction action;

    @Column(length = 500)
    private String details;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "user_agent", length = 255)
    private String userAgent;

    @Column(name = "created_at", nullable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    public enum AuditAction {
        USER_REGISTER, USER_LOGIN, USER_LOGOUT, USER_PASSWORD_CHANGE,
        RECOMMENDATION_GENERATED, HOSPITAL_VIEWED, HOSPITAL_COMPARED,
        REPORT_EXPORTED, ADMIN_HOSPITAL_CREATED, ADMIN_HOSPITAL_UPDATED,
        ADMIN_HOSPITAL_DELETED, ADMIN_TREATMENT_CREATED
    }
}
