package world.subculture.api.publish;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.List;

import javax.sql.DataSource;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import world.subculture.api.ApiApplication;
import world.subculture.api.DbCleaner;
import world.subculture.api.catalog.CatalogIngestService;
import world.subculture.api.catalog.ProductType;
import world.subculture.api.crawl.CrawledProduct;

/** 받는 쪽은 진짜 PostgreSQL이어야 한다. 주소를 주지 않으면 건너뛴다. 그 DB의 내용은 지워진다. */
@SpringBootTest
@ActiveProfiles("test")
@EnabledIfEnvironmentVariable(named = "PUBLISH_TEST_URL", matches = ".+")
class CatalogPublisherTest {

	private static ConfigurableApplicationContext publicServer;

	private static JdbcTemplate theirs;

	@Autowired
	DataSource source;

	@Autowired
	CatalogIngestService ingest;

	@Autowired
	DbCleaner db;

	@Autowired
	world.subculture.api.nendoroid.NendoroidRepository nendoroids;

	@Autowired
	world.subculture.api.edit.CatalogEditor editor;

	@TempDir
	Path backups;

	private JdbcTemplate ours;

	private CatalogPublisher publisher;

	@BeforeAll
	static void startPublicServer() {
		publicServer = new SpringApplicationBuilder(ApiApplication.class).profiles("cloud")
			.run("--server.port=0", "--internal.api-token=public-token", "--spring.jpa.hibernate.ddl-auto=create", "--spring.datasource.url=" + url(),
					"--spring.datasource.username=" + username(), "--spring.datasource.password=" + password());
		theirs = new JdbcTemplate(publicServer.getBean(DataSource.class));
	}

	@AfterAll
	static void stopPublicServer() {
		publicServer.close();
	}

	@BeforeEach
	void clear() {
		db.clear();
		theirs.execute("truncate work, figure, nendoroid, product, price_point, app_user, nendoroid_record, figure_record, catalog_edit");
		ours = new JdbcTemplate(source);
		publisher = new CatalogPublisher(source, new PublishProperties(url(), username(), password(), backups));
	}

	@Test
	void sendsOnlyWhatChanged() throws Exception {
		ingest.ingest("shop", item("1", "따옴표 \"와\", 쉼표\\N\n줄바꿈", 10000));
		ingest.ingest("shop", item("2", "그대로인 상품", null));
		assertThat(publisher.publish()).containsEntry("product", 2L).containsEntry("price_point", 1L);
		assertThat(products(theirs)).hasSize(2).isEqualTo(products(ours));
		assertThat(publisher.publish().values()).containsOnly(0L);

		ours.update("update product set price = 9000 where external_id = '1'");
		assertThat(publisher.publish()).containsEntry("product", 1L).containsEntry("price_point", 0L);
		assertThat(theirs.queryForObject("select price from product where external_id = '1'", Integer.class))
			.isEqualTo(9000);
	}

	@Test
	void takesEditsMadeOnThePublicSiteBeforeSending() throws Exception {
		ingest.ingest("shop", item("1", "상품", 10000));
		world.subculture.api.nendoroid.Nendoroid n = new world.subculture.api.nendoroid.Nendoroid("407", 1,
				world.subculture.api.nendoroid.Nendoroid.Site.INFO);
		n.applyOfficial(new world.subculture.api.nendoroid.OfficialProduct(null, "ねんどろいど", "작품", 1, null, null, null, null),
				java.time.Instant.now());
		nendoroids.save(n);
		publisher.publish();
		publicServer.getBean(world.subculture.api.web.CatalogEditController.class)
			.edit("public-token", new world.subculture.api.web.CatalogEditController.Edit(
					world.subculture.api.edit.CatalogEdit.Kind.NENDOROID_GENDER, "407", "FEMALE", null));
		assertThat(theirs.queryForObject("select gender from nendoroid", String.class)).isEqualTo("FEMALE");

		PublicEdits edits = new PublicEdits(new PublishProperties(url(), username(), password(), backups), editor);
		List<Long> pulled = edits.pull();
		assertThat(ours.queryForObject("select gender from nendoroid", String.class)).isEqualTo("FEMALE");
		publisher.publish();
		assertThat(theirs.queryForObject("select gender from nendoroid", String.class)).isEqualTo("FEMALE");
		edits.forget(pulled);
		assertThat(edits.pull()).isEmpty();
	}

	@Test
	void replacesWorkThatReusesTheNameOfADeletedOne() throws Exception {
		ingest.ingest("shop", item("1", "상품", 10000));
		publisher.publish();
		Long old = ours.queryForObject("select id from work", Long.class);
		ours.update("update product set work_id = null");
		ours.update("delete from work");
		ingest.ingest("shop", item("1", "상품", 10000));
		assertThat(ours.queryForObject("select id from work", Long.class)).isNotEqualTo(old);

		publisher.publish();

		assertThat(theirs.queryForList("select id from work", Long.class))
			.isEqualTo(ours.queryForList("select id from work", Long.class));
	}

	@Test
	void keepsAndBacksUpUserData() throws Exception {
		ingest.ingest("shop", item("1", "상품", 10000));
		ours.update("insert into app_user (provider, provider_id, nickname, created_at) "
				+ "values ('kakao', 'a', '처음', current_timestamp)");
		publisher.publish();
		assertThat(theirs.queryForObject("select nickname from app_user", String.class)).isEqualTo("처음");

		theirs.update("update app_user set nickname = '저쪽에서 바꿈'");
		theirs.update("insert into app_user (provider, provider_id, nickname, created_at) "
				+ "values ('kakao', 'b', '새 사용자', current_timestamp)");
		publisher.publish();

		assertThat(theirs.queryForList("select nickname from app_user order by id", String.class))
			.containsExactly("저쪽에서 바꿈", "새 사용자");
		try (var files = Files.walk(backups)) {
			Path users = files.filter(f -> f.endsWith("app_user.csv")).findFirst().orElseThrow();
			assertThat(Files.readString(users)).contains("새 사용자");
		}
	}

	@Test
	void neverRevivesDeletedUsersAndDropsOldBackups() throws Exception {
		ingest.ingest("shop", item("1", "상품", 10000));
		ours.update("insert into app_user (provider, provider_id, nickname, created_at) "
				+ "values ('kakao', 'a', '탈퇴할 사람', current_timestamp)");
		publisher.publish();
		theirs.update("delete from app_user");
		Path old = Files.createDirectories(backups.resolve("20200101-000000"));
		Files.writeString(old.resolve("app_user.csv"), "x");
		Path unrelated = Files.createDirectories(backups.resolve("다른 폴더"));

		publisher.publish();

		assertThat(theirs.queryForObject("select count(*) from app_user", Long.class)).isZero();
		assertThat(old).doesNotExist();
		assertThat(unrelated).exists();
	}

	@Test
	void refusesToEmptyThePublicServer() throws Exception {
		ingest.ingest("shop", item("1", "상품", 10000));
		publisher.publish();
		db.clear();

		assertThatThrownBy(publisher::publish).isInstanceOf(IllegalStateException.class);
		assertThat(theirs.queryForObject("select count(*) from product", Long.class)).isEqualTo(1);
	}

	private static List<List<Object>> products(JdbcTemplate db) {
		return db.query("select id, title, price, sub_category, first_seen_at from product order by id",
				(row, i) -> Arrays.asList(row.getLong(1), row.getString(2), row.getObject(3), row.getString(4),
						row.getObject(5, OffsetDateTime.class).toInstant()));
	}

	private static CrawledProduct item(String id, String title, Integer price) {
		return new CrawledProduct(id, title, ProductType.FIGURE, null, price, null, "https://shop/" + id, "봇치 더 록!");
	}

	private static String url() {
		return System.getenv("PUBLISH_TEST_URL");
	}

	private static String username() {
		return System.getenv().getOrDefault("PUBLISH_TEST_USERNAME", "subculture");
	}

	private static String password() {
		return System.getenv().getOrDefault("PUBLISH_TEST_PASSWORD", "test");
	}
}
