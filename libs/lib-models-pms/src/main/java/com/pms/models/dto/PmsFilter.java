package com.pms.models.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Sort;

/** Paging and sorting parameters shared by all list endpoints. */
@Data
@NoArgsConstructor
public class PmsFilter {
    public static final int MAX_PAGE_SIZE = 100;

    @Schema(description = "Zero-base page index (0..N)",
            name = "pageNumber",
            requiredMode = Schema.RequiredMode.REQUIRED,
            example = "0")
    @Min(value = 0, message = "Page number cannot be negative")
    private Integer pageNumber = 0;

    @Schema(description = "Number of records per page",
            name = "pageSize",
            requiredMode = Schema.RequiredMode.REQUIRED,
            example = "10")
    @Min(value = 1, message = "Page size must be at least 1")
    @Max(value = MAX_PAGE_SIZE, message = "Page size cannot exceed " + MAX_PAGE_SIZE)
    private Integer pageSize = 10;

    private Sort.Direction sortDirection = Sort.Direction.ASC;
    private String sortBy = "name";
}