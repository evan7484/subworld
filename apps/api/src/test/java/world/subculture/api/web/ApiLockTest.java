package world.subculture.api.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "internal.lock-all=true")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiLockTest {

	@Autowired
	MockMvc mvc;

	@Test
	void onlyTheWebServerReads() throws Exception {
		for (String path : new String[] { "/api/products", "/api/search/names", "/api/sitemap", "/api/nendoroids",
				"/api/figures", "/api/release-months?items=n:1" }) {
			mvc.perform(get(path)).andExpect(status().isUnauthorized());
			mvc.perform(get(path).header("X-Internal-Token", "wrong")).andExpect(status().isUnauthorized());
			mvc.perform(get(path).header("X-Internal-Token", "test-internal")).andExpect(status().isOk());
		}
		mvc.perform(get("/actuator/health")).andExpect(status().isOk());
	}
}
