package kh.gov.moh.camhealth.repository;

import kh.gov.moh.camhealth.model.LabReport;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface LabReportRepository extends JpaRepository<LabReport, Long> {
    List<LabReport> findByMemberIdOrderByIdDesc(String memberId);
}
