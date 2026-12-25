package com.guvenliileti.kripto.service.impl.log;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.guvenliileti.kripto.entity.log.KriptoIslemleriLog;
import com.guvenliileti.kripto.repository.jpa.kripto.KriptoIslemleriLogRepository;
import com.guvenliileti.kripto.service.LoggerService;

@Service
public class DBLoggerServiceImpl implements LoggerService<KriptoIslemleriLog> {

    @Autowired
    private KriptoIslemleriLogRepository kriptoIslemleriLogRepository;

    @Override
    public void log(KriptoIslemleriLog logEntity) {
        kriptoIslemleriLogRepository.save(logEntity);
    }
}
