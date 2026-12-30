package world.subculture.api.web;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import world.subculture.api.collection.AppUser;
import world.subculture.api.collection.FigureRecord;
import world.subculture.api.collection.FigureRecordRepository;
import world.subculture.api.figure.Figure;
import world.subculture.api.figure.FigureRepository;
import world.subculture.api.collection.AppUserRepository;
import world.subculture.api.collection.NendoroidRecord;
import world.subculture.api.collection.NendoroidRecord.Status;
import world.subculture.api.collection.NendoroidRecordRepository;
import world.subculture.api.collection.Reservation;
import world.subculture.api.nendoroid.Nendoroid;
import world.subculture.api.nendoroid.NendoroidRepository;
import world.subculture.api.web.NendoroidController.NendoroidItem;

/**
 * 사용자별 넨도로이드 기록. 웹 서버만 부르는 내부 API다: 로그인은 웹(Next.js)이 처리하고, 확인된 사용자 ID를 경로에
 * 실어 보낸다. 그래서 모든 요청에 X-Internal-Token이 있어야 하고, 토큰은 웹 서버 밖으로 나가면 안 된다.
 */
@RestController
@RequestMapping("/api/internal")
public class CollectionController {

	private static final int MAX_PAGE_SIZE = 60;

	/** 한 사람이 피규어 기록으로 DB를 채우지 못하게 막는다. 넨도로이드는 도감에 있는 것만 되므로 따로 세지 않는다. */
	private static final int MAX_FIGURES = 5_000;

	private final InternalGuard guard;

	private final AppUserRepository users;

	private final NendoroidRecordRepository records;

	private final NendoroidRepository nendoroids;

	private final FigureRecordRepository figureRecords;

	private final FigureRepository figures;

	public CollectionController(InternalGuard guard, AppUserRepository users,
			NendoroidRecordRepository records, NendoroidRepository nendoroids, FigureRecordRepository figureRecords,
			FigureRepository figures) {
		this.figureRecords = figureRecords;
		this.figures = figures;
		this.guard = guard;
		this.users = users;
		this.records = records;
		this.nendoroids = nendoroids;
	}

	public record Login(String provider, String providerId, String nickname) {
	}

	public record UserRef(Long id, String nickname) {
	}

	/**
	 * @param pricePaid 개당 구매가(원)
	 * @param reservation 보내지 않으면(null) 적혀 있던 것을 그대로 둔다. 예전 화면이 저장해도 지워지지 않는다
	 */
	public record RecordEdit(Status status, Integer quantity, Integer pricePaid, LocalDate purchasedOn, String memo,
			ReservationInfo reservation) {
	}

	/**
	 * @param shop 구매처
	 * @param releaseMonth 발매 예정 월 "2027-03"
	 * @param releaseByHand 발매월을 사용자가 직접 적었는지
	 * @param deposit 미리 낸 돈의 합계(원)
	 */
	public record ReservationInfo(String shop, String releaseMonth, Boolean releaseByHand, Integer deposit) {

		static ReservationInfo of(Reservation r) {
			return r == null ? null
					: new ReservationInfo(r.getShop(), r.getReleaseMonth(), r.isReleaseByHand(), r.getDeposit());
		}

		Reservation toEntity() {
			String month = releaseMonth == null || releaseMonth.isBlank() ? null : releaseMonth;
			if ((month != null && !month.matches("20\\d{2}-(0[1-9]|1[0-2])"))
					|| (deposit != null && (deposit < 0 || deposit > 1_000_000_000))) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "releaseMonth 2027-03 형식, deposit 0~10억");
			}
			return new Reservation(clip(shop, 50), month, Boolean.TRUE.equals(releaseByHand) && month != null, deposit);
		}
	}

	public record RecordItem(NendoroidItem nendoroid, Status status, int quantity, Integer pricePaid,
			LocalDate purchasedOn, String memo,
			ReservationInfo reservation, Instant updatedAt) {

		static RecordItem of(NendoroidRecord r) {
			return new RecordItem(NendoroidItem.of(r.getNendoroid()), r.getStatus(), r.getQuantity(), r.getPricePaid(),
					r.getPurchasedOn(), r.getMemo(),
					ReservationInfo.of(r.getReservation()), r.getUpdatedAt());
		}
	}

	/**
	 * @param title 피규어가 도감에 없을 때만 쓰는 이름. 도감에 있으면 도감의 값이 우선한다
	 */
	public record FigureEdit(Status status, Integer quantity, Integer pricePaid, LocalDate purchasedOn, String memo,
			ReservationInfo reservation, String title, String imageUrl, String series) {
	}

	public record FigureRecordItem(Long figureId, String title, String imageUrl, String series, Status status,
			int quantity, Integer pricePaid, LocalDate purchasedOn, String memo,
			ReservationInfo reservation, Instant updatedAt) {

		static FigureRecordItem of(FigureRecord r) {
			return new FigureRecordItem(r.getFigureId(), r.getTitle(), r.getImageUrl(), r.getSeries(), r.getStatus(),
					r.getQuantity(), r.getPricePaid(), r.getPurchasedOn(), r.getMemo(),
					ReservationInfo.of(r.getReservation()), r.getUpdatedAt());
		}
	}

	public record SeriesProgress(String series, long owned, long total) {
	}

	/**
	 * @param ownedKinds 보유한 종류 수
	 * @param ownedQuantity 보유 수량 합 (같은 것을 여러 개 가진 경우 포함)
	 * @param totalSpent 보유분의 구매가 × 수량 합. 구매가를 적지 않은 기록은 빠진다
	 */
	public record Stats(long ownedKinds, long ownedQuantity, long wish, long preorder, long totalSpent,
			long catalogSize, List<SeriesProgress> series) {
	}

	/** 모든 요청에 앞서 내부 토큰을 확인한다. */
	@ModelAttribute
	void authorize(@RequestHeader(name = "X-Internal-Token", required = false) String token) {
		guard.authorize(token);
	}

	/** 로그인한 사용자를 찾거나 만든다. */
	@PostMapping("/users")
	@Transactional
	public UserRef login(@RequestBody Login login) {
		if (login.provider() == null || !login.provider().matches("[a-z]{2,20}") || login.providerId() == null
				|| login.providerId().isBlank() || login.providerId().length() > 100) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "provider, providerId");
		}
		AppUser user = users.findByProviderAndProviderId(login.provider(), login.providerId())
			.orElseGet(() -> new AppUser(login.provider(), login.providerId(), Instant.now()));
		String nickname = login.nickname() == null || login.nickname().isBlank() ? null : login.nickname().strip();
		user.setNickname(nickname != null && nickname.length() > 100 ? nickname.substring(0, 100) : nickname);
		user = users.save(user);
		return new UserRef(user.getId(), user.getNickname());
	}

	/** 회원 탈퇴. 계정과 기록을 모두 지운다. */
	@DeleteMapping("/users/{userId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Transactional
	public void deleteUser(@PathVariable Long userId) {
		records.deleteByUserId(userId);
		figureRecords.deleteByUserId(userId);
		users.deleteById(userId);
	}

	/** 탈퇴한 사용자는 404다. 빈 목록을 주면 다른 기기의 웹이 브라우저 기록까지 지운다. */
	@GetMapping("/users/{userId}/records")
	@Transactional(readOnly = true)
	public PageResponse<RecordItem> list(@PathVariable Long userId, @RequestParam(required = false) Status status,
			@RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "48") int size) {
		if (!users.existsById(userId)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND);
		}
		PageRequest pageable = PageRequest.of(Math.max(page, 1) - 1, Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
				Sort.by(Sort.Order.desc("nendoroid.numberValue"), Sort.Order.desc("nendoroid.number")));
		return PageResponse.of(records.findByUser(userId, status, pageable), RecordItem::of);
	}

	/** 목록 화면의 표시용: 주어진 번호들 중 기록이 있는 것의 상태. */
	@GetMapping("/users/{userId}/records/status")
	@Transactional(readOnly = true)
	public Map<String, Status> statuses(@PathVariable Long userId, @RequestParam String numbers) {
		List<String> list = Arrays.stream(numbers.split(",")).map(String::strip).filter(s -> !s.isEmpty()).limit(100).toList();
		if (list.isEmpty()) {
			return Map.of();
		}
		return records.findStatuses(userId, list)
			.stream()
			.collect(Collectors.toMap(NendoroidRecordRepository.NumberStatus::getNumber,
					NendoroidRecordRepository.NumberStatus::getStatus));
	}

	@GetMapping("/users/{userId}/records/{number}")
	@Transactional(readOnly = true)
	public RecordItem one(@PathVariable Long userId, @PathVariable String number) {
		return records.findOne(userId, number.toLowerCase(Locale.ROOT))
			.map(RecordItem::of)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
	}

	@PutMapping("/users/{userId}/records/{number}")
	@Transactional
	public RecordItem save(@PathVariable Long userId, @PathVariable String number, @RequestBody RecordEdit edit) {
		int quantity = edit.quantity() == null ? 1 : edit.quantity();
		String memo = edit.memo() == null || edit.memo().isBlank() ? null : edit.memo().strip();
		if (edit.status() == null || quantity < 1 || quantity > 99
				|| (edit.pricePaid() != null && (edit.pricePaid() < 0 || edit.pricePaid() > 100_000_000))
				|| (memo != null && memo.length() > 500)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"status 필수, quantity 1~99, pricePaid 0~1억, memo 500자 이하");
		}
		String key = number.toLowerCase(Locale.ROOT);
		NendoroidRecord record = records.findOne(userId, key).orElseGet(() -> {
			AppUser user = users.findById(userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
			Nendoroid nendoroid = nendoroids.findByNumber(key)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
			return new NendoroidRecord(user, nendoroid);
		});
		record.update(edit.status(), quantity, edit.pricePaid(), edit.purchasedOn(), memo, Instant.now());
		if (edit.reservation() != null) {
			record.setReservation(edit.reservation().toEntity());
		}
		return RecordItem.of(records.save(record));
	}

	@DeleteMapping("/users/{userId}/records/{number}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Transactional
	public void delete(@PathVariable Long userId, @PathVariable String number) {
		records.findOne(userId, number.toLowerCase(Locale.ROOT)).ifPresent(records::delete);
	}

	@GetMapping("/users/{userId}/figure-records")
	@Transactional(readOnly = true)
	public PageResponse<FigureRecordItem> figureRecords(@PathVariable Long userId,
			@RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "48") int size) {
		PageRequest pageable = PageRequest.of(Math.max(page, 1) - 1, Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
				Sort.by(Sort.Order.desc("updatedAt"), Sort.Order.desc("id")));
		return PageResponse.of(figureRecords.findByUserId(userId, pageable), FigureRecordItem::of);
	}

	@PutMapping("/users/{userId}/figure-records/{figureId}")
	@Transactional
	public FigureRecordItem saveFigure(@PathVariable Long userId, @PathVariable Long figureId,
			@RequestBody FigureEdit edit) {
		int quantity = edit.quantity() == null ? 1 : edit.quantity();
		String memo = edit.memo() == null || edit.memo().isBlank() ? null : edit.memo().strip();
		if (edit.status() == null || quantity < 1 || quantity > 99
				|| (edit.pricePaid() != null && (edit.pricePaid() < 0 || edit.pricePaid() > 100_000_000))
				|| (memo != null && memo.length() > 500)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"status 필수, quantity 1~99, pricePaid 0~1억, memo 500자 이하");
		}
		FigureRecord record = figureRecords.findByUserIdAndFigureId(userId, figureId).orElseGet(() -> {
			AppUser user = users.findById(userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
			if (figureRecords.countByUserId(userId) >= MAX_FIGURES) {
				throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "피규어 기록은 " + MAX_FIGURES + "개까지");
			}
			return new FigureRecord(user, figureId);
		});
		Figure figure = figures.findWithWorkById(figureId).orElse(null);
		if (figure != null && !figure.getName().isEmpty()) {
			record.describe(figure.getName(), figure.getImageUrl(),
					figure.getWork() != null ? figure.getWork().getTitle() : null);
		}
		else if (record.getTitle() == null) {
			// 도감에 없는 피규어를 다른 기기에서 처음 올리는 경우: 브라우저가 갖고 있던 이름을 쓴다.
			String title = clip(edit.title(), 500);
			if (title == null) {
				throw new ResponseStatusException(HttpStatus.NOT_FOUND, "없는 피규어");
			}
			String imageUrl = clip(edit.imageUrl(), 1000);
			record.describe(title, imageUrl != null && imageUrl.matches("https?://\\S+") ? imageUrl : null,
					clip(edit.series(), 200));
		}
		record.update(edit.status(), quantity, edit.pricePaid(), edit.purchasedOn(), memo, Instant.now());
		if (edit.reservation() != null) {
			record.setReservation(edit.reservation().toEntity());
		}
		return FigureRecordItem.of(figureRecords.save(record));
	}

	@DeleteMapping("/users/{userId}/figure-records/{figureId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Transactional
	public void deleteFigure(@PathVariable Long userId, @PathVariable Long figureId) {
		figureRecords.findByUserIdAndFigureId(userId, figureId).ifPresent(figureRecords::delete);
	}

	private static String clip(String value, int max) {
		if (value == null || value.isBlank()) {
			return null;
		}
		String text = value.strip();
		return text.length() > max ? text.substring(0, max) : text;
	}

	@GetMapping("/users/{userId}/stats")
	@Transactional(readOnly = true)
	public Stats stats(@PathVariable Long userId) {
		Map<Status, NendoroidRecordRepository.StatusTotal> totals = records.totalsByStatus(userId)
			.stream()
			.collect(Collectors.toMap(NendoroidRecordRepository.StatusTotal::getStatus, t -> t));
		NendoroidRecordRepository.StatusTotal owned = totals.get(Status.OWNED);
		List<SeriesProgress> series = records.ownedBySeries(userId, PageRequest.of(0, 10))
			.stream()
			.map(s -> new SeriesProgress(s.getSeries(), s.getOwned(), nendoroids.countBySeries(s.getSeries())))
			.toList();
		return new Stats(owned != null ? owned.getKinds() : 0, owned != null ? owned.getQuantity() : 0,
				kinds(totals, Status.WISH), kinds(totals, Status.PREORDER), owned != null ? owned.getSpent() : 0,
				nendoroids.count(), series);
	}

	private static long kinds(Map<Status, NendoroidRecordRepository.StatusTotal> totals, Status status) {
		NendoroidRecordRepository.StatusTotal total = totals.get(status);
		return total != null ? total.getKinds() : 0;
	}
}
