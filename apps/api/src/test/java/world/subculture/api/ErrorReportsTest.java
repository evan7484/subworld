package world.subculture.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;

import io.sentry.Hint;
import io.sentry.SentryEvent;
import io.sentry.protocol.Request;
import io.sentry.protocol.User;

class ErrorReportsTest {

	private final ErrorReports reports = new ErrorReports();

	@Test
	void keepsOnlyWhereItHappened() {
		Request request = new Request();
		request.setUrl("https://api/products");
		request.setMethod("GET");
		request.setQueryString("q=검색어");
		request.setCookies("a=b");
		request.setHeaders(Map.of("X-Internal-Token", "secret"));
		SentryEvent event = new SentryEvent();
		event.setRequest(request);
		event.setUser(new User());

		SentryEvent sent = reports.execute(event, new Hint());

		assertThat(sent.getRequest().getUrl()).isEqualTo("https://api/products");
		assertThat(sent.getRequest().getMethod()).isEqualTo("GET");
		assertThat(sent.getRequest().getQueryString()).isNull();
		assertThat(sent.getRequest().getCookies()).isNull();
		assertThat(sent.getRequest().getHeaders()).isNull();
		assertThat(sent.getUser()).isNull();
	}

	@Test
	void dropsTheCopyLoggedByTomcat() {
		SentryEvent event = new SentryEvent();
		event.setLogger("org.apache.catalina.core.ContainerBase.[Tomcat].[localhost].[/].[dispatcherServlet]");
		assertThat(reports.execute(event, new Hint())).isNull();
	}
}
