package world.subculture.api.nendoroid;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import world.subculture.api.catalog.Work;

/**
 * 넨도로이드 한 종. 번호·일본어 이름·가격·사진 주소는 굿스마일 공식 사이트에서 읽고, 한글 이름과 작품은 국내 쇼핑몰
 * 상품명에서 맞추거나 관리자가 직접 적는다.
 */
@Entity
@Table(name = "nendoroid",
		uniqueConstraints = @UniqueConstraint(name = "uk_nendoroid_number", columnNames = "number"),
		indexes = { @Index(name = "idx_nendoroid_order", columnList = "number_value, number"),
				@Index(name = "idx_nendoroid_work", columnList = "work_id") })
public class Nendoroid {

	/** 공식 상품 페이지가 있는 사이트. 옛 번호는 구 사이트에만 남아 있다. */
	public enum Site {
		INFO("https://www.goodsmile.info/ja/product/%d/"),
		COM("https://www.goodsmile.com/ja/product/%d");

		private final String urlFormat;

		Site(String urlFormat) {
			this.urlFormat = urlFormat;
		}

		public String productUrl(long productId) {
			return urlFormat.formatted(productId);
		}
	}

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** "001", "1894", "027a"처럼 상자에 적힌 번호 그대로. */
	@Column(nullable = false, length = 10)
	private String number;

	/** 번호의 숫자 부분. 번호순 정렬에 쓴다. */
	@Column(name = "number_value", nullable = false)
	private int numberValue;

	@Column(name = "product_id", nullable = false)
	private long productId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private Site site;

	@Column(name = "name_ja", nullable = false, length = 300)
	private String nameJa;

	@Column(name = "series_ja", length = 300)
	private String seriesJa;

	@Column(name = "name_ko", length = 300)
	private String nameKo;

	@Column(name = "series_ko", length = 300)
	private String seriesKo;

	/** 관리자가 한글 정보를 직접 적었으면 true. 자동 매칭이 덮어쓰지 않는다. */
	@Column(name = "ko_manual", nullable = false)
	private boolean koManual;

	/** 한글 이름이 공식 일본어 이름을 우리가 번역한 값인지. 예전 행은 null이다. */
	@Column(name = "name_ko_guessed")
	private Boolean nameKoGuessed;

	/** 한글 작품명이 번역한 값인지. 예전 행은 null이다. */
	@Column(name = "series_ko_guessed")
	private Boolean seriesKoGuessed;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "work_id")
	private Work work;

	/** 일본 정가(엔, 세금 포함). */
	@Column(name = "price_yen")
	private Integer priceYen;

	/** 첫 발매 월, "2007-10" 형식. 새 공식 사이트는 발매월을 싣지 않아 비어 있을 수 있다. */
	@Column(name = "release_month", length = 7)
	private String releaseMonth;

	/** 이번 달 이후의 발매(재판 포함) 예정 월 "2027-03". 공식 목록을 발매월로 찾아 채운다. 예정이 없으면 null. */
	@Column(name = "upcoming_month", length = 7)
	private String upcomingMonth;

	@Column(length = 300)
	private String rerelease;

	@Column(length = 200)
	private String sculptor;

	@Column(name = "image_url", length = 1000)
	private String imageUrl;

	@Column(name = "fetched_at", nullable = false)
	private Instant fetchedAt;

	/**
	 * 캐릭터의 성별. 공식 페이지에는 없는 정보라 관리자가 직접 적는다. 아직 적지 않았으면 null.
	 * OTHER는 성별이 없거나(로봇·동물), 알 수 없거나, 남녀가 함께 든 세트다.
	 */
	public enum Gender {

		MALE, FEMALE, OTHER

	}

	@Enumerated(EnumType.STRING)
	@Column(length = 10)
	private Gender gender;

	/** 관리자가 성별을 직접 정했는지(지운 것 포함). 그러면 추정값으로 덮어쓰지 않는다. 예전 행은 null이다. */
	@Column(name = "gender_manual")
	private Boolean genderManual;

	protected Nendoroid() {
	}

	public Nendoroid(String number, long productId, Site site) {
		this.number = number;
		this.numberValue = numberValue(number);
		this.productId = productId;
		this.site = site;
	}

	public static int numberValue(String number) {
		String digits = number.replaceAll("\\D.*$", "");
		return digits.isEmpty() ? 0 : Integer.parseInt(digits);
	}

	/**
	 * 공식 상품이 다른 것으로 바로잡혔을 때. 이름이 달라졌으면 자동으로 채운 한글과 성별은 다른 캐릭터의 것이므로 비운다.
	 * 관리자가 적은 값은 그대로 둔다.
	 */
	public void correctOfficial(long productId, Site site, OfficialProduct official, Instant now) {
		this.productId = productId;
		this.site = site;
		if (!official.name().equals(this.nameJa)) {
			if (!koManual) {
				this.nameKo = null;
				this.seriesKo = null;
				this.work = null;
				this.nameKoGuessed = false;
				this.seriesKoGuessed = false;
			}
			if (!isGenderManual()) {
				this.gender = null;
			}
		}
		applyOfficial(official, now);
	}

	public String getUpcomingMonth() {
		return upcomingMonth;
	}

	public void setUpcomingMonth(String upcomingMonth) {
		this.upcomingMonth = upcomingMonth;
	}

	public void applyOfficial(OfficialProduct official, Instant now) {
		this.nameJa = official.name();
		this.seriesJa = official.series();
		this.priceYen = official.priceYen();
		this.releaseMonth = official.releaseMonth();
		this.rerelease = official.rerelease();
		this.sculptor = official.sculptor();
		this.imageUrl = official.imageUrl();
		this.fetchedAt = now;
	}

	/**
	 * 자동 매칭 결과. 번역한 값보다 우선하고, 관리자가 적은 값이 있으면 건드리지 않는다.
	 *
	 * @return 바뀐 것이 있으면 true
	 */
	public boolean applyMatchedKorean(String nameKo, Work work) {
		if (koManual) {
			return false;
		}
		boolean changed = false;
		if (!nameKo.equals(this.nameKo) || Boolean.TRUE.equals(nameKoGuessed)) {
			this.nameKo = nameKo;
			this.nameKoGuessed = false;
			changed = true;
		}
		if (work != null && (changed || seriesKo == null || Boolean.TRUE.equals(seriesKoGuessed))) {
			this.work = work;
			this.seriesKo = work.getTitle();
			this.seriesKoGuessed = false;
			changed = true;
		}
		return changed;
	}

	/**
	 * 번역한 한글. 비어 있거나 전에도 번역으로 채운 칸에만 들어간다.
	 *
	 * @param nameKo 번역한 이름. 없으면 null
	 * @param seriesKo 번역한 작품명. 없으면 null
	 * @param work 그 작품명과 같은 우리 작품. 없으면 null
	 * @return 바뀐 것이 있으면 true
	 */
	public boolean applyGuessedKorean(String nameKo, String seriesKo, Work work) {
		if (koManual) {
			return false;
		}
		boolean changed = false;
		if (nameKo != null && !nameKo.equals(this.nameKo)
				&& (this.nameKo == null || Boolean.TRUE.equals(nameKoGuessed))) {
			this.nameKo = nameKo;
			this.nameKoGuessed = true;
			changed = true;
		}
		String series = work != null ? work.getTitle() : seriesKo;
		if (series != null && !series.equals(this.seriesKo)
				&& (this.seriesKo == null || Boolean.TRUE.equals(seriesKoGuessed))) {
			this.seriesKo = series;
			this.seriesKoGuessed = true;
			this.work = work;
			changed = true;
		}
		return changed;
	}

	/**
	 * 연결된 작품이 다른 작품으로 합쳐지거나 지워졌다. 관리자가 적은 작품명은 그대로 둔다.
	 *
	 * @param into 합쳐진 작품. null이면 작품명을 비워 다시 채우게 한다
	 */
	public void replaceWork(Work into) {
		this.work = into;
		if (!koManual) {
			this.seriesKo = into != null ? into.getTitle() : null;
			if (into == null) {
				this.seriesKoGuessed = false;
			}
		}
	}

	/** 이름이나 작품명이 번역한 값이고 관리자가 아직 확인하지 않았는지. */
	public boolean isKoGuessed() {
		return !koManual && (Boolean.TRUE.equals(nameKoGuessed) || Boolean.TRUE.equals(seriesKoGuessed));
	}

	/** 관리자가 직접 적는다. null이면 성별 없음으로 두고, 추정값도 다시 채우지 않는다. */
	public void editGender(Gender gender) {
		this.gender = gender;
		this.genderManual = true;
	}

	/** 이름으로 추정한 값. 관리자가 정한 값이 있으면 건드리지 않는다. */
	public void applyGuessedGender(Gender guess) {
		if (!isGenderManual() && guess != null) {
			this.gender = guess;
		}
	}

	public boolean isGenderManual() {
		return Boolean.TRUE.equals(genderManual);
	}

	/** 성별이 추정값인지. 관리자가 확인하기 전까지는 틀릴 수 있다. */
	public boolean isGenderGuessed() {
		return gender != null && !isGenderManual();
	}

	public Gender getGender() {
		return gender;
	}

	public void editKorean(String nameKo, String seriesKo, Work work) {
		this.nameKo = nameKo;
		this.seriesKo = seriesKo;
		this.work = work;
		this.koManual = true;
	}

	public Long getId() {
		return id;
	}

	public int getNumberValue() {
		return numberValue;
	}

	public String getNumber() {
		return number;
	}

	public long getProductId() {
		return productId;
	}

	public Site getSite() {
		return site;
	}

	public String getOfficialUrl() {
		return site.productUrl(productId);
	}

	public String getNameJa() {
		return nameJa;
	}

	public String getSeriesJa() {
		return seriesJa;
	}

	public String getNameKo() {
		return nameKo;
	}

	public String getSeriesKo() {
		return seriesKo;
	}

	public boolean isKoManual() {
		return koManual;
	}

	public Work getWork() {
		return work;
	}

	public Integer getPriceYen() {
		return priceYen;
	}

	public String getReleaseMonth() {
		return releaseMonth;
	}

	public String getRerelease() {
		return rerelease;
	}

	public String getSculptor() {
		return sculptor;
	}

	public String getImageUrl() {
		return imageUrl;
	}
}
