package kh.gov.moh.camhealth.repository;

import kh.gov.moh.camhealth.model.Hospital;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HospitalRepository extends JpaRepository<Hospital, String> {
}
