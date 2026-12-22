package world.subculture.api.crawl;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** robots.txt에서 우리 User-Agent에 해당하는 그룹의 규칙만 뽑아 경로 허용 여부를 판단한다 (RFC 9309). */
public final class RobotsRules {

	private static final RobotsRules ALLOW_ALL = new RobotsRules(List.of(), null);

	private final List<Rule> rules;

	private final Long crawlDelayMs;

	private RobotsRules(List<Rule> rules, Long crawlDelayMs) {
		this.rules = rules;
		this.crawlDelayMs = crawlDelayMs;
	}

	public static RobotsRules allowAll() {
		return ALLOW_ALL;
	}

	/**
	 * @param userAgentToken 제품 토큰 (예: "SubcultureWorldBot"). 이 이름의 그룹이 있으면 그것을, 없으면 "*" 그룹을 쓴다
	 */
	public static RobotsRules parse(String robotsTxt, String userAgentToken) {
		String token = userAgentToken.toLowerCase(Locale.ROOT);
		List<Rule> specific = new ArrayList<>();
		List<Rule> wildcard = new ArrayList<>();
		Long[] specificDelay = { null };
		Long[] wildcardDelay = { null };
		boolean sawSpecific = false;

		boolean inAgentLines = false;
		boolean matchesSpecific = false;
		boolean matchesWildcard = false;
		for (String rawLine : robotsTxt.split("\\R")) {
			int hash = rawLine.indexOf('#');
			String line = (hash >= 0 ? rawLine.substring(0, hash) : rawLine).strip();
			int colon = line.indexOf(':');
			if (colon <= 0) {
				continue;
			}
			String field = line.substring(0, colon).strip().toLowerCase(Locale.ROOT);
			String value = line.substring(colon + 1).strip();
			if (field.equals("user-agent")) {
				if (!inAgentLines) {
					matchesSpecific = false;
					matchesWildcard = false;
					inAgentLines = true;
				}
				String agent = value.toLowerCase(Locale.ROOT);
				if (agent.equals("*")) {
					matchesWildcard = true;
				}
				else if (!agent.isEmpty() && token.contains(agent)) {
					matchesSpecific = true;
					sawSpecific = true;
				}
				continue;
			}
			inAgentLines = false;
			switch (field) {
				case "allow", "disallow" -> {
					if (value.isEmpty()) {
						continue;
					}
					Rule rule = new Rule(field.equals("allow"), value);
					if (matchesSpecific) {
						specific.add(rule);
					}
					if (matchesWildcard) {
						wildcard.add(rule);
					}
				}
				case "crawl-delay" -> {
					try {
						long ms = (long) (Double.parseDouble(value) * 1000);
						if (matchesSpecific) {
							specificDelay[0] = ms;
						}
						if (matchesWildcard) {
							wildcardDelay[0] = ms;
						}
					}
					catch (NumberFormatException ignored) {
						// 잘못된 값은 무시
					}
				}
				default -> {
				}
			}
		}
		return sawSpecific ? new RobotsRules(specific, specificDelay[0]) : new RobotsRules(wildcard, wildcardDelay[0]);
	}

	/** 가장 길게 일치하는 규칙이 이긴다. 길이가 같으면 Allow가 이긴다. */
	public boolean isAllowed(String pathAndQuery) {
		Rule best = null;
		for (Rule rule : rules) {
			if (!rule.matches(pathAndQuery)) {
				continue;
			}
			if (best == null || rule.path.length() > best.path.length()
					|| (rule.path.length() == best.path.length() && rule.allow)) {
				best = rule;
			}
		}
		return best == null || best.allow;
	}

	public Long crawlDelayMs() {
		return crawlDelayMs;
	}

	private static final class Rule {

		private final boolean allow;

		private final String path;

		private final Pattern pattern;

		Rule(boolean allow, String path) {
			this.allow = allow;
			this.path = path;
			boolean anchored = path.endsWith("$");
			String body = anchored ? path.substring(0, path.length() - 1) : path;
			StringBuilder regex = new StringBuilder();
			for (String part : body.split("\\*", -1)) {
				if (!regex.isEmpty()) {
					regex.append(".*");
				}
				regex.append(Pattern.quote(part));
			}
			this.pattern = Pattern.compile(regex + (anchored ? "" : ".*"), Pattern.DOTALL);
		}

		boolean matches(String pathAndQuery) {
			return pattern.matcher(pathAndQuery).matches();
		}
	}
}
