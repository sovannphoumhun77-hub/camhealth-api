package kh.gov.moh.camhealth.repository;

import kh.gov.moh.camhealth.model.Vaccination;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface VaccinationRepository extends JpaRepository<Vaccination, Long> {
    List<Vaccination> findByMemberId(String memberId);
}
