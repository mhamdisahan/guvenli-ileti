package com.guvenliileti.kripto.repository.jpa.kripto;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import com.guvenliileti.kripto.entity.kripto.Versiyon;

import java.util.Optional;

@Repository
public interface VersiyonRepository extends JpaRepository<Versiyon, Long> {
    @Query(value = "SELECT CAST(versiyon AS BIGINT) FROM guvenli_ileti.versiyon ORDER BY versiyon DESC LIMIT 1",
            nativeQuery = true)
    Optional<Long> findLatestVersion();
}
