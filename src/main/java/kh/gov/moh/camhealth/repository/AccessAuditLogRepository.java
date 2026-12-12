package kh.gov.moh.camhealth.repository;

import kh.gov.moh.camhealth.model.AccessAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AccessAuditLogRepository extends JpaRepository<AccessAuditLog, Long> {
    List<AccessAuditLog> findAllByOrderByCreatedAtDesc();
    List<AccessAuditLog> findByMemberIdOrderByCreatedAtDesc(String memberId);
}
