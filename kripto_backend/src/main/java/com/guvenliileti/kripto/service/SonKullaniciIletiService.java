package com.guvenliileti.kripto.service;

import com.guvenliileti.kripto.model.request.IletiRequest;
import com.guvenliileti.kripto.model.request.KullaniciBilgiAlici;
import com.guvenliileti.kripto.model.response.GeneralResponse;

public interface SonKullaniciIletiService {
    GeneralResponse iletiGonder(IletiRequest req) throws Exception;
}
