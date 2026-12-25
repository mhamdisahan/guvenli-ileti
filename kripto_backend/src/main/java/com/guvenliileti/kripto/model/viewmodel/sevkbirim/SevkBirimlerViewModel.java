package com.guvenliileti.kripto.model.viewmodel.sevkbirim;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.guvenliileti.kripto.entity.sevkbirim.SevkBirimleriUnvan;

import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Data
public class SevkBirimlerViewModel {
    private List<SevkBirimleriUnvan> sevkBirimleri;
}
