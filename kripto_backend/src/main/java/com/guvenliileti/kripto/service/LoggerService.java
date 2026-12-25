package com.guvenliileti.kripto.service;

import com.guvenliileti.kripto.entity.log.KriptoIslemleriLog;

public interface LoggerService<T> {
    void log(T data);

}
