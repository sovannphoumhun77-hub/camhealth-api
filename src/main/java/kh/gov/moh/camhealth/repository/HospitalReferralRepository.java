package kh.gov.moh.camhealth.repository;

import kh.gov.moh.camhealth.model.HospitalReferral;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface HospitalReferralRepository extends JpaRepository<HospitalReferral, Long> {
    List<HospitalReferral> findAllByOrderByCreatedAtDesc();
    List<HospitalReferral> findByFromHospitalIdOrToHospitalIdOrderByCreatedAtDesc(String fromId, String toId);
}
