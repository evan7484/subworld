package world.subculture.api.publish;

import java.io.IOException;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import javax.sql.DataSource;

import org.postgresql.PGConnection;
import org.postgresql.copy.CopyIn;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.FileSystemUtils;

/**
 * 이 서버가 모은 상품 데이터를 공개 서버의 PostgreSQL에 반영한다. 바뀐 행만 한 트랜잭션으로 고치므로 반영하는 동안에도 공개 서버는 예전 내용을 온전히
 * 보여준다. 표는 공개 서버의 API가 먼저 만들어 둬야 한다.
 *
 * <p>
 * 상품 데이터의 원본은 이쪽이고 사용자 기록의 원본은 공개 서버다. 기록은 빈 공개 서버를 처음 채울 때만 보낸다.
 */
@Service
public class CatalogPublisher {

	private static final Logger log = LoggerFactory.getLogger(CatalogPublisher.class);

	/** 참조되는 표가 먼저다. */
	private static final List<String> CATALOG = List.of("work", "figure", "nendoroid", "product", "price_point");

	private static final List<String> USER_DATA = List.of("app_user", "nendoroid_record", "figure_record");

	private static final int BACKUP_DAYS = 30;

	private static final DateTimeFormatter BACKUP_NAME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

	private static final int COPY_BUFFER = 1 << 16;

	private final DataSource source;

	private final PublishProperties properties;

	public CatalogPublisher(DataSource source, PublishProperties properties) {
		this.source = source;
		this.properties = properties;
	}

	/** @return 표마다 넣거나 고치거나 지운 행 수 */
	public synchronized Map<String, Long> publish() throws SQLException, IOException {
		if (!properties.enabled()) {
			throw new IllegalStateException("publish.url이 비어 있음");
		}
		Map<String, Long> changed = new LinkedHashMap<>();
		try (Connection from = source.getConnection();
				Connection to = DriverManager.getConnection(properties.url(), properties.username(),
						properties.password())) {
			int isolation = from.getTransactionIsolation();
			from.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
			from.setAutoCommit(false);
			to.setAutoCommit(false);
			try {
				pruneBackups();
				backupUserData(to);
				dropEnumChecks(to);
				List<String> tables = new ArrayList<>(CATALOG);
				// 상품이 있으면 처음이 아니다. 모두 탈퇴해 사용자가 없는 것일 수 있으니 되살리지 않는다.
				if (count(to, "product") == 0 && count(to, "app_user") == 0) {
					tables.addAll(USER_DATA);
				}
				Map<String, List<String>> columns = new LinkedHashMap<>();
				for (String table : tables) {
					columns.put(table, commonColumns(from, to, table));
					stage(from, to, table, columns.get(table));
				}
				if (count(to, "new_product") == 0) {
					throw new IllegalStateException("보낼 상품이 없음. 공개 서버를 비우지 않도록 멈춤");
				}
				for (String table : tables) {
					changed.put(table, 0L);
				}
				// 이름이 겹치는 작품이 새로 들어올 수 있으니, 없어진 것부터 지운다.
				for (String table : List.of("price_point", "product")) {
					changed.merge(table, execute(to, "delete from " + table + missing(table)), Long::sum);
				}
				for (String table : List.of("product", "figure", "nendoroid")) {
					execute(to, "update " + table + " set work_id = null where work_id is not null and not exists "
							+ "(select 1 from new_work n where n.id = work_id)");
				}
				changed.merge("work", execute(to, "delete from work" + missing("work")), Long::sum);
				for (String table : tables) {
					changed.merge(table, upsert(to, table, columns.get(table)), Long::sum);
				}
				to.commit();
			}
			finally {
				from.rollback();
				from.setAutoCommit(true);
				from.setTransactionIsolation(isolation);
			}
		}
		log.info("공개 서버에 반영함: {}", changed);
		return changed;
	}

	private static String missing(String table) {
		return " where not exists (select 1 from new_" + table + " n where n.id = " + table + ".id)";
	}

	/** 새 버전을 배포하기 전이면 아직 저쪽에 없는 컬럼이 있을 수 있다. 양쪽에 다 있는 것만 보낸다. */
	private static List<String> commonColumns(Connection from, Connection to, String table) throws SQLException {
		List<String> theirs = columns(to, table);
		if (theirs.isEmpty()) {
			throw new IllegalStateException("공개 서버에 " + table + " 표가 없음. API를 먼저 배포해야 함");
		}
		return columns(from, table).stream().filter(theirs::contains).toList();
	}

	private static List<String> columns(Connection connection, String table) throws SQLException {
		List<String> names = new ArrayList<>();
		try (var query = connection.prepareStatement("select lower(column_name) from information_schema.columns "
				+ "where lower(table_schema) = 'public' and lower(table_name) = ? order by ordinal_position")) {
			query.setString(1, table);
			try (ResultSet rows = query.executeQuery()) {
				while (rows.next()) {
					names.add(rows.getString(1));
				}
			}
		}
		return names;
	}

	/** 내용을 임시 표 new_<표>에 올린다. */
	private static void stage(Connection from, Connection to, String table, List<String> columns)
			throws SQLException, IOException {
		String names = String.join(", ", columns);
		execute(to, "create temp table new_" + table + " on commit drop as select " + names + " from " + table
				+ " with no data");
		String texts = columns.stream().map(c -> "cast(" + c + " as varchar)").collect(Collectors.joining(", "));
		CopyIn copy = to.unwrap(PGConnection.class)
			.getCopyAPI()
			.copyIn("copy new_" + table + " (" + names + ") from stdin with (format csv)");
		try (Statement query = from.createStatement()) {
			query.setFetchSize(1000);
			StringBuilder buffer = new StringBuilder();
			try (ResultSet rows = query.executeQuery("select " + texts + " from " + table)) {
				while (rows.next()) {
					for (int i = 1; i <= columns.size(); i++) {
						buffer.append(i > 1 ? "," : "").append(csv(rows.getString(i)));
					}
					buffer.append('\n');
					if (buffer.length() > COPY_BUFFER) {
						write(copy, buffer);
					}
				}
			}
			write(copy, buffer);
			copy.endCopy();
		}
		finally {
			if (copy.isActive()) {
				copy.cancelCopy();
			}
		}
		execute(to, "alter table new_" + table + " add primary key (id)");
		execute(to, "analyze new_" + table);
	}

	private static void write(CopyIn copy, StringBuilder buffer) throws SQLException {
		byte[] bytes = buffer.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
		copy.writeToCopy(bytes, 0, bytes.length);
		buffer.setLength(0);
	}

	/** 따옴표 없는 빈칸이 null이고, 빈 문자열은 ""로 적는다. */
	private static String csv(String value) {
		return value == null ? "" : '"' + value.replace("\"", "\"\"") + '"';
	}

	private static long upsert(Connection to, String table, List<String> columns) throws SQLException {
		List<String> rest = columns.stream().filter(c -> !c.equals("id")).toList();
		String names = String.join(", ", columns);
		String set = rest.stream().map(c -> c + " = excluded." + c).collect(Collectors.joining(", "));
		String ours = rest.stream().map(c -> table + "." + c).collect(Collectors.joining(", "));
		String theirs = rest.stream().map(c -> "excluded." + c).collect(Collectors.joining(", "));
		long rows = execute(to, "insert into " + table + " (" + names + ") overriding system value select " + names
				+ " from new_" + table + " order by id on conflict (id) do update set " + set + " where (" + ours
				+ ") is distinct from (" + theirs + ")");
		try (Statement statement = to.createStatement()) {
			statement.execute("select setval(pg_get_serial_sequence('" + table + "', 'id'), "
					+ "greatest((select coalesce(max(id), 0) from " + table + "), 1))");
		}
		return rows;
	}

	/** Hibernate가 종류 목록을 못박아 만든 CHECK가 있으면 나중에 새 종류를 넣을 수 없다. */
	private static void dropEnumChecks(Connection to) throws SQLException {
		List<String> drops = new ArrayList<>();
		try (Statement statement = to.createStatement();
				ResultSet rows = statement
					.executeQuery("select format('alter table %s drop constraint %I', conrelid::regclass, conname) "
							+ "from pg_constraint where contype = 'c' and connamespace = 'public'::regnamespace")) {
			while (rows.next()) {
				drops.add(rows.getString(1));
			}
		}
		for (String drop : drops) {
			execute(to, drop);
		}
	}

	/** 무료 DB는 몇 시간 전까지만 되돌릴 수 있다. 다시 모을 수 없는 사용자 기록은 파일로 받아 둔다. */
	private void backupUserData(Connection to) throws SQLException, IOException {
		if (count(to, "app_user") == 0) {
			return;
		}
		Path dir = properties.backupDir()
			.resolve(LocalDateTime.now().format(BACKUP_NAME));
		Files.createDirectories(dir);
		for (String table : USER_DATA) {
			try (Writer file = Files.newBufferedWriter(dir.resolve(table + ".csv"))) {
				to.unwrap(PGConnection.class)
					.getCopyAPI()
					.copyOut("copy " + table + " to stdout with (format csv, header)", file);
			}
		}
	}

	/** 탈퇴한 사람의 정보가 백업에 계속 남지 않게 오래된 것을 지운다. 개인정보처리방침에 적은 기간이다. */
	void pruneBackups() throws IOException {
		if (!Files.isDirectory(properties.backupDir())) {
			return;
		}
		String oldest = LocalDateTime.now().minusDays(BACKUP_DAYS).format(BACKUP_NAME);
		try (var dirs = Files.newDirectoryStream(properties.backupDir(), "[0-9]*-[0-9]*")) {
			for (Path dir : dirs) {
				if (dir.getFileName().toString().compareTo(oldest) < 0) {
					FileSystemUtils.deleteRecursively(dir);
				}
			}
		}
	}

	private static long count(Connection connection, String table) throws SQLException {
		try (Statement statement = connection.createStatement();
				ResultSet rows = statement.executeQuery("select count(*) from " + table)) {
			rows.next();
			return rows.getLong(1);
		}
	}

	private static long execute(Connection connection, String sql) throws SQLException {
		try (Statement statement = connection.createStatement()) {
			return statement.executeLargeUpdate(sql);
		}
	}
}
