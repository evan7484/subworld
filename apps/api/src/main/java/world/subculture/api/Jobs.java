package world.subculture.api;

/**
 * 수집한 데이터를 다듬는 시작 작업을 켤지 정한다. 상품 목록을 통째로 읽어 메모리를 많이 쓰므로, 읽기만 하는 서버(cloud 프로필)에서는
 * {@code jobs.enabled=false}로 끈다.
 */
public final class Jobs {

	/** {@code @EventListener(condition = Jobs.ENABLED)} */
	public static final String ENABLED = "@environment.getProperty('jobs.enabled', 'true') == 'true'";

	private Jobs() {
	}
}
