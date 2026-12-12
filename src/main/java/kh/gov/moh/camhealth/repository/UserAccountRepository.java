package kh.gov.moh.camhealth.repository;

import kh.gov.moh.camhealth.model.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserAccountRepository extends JpaRepository<UserAccount, String> {
}
