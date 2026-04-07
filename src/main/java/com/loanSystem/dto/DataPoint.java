package com.loanSystem.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DataPoint {
    private String label;
    private Double value;
}
