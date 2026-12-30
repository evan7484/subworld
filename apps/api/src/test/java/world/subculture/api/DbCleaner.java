package world.subculture.api;

import org.springframework.stereotype.Component;

import world.subculture.api.catalog.PricePointRepository;
import world.subculture.api.catalog.ProductRepository;
import world.subculture.api.catalog.WorkRepository;
import world.subculture.api.collection.AppUserRepository;
import world.subculture.api.collection.NendoroidRecordRepository;
import world.subculture.api.nendoroid.NendoroidRepository;

/** 테스트 클래스들이 같은 메모리 DB를 쓰므로, 외래 키 순서대로 모두 비운다. */
@Component
public class DbCleaner {

	private final NendoroidRecordRepository records;

	private final AppUserRepository users;

	private final NendoroidRepository nendoroids;

	private final PricePointRepository pricePoints;

	private final ProductRepository products;

	private final WorkRepository works;

	private final world.subculture.api.collection.FigureRecordRepository figureRecords;

	private final world.subculture.api.figure.FigureRepository figures;

	private final world.subculture.api.search.SearchParser search;

	private final world.subculture.api.feedback.FeedbackRepository feedback;

	private final world.subculture.api.push.PushWatchRepository pushWatches;

	private final world.subculture.api.push.PushSubscriptionRepository pushSubscriptions;

	private final world.subculture.api.view.ProductViewRepository views;

	public DbCleaner(world.subculture.api.view.ProductViewRepository views,
			world.subculture.api.figure.FigureRepository figures,
			world.subculture.api.collection.FigureRecordRepository figureRecords,
			NendoroidRecordRepository records, AppUserRepository users, NendoroidRepository nendoroids,
			PricePointRepository pricePoints, ProductRepository products, WorkRepository works,
			world.subculture.api.search.SearchParser search,
			world.subculture.api.feedback.FeedbackRepository feedback,
			world.subculture.api.push.PushWatchRepository pushWatches,
			world.subculture.api.push.PushSubscriptionRepository pushSubscriptions) {
		this.views = views;
		this.pushWatches = pushWatches;
		this.pushSubscriptions = pushSubscriptions;
		this.feedback = feedback;
		this.search = search;
		this.figures = figures;
		this.figureRecords = figureRecords;
		this.records = records;
		this.users = users;
		this.nendoroids = nendoroids;
		this.pricePoints = pricePoints;
		this.products = products;
		this.works = works;
	}

	public void clear() {
		views.deleteAll();
		feedback.deleteAll();
		pushWatches.deleteAll();
		pushSubscriptions.deleteAll();
		figureRecords.deleteAll();
		records.deleteAll();
		users.deleteAll();
		nendoroids.deleteAll();
		pricePoints.deleteAll();
		products.deleteAll();
		figures.deleteAll();
		works.deleteAll();
		search.forgetIndex();
	}
}
