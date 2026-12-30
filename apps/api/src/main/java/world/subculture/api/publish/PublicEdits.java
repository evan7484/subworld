package world.subculture.api.publish;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import world.subculture.api.edit.CatalogEdit;
import world.subculture.api.edit.CatalogEditor;

/**
 * 관리자가 공개 사이트에서 고친 내역을 가져와 원본에 적용한다. 반영하기 전에 해야 고친 것이 옛 내용으로 덮이지 않는다. 내역은 반영에 성공한 뒤에
 * 지우므로, 중간에 실패하면 다음에 다시 적용된다.
 */
@Service
public class PublicEdits {

	private static final Logger log = LoggerFactory.getLogger(PublicEdits.class);

	private final PublishProperties properties;

	private final CatalogEditor editor;

	public PublicEdits(PublishProperties properties, CatalogEditor editor) {
		this.properties = properties;
		this.editor = editor;
	}

	/** @return 적용한 내역의 번호. 반영한 뒤 {@link #forget}에 넘긴다 */
	public List<Long> pull() throws SQLException {
		List<Long> ids = new ArrayList<>();
		int applied = 0;
		try (Connection connection = connect(); Statement statement = connection.createStatement()) {
			// 이 기능이 배포되기 전의 공개 서버에는 표가 없다.
			try (ResultSet table = statement.executeQuery("select to_regclass('public.catalog_edit')")) {
				table.next();
				if (table.getString(1) == null) {
					return ids;
				}
			}
			try (ResultSet rows = statement
				.executeQuery("select id, kind, target, edit_value, extra from catalog_edit order by id")) {
				while (rows.next()) {
					ids.add(rows.getLong("id"));
					CatalogEdit edit = new CatalogEdit(CatalogEdit.Kind.valueOf(rows.getString("kind")),
							rows.getString("target"), rows.getString("edit_value"), rows.getString("extra"), Instant.now());
					if (editor.apply(edit)) {
						applied++;
					}
					else {
						log.warn("공개 사이트의 수정을 적용하지 못함: {} {}", edit.getKind(), edit.getTarget());
					}
				}
			}
		}
		if (!ids.isEmpty()) {
			log.info("공개 사이트에서 고친 {}건 중 {}건을 원본에 적용함", ids.size(), applied);
		}
		return ids;
	}

	public void forget(List<Long> ids) throws SQLException {
		if (ids.isEmpty()) {
			return;
		}
		try (Connection connection = connect();
				var delete = connection.prepareStatement("delete from catalog_edit where id = any(?)")) {
			delete.setArray(1, connection.createArrayOf("bigint", ids.toArray()));
			delete.executeUpdate();
		}
	}

	private Connection connect() throws SQLException {
		return DriverManager.getConnection(properties.url(), properties.username(), properties.password());
	}
}
