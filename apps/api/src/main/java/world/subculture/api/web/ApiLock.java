package world.subculture.api.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * internal.lock-all이면 읽기 API까지 모두 웹 서버만 부를 수 있다. 공개 서버의 주소는 누구나 부를 수 있어,
 * 막지 않으면 아무나 되풀이해 불러 요금과 DB 한도를 쓸 수 있다.
 */
@Configuration
public class ApiLock implements WebMvcConfigurer {

	private final InternalGuard guard;

	private final boolean locked;

	public ApiLock(InternalGuard guard, @Value("${internal.lock-all:false}") boolean locked) {
		this.guard = guard;
		this.locked = locked;
	}

	@Override
	public void addInterceptors(InterceptorRegistry registry) {
		if (!locked) {
			return;
		}
		registry.addInterceptor(new HandlerInterceptor() {
			@Override
			public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
				guard.authorize(request.getHeader("X-Internal-Token"));
				return true;
			}
		}).addPathPatterns("/api/**");
	}
}
