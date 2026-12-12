package kh.gov.moh.camhealth.repository;

import kh.gov.moh.camhealth.model.UserSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserSettingsRepository extends JpaRepository<UserSettings, String> {
}
