package com.guvenliileti.kripto.repository.jpa.kripto;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.guvenliileti.kripto.entity.log.KriptoIslemleriLog;

@Repository
public interface KriptoIslemleriLogRepository extends JpaRepository<KriptoIslemleriLog, Long> {
}
