package com.guvenliileti.kripto.model.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.guvenliileti.kripto.model.viewmodel.mevcutKriptoKayit.MevcutKriptoKayitListViewModel;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class GeneralResponseForMevcutKriptoKayitlar extends GeneralResponse{
    MevcutKriptoKayitListViewModel mevcutKriptoKayitListViewModel;
}
