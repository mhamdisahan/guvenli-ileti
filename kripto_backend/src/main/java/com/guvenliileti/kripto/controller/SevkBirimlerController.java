package com.guvenliileti.kripto.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.guvenliileti.kripto.service.SevkBirimlerService;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("kripto/sevk/birimler")
public class SevkBirimlerController {

    @Autowired
    private SevkBirimlerService sevkBirimlerService;
    @GetMapping("/birim")
    public List<String> getSevkBirimlerBirim() {
        List<String> dataList = new ArrayList<String>();
        dataList = sevkBirimlerService.getSevkBirimlerBirim();
        return dataList;
    }

    @GetMapping("/unvan")
    public List<String> getSevkBirimlerUnvan(@RequestParam("birim") int birim) {
        List<String> dataList = new ArrayList<String>();
        dataList = sevkBirimlerService.getSevkBirimlerUnvan(birim);
        return dataList;
    }
}
