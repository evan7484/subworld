package world.subculture.api.edit;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 관리자가 공개 사이트에서 도감을 고친 내역. 도감의 원본은 수집하는 쪽에 있으므로, 그쪽이 다음 반영 전에 가져가 적용하고 지운다
 * (PublicEdits).
 */
@Entity
@Table(name = "catalog_edit")
public class CatalogEdit {

	public enum Kind {

		/** target: 넨도로이드 번호, value: 한글 이름, extra: 한글 작품명 */
		NENDOROID_KOREAN,

		/** target: 넨도로이드 번호, value: 성별. null이면 지운다 */
		NENDOROID_GENDER,

		/** target: 작품 ID, value: 장르. null이면 지운다 */
		WORK_GENRE

	}

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private Kind kind;

	@Column(nullable = false, length = 20)
	private String target;

	@Column(name = "edit_value", length = 300)
	private String value;

	@Column(length = 300)
	private String extra;

	@Column(name = "edited_at", nullable = false)
	private Instant editedAt;

	protected CatalogEdit() {
	}

	public CatalogEdit(Kind kind, String target, String value, String extra, Instant editedAt) {
		this.kind = kind;
		this.target = target;
		this.value = value;
		this.extra = extra;
		this.editedAt = editedAt;
	}

	public Long getId() {
		return id;
	}

	public Kind getKind() {
		return kind;
	}

	public String getTarget() {
		return target;
	}

	public String getValue() {
		return value;
	}

	public String getExtra() {
		return extra;
	}
}
