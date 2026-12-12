package kh.gov.moh.camhealth.repository;

import kh.gov.moh.camhealth.model.MedicalBill;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MedicalBillRepository extends JpaRepository<MedicalBill, String> {
    List<MedicalBill> findByMemberId(String memberId);
}
