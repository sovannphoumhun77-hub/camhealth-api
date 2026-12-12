package kh.gov.moh.camhealth.repository;

import kh.gov.moh.camhealth.model.Prescription;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {
    List<Prescription> findByMemberIdOrderByIdDesc(String memberId);
}
