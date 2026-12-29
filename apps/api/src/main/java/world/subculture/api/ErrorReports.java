package world.subculture.api;

import org.springframework.stereotype.Component;

import io.sentry.Hint;
import io.sentry.SentryEvent;
import io.sentry.SentryOptions;
import io.sentry.protocol.Request;

/** Sentry로 보내기 직전에 거른다. 오류를 고치는 데 필요 없는, 사람이 적은 값과 요청 헤더를 뺀다. */
@Component
public class ErrorReports implements SentryOptions.BeforeSendCallback {

	@Override
	public SentryEvent execute(SentryEvent event, Hint hint) {
		// 처리하지 못한 예외를 톰캣이 한 번 더 기록한 것이다. 같은 오류는 이미 보냈다.
		if (event.getLogger() != null && event.getLogger().startsWith("org.apache.catalina")) {
			return null;
		}
		Request request = event.getRequest();
		if (request != null) {
			Request slim = new Request();
			slim.setUrl(request.getUrl());
			slim.setMethod(request.getMethod());
			event.setRequest(slim);
		}
		event.setUser(null);
		return event;
	}
}
