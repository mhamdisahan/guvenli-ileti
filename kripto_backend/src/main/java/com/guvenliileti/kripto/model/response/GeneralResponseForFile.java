package com.guvenliileti.kripto.model.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class GeneralResponseForFile extends GeneralResponse{
    String fileExtension;
    Long dosyaIndirilebilir;
}
