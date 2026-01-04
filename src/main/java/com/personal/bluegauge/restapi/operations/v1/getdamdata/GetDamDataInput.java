package com.personal.bluegauge.restapi.operations.v1.getdamdata;

import com.personal.bluegauge.restapi.base.ProcessorInput;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDate;
import java.util.List;

@Getter
@Builder
@AllArgsConstructor
public class GetDamDataInput implements ProcessorInput {

    @NotEmpty
    private List<@NotBlank String> damName;

    @NotNull
    private LocalDate startDate;

    @NotNull
    private LocalDate endDate;
}
