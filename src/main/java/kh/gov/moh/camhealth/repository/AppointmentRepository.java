package kh.gov.moh.camhealth.repository;

import kh.gov.moh.camhealth.model.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    List<Appointment> findByMemberIdOrderByIdDesc(String memberId);
    List<Appointment> findByHospitalIdOrderByIdDesc(String hospitalId);
    List<Appointment> findAllByOrderByIdDesc();
}
