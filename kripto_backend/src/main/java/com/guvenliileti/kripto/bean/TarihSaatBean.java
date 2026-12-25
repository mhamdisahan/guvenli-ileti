package com.guvenliileti.kripto.bean;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import com.guvenliileti.kripto.model.output.TarihSaatBeanOutput;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Component
public class TarihSaatBean {
    public TarihSaatBeanOutput getTarihSaat() {
        TarihSaatBeanOutput output = new TarihSaatBeanOutput();

        LocalDateTime now = null;
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd");
        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HHmmss");

        now = LocalDateTime.now();
        String formattedDate = now.format(formatter);
        String formattedTime = now.format(timeFormatter);

        output.setNow(now);
        output.setFormattedDate(Long.parseLong(formattedDate));
        output.setFormattedTime(Long.parseLong(formattedTime));

        return output;
    }
}
