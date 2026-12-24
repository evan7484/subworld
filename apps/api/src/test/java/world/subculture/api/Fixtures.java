package world.subculture.api;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

public final class Fixtures {

	private Fixtures() {
	}

	public static Document html(String name, String baseUri) {
		try (InputStream in = Fixtures.class.getResourceAsStream("/fixtures/" + name)) {
			return Jsoup.parse(in, StandardCharsets.UTF_8.name(), baseUri);
		}
		catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
