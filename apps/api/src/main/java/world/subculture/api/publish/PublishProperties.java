package world.subculture.api.publish;

import java.nio.file.Path;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("publish")
public record PublishProperties(@DefaultValue("") String url, @DefaultValue("") String username,
		@DefaultValue("") String password, @DefaultValue("data/user-backup") Path backupDir) {

	public boolean enabled() {
		return !url.isBlank();
	}
}
