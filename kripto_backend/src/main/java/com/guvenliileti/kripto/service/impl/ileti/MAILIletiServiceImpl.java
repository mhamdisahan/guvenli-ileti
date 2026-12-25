package com.guvenliileti.kripto.service.impl.ileti;

import org.springframework.stereotype.Service;
import com.guvenliileti.kripto.model.request.IletiRequest;
import com.guvenliileti.kripto.model.request.KullaniciBilgiAlici;
import com.guvenliileti.kripto.model.response.GeneralResponse;
import com.guvenliileti.kripto.service.SonKullaniciIletiService;

@Service
public class MAILIletiServiceImpl implements SonKullaniciIletiService {

    @Override
    public GeneralResponse iletiGonder(IletiRequest req) {
        GeneralResponse generalResponse = new GeneralResponse();
        System.out.println(""); //kullanicibilgi ile ilgil alanlar alınıp MAIL gönderilecek
        return generalResponse;
    }
}
