package kh.gov.moh.camhealth.repository;

import kh.gov.moh.camhealth.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MedicalRecordRepository extends JpaRepository<MedicalRecord, Long> {
    List<MedicalRecord> findByMemberIdOrderByIdDesc(String memberId);
}
