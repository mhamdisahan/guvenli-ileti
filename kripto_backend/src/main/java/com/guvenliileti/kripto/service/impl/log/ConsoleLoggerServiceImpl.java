package com.guvenliileti.kripto.service.impl.log;

import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import com.guvenliileti.kripto.entity.log.KriptoIslemleriLog;
import com.guvenliileti.kripto.service.LoggerService;

@Service
public class ConsoleLoggerServiceImpl implements LoggerService<String> {

    private static final org.slf4j.Logger logger = LoggerFactory.getLogger(ConsoleLoggerServiceImpl.class);
    @Override
    public void log(String logEntity)
    {
        logger.info("");
    }
}
