package org.example.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

// DTOs
@Data
@AllArgsConstructor
@NoArgsConstructor
public class TccRequest {
    private String txId;
    private String userId;
    private BigDecimal amount;
}