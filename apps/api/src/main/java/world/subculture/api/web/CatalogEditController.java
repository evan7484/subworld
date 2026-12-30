package world.subculture.api.web;

import java.time.Instant;

import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import world.subculture.api.edit.CatalogEdit;
import world.subculture.api.edit.CatalogEditRepository;
import world.subculture.api.edit.CatalogEditor;

/** 공개 사이트에서 관리자가 도감을 고친다. 웹 서버가 관리자인지 확인한 뒤에 부른다. 바로 적용하고, 원본에 옮길 내역을 남긴다. */
@RestController
@RequestMapping("/api/internal/catalog-edits")
public class CatalogEditController {

	private final CatalogEditor editor;

	private final CatalogEditRepository edits;

	private final InternalGuard guard;

	public CatalogEditController(CatalogEditor editor, CatalogEditRepository edits, InternalGuard guard) {
		this.editor = editor;
		this.edits = edits;
		this.guard = guard;
	}

	/** @param value,extra 종류마다 뜻이 다르다 ({@link CatalogEdit.Kind}) */
	public record Edit(CatalogEdit.Kind kind, String target, String value, String extra) {
	}

	@PostMapping
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Transactional
	public void edit(@RequestHeader(name = "X-Internal-Token", required = false) String token, @RequestBody Edit body) {
		guard.authorize(token);
		String value = blankToNull(body.value());
		String extra = blankToNull(body.extra());
		if (body.kind() == null || body.target() == null || body.target().isBlank() || body.target().length() > 20
				|| (value != null && value.length() > 200) || (extra != null && extra.length() > 200)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
		}
		CatalogEdit edit = new CatalogEdit(body.kind(), body.target(), value, extra, Instant.now());
		if (!editor.apply(edit)) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "고칠 것이 없거나 값이 틀림");
		}
		edits.save(edit);
	}

	private static String blankToNull(String text) {
		return text == null || text.isBlank() ? null : text.strip();
	}
}
