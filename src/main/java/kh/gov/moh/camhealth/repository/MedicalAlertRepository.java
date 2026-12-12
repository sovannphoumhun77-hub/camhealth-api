package kh.gov.moh.camhealth.repository;

import kh.gov.moh.camhealth.model.MedicalAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MedicalAlertRepository extends JpaRepository<MedicalAlert, Long> {
    List<MedicalAlert> findByMemberId(String memberId);
}
