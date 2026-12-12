package kh.gov.moh.camhealth.repository;

import kh.gov.moh.camhealth.model.MedicalDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MedicalDocumentRepository extends JpaRepository<MedicalDocument, Long> {
    List<MedicalDocument> findByMemberId(String memberId);
}
