package kh.gov.moh.camhealth.repository;

import kh.gov.moh.camhealth.model.ClinicMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ClinicMessageRepository extends JpaRepository<ClinicMessage, Long> {
    List<ClinicMessage> findByAppointmentIdOrderByCreatedAtAsc(Long appointmentId);
}
