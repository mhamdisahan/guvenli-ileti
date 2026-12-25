package com.guvenliileti.kripto.model.output;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;

import java.time.LocalDateTime;

@Data
@RequiredArgsConstructor
public class TarihSaatBeanOutput {
    LocalDateTime now;
    Long formattedDate;
    Long formattedTime;
}
