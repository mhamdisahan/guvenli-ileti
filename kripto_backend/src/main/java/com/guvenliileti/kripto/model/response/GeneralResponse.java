package com.guvenliileti.kripto.model.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class GeneralResponse {
    boolean boolValue;
    String responseMessage;
    String anahtar1;
    String anahtar2;
}
