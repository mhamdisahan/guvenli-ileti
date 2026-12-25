package com.guvenliileti.kripto.model.viewmodel.mevcutKriptoKayit;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Data
public class MevcutKriptoKayitListViewModel {
    private List<String> okunmamisKayitlar;
    private List<String> dahaOnceOkunmusKayitlar;
}
