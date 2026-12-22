package world.subculture.api.crawl;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RobotsRulesTest {

	@Test
	void usesWildcardGroupAndLongestMatch() {
		RobotsRules rules = RobotsRules.parse("""
				User-agent: *

				Allow: /goods/
				Disallow: /goods/private/
				Disallow: /*.pdf$
				Crawl-delay: 10

				User-agent: Googlebot
				Disallow: /
				""", "SubcultureWorldBot");

		assertThat(rules.isAllowed("/goods/goods_list.php?brandCd=1")).isTrue();
		assertThat(rules.isAllowed("/goods/private/x")).isFalse();
		assertThat(rules.isAllowed("/a/b.pdf")).isFalse();
		assertThat(rules.isAllowed("/a/b.pdf?x=1")).isTrue();
		assertThat(rules.crawlDelayMs()).isEqualTo(10_000L);
	}

	@Test
	void specificGroupOverridesWildcard() {
		RobotsRules rules = RobotsRules.parse("""
				User-agent: *
				Allow: /

				User-agent: SubcultureWorldBot
				Disallow: /
				""", "SubcultureWorldBot");

		assertThat(rules.isAllowed("/anything")).isFalse();
	}

	@Test
	void emptyDisallowMeansAllowAll() {
		RobotsRules rules = RobotsRules.parse("User-agent: *\nDisallow:\n", "SubcultureWorldBot");

		assertThat(rules.isAllowed("/x")).isTrue();
	}
}
