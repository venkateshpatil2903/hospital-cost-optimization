package com.hospital.optimizer.dto;

import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PatientRequestDTO {

    @NotBlank(message = "Full name is required")
    @Size(min = 2, max = 100)
    private String fullName;

    @NotNull(message = "Age is required")
    @Min(1) @Max(120)
    private Integer age;

    @NotBlank(message = "City is required")
    private String city;

    @NotBlank(message = "Treatment type is required")
    private String treatmentType;

    private String insuranceProvider;   // optional

    @NotNull(message = "Budget is required")
    @DecimalMin(value = "1.0", message = "Budget must be positive")
    private BigDecimal budget;
}
