package kh.gov.moh.camhealth.repository;

import kh.gov.moh.camhealth.model.CitizenMember;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface CitizenMemberRepository extends JpaRepository<CitizenMember, String> {
    Optional<CitizenMember> findByHealthIdIgnoreCaseOrNationalIdIgnoreCase(String healthId, String nationalId);
}
