package world.subculture.api.edit;

import java.util.Arrays;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import world.subculture.api.catalog.TextKeys;
import world.subculture.api.catalog.Work;
import world.subculture.api.catalog.WorkGenre;
import world.subculture.api.catalog.WorkRepository;
import world.subculture.api.nendoroid.Nendoroid;
import world.subculture.api.nendoroid.NendoroidRepository;

/** 관리자의 수정을 이 서버의 도감에 적용한다. */
@Service
public class CatalogEditor {

	private final NendoroidRepository nendoroids;

	private final WorkRepository works;

	public CatalogEditor(NendoroidRepository nendoroids, WorkRepository works) {
		this.nendoroids = nendoroids;
		this.works = works;
	}

	/** @return 고칠 것이 없거나 값이 틀리면 false */
	@Transactional
	public boolean apply(CatalogEdit edit) {
		return switch (edit.getKind()) {
			case NENDOROID_KOREAN -> edit.getValue() != null && nendoroids.findByNumber(number(edit)).map(n -> {
				editKorean(n, edit.getValue(), edit.getExtra());
				return true;
			}).orElse(false);
			case NENDOROID_GENDER -> isOneOf(Nendoroid.Gender.values(), edit.getValue())
					&& nendoroids.findByNumber(number(edit)).map(n -> {
						n.editGender(edit.getValue() == null ? null : Nendoroid.Gender.valueOf(edit.getValue()));
						return true;
					}).orElse(false);
			case WORK_GENRE -> isOneOf(WorkGenre.values(), edit.getValue()) && edit.getTarget().matches("\\d{1,18}")
					&& works.findById(Long.valueOf(edit.getTarget())).map(w -> {
						w.editGenre(edit.getValue() == null ? null : WorkGenre.valueOf(edit.getValue()));
						return true;
					}).orElse(false);
		};
	}

	/** 작품을 따로 고르지 않으므로, 적은 작품명과 같은 우리 작품이 있으면 연결한다. */
	public void editKorean(Nendoroid nendoroid, String nameKo, String seriesKo) {
		Work work = seriesKo != null ? works.findByNormKey(TextKeys.normalize(seriesKo)).orElse(null) : null;
		nendoroid.editKorean(nameKo, seriesKo, work);
	}

	private static String number(CatalogEdit edit) {
		return edit.getTarget().toLowerCase(Locale.ROOT);
	}

	private static boolean isOneOf(Enum<?>[] values, String name) {
		return name == null || Arrays.stream(values).anyMatch(v -> v.name().equals(name));
	}
}
