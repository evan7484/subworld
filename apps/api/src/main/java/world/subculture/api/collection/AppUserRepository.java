package world.subculture.api.collection;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

	Optional<AppUser> findByProviderAndProviderId(String provider, String providerId);

	long countByCreatedAtAfter(Instant time);

	long countByProvider(String provider);
}
