package com.bluemoon.dto.maintenance;

import com.bluemoon.enums.TechnicianStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TechnicianResponse {
    private Integer id;
    private String fullName;
    private String specialty;
    private String phone;
    private TechnicianStatus status;
    private Integer userId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
