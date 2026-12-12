package kh.gov.moh.camhealth.repository;

import kh.gov.moh.camhealth.model.ChildMetricItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ChildMetricItemRepository extends JpaRepository<ChildMetricItem, Long> {
    List<ChildMetricItem> findByMemberIdAndKind(String memberId, String kind);
}
