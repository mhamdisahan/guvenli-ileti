package com.guvenliileti.kripto.model.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class IletiRequest {
    private Long telefonNo;
    private String smsText;
}
