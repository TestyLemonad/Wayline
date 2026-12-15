package ru.testylemonad.wayline.xaero;

import java.util.ArrayList;
import java.util.List;

import xaero.hud.minimap.element.render.MinimapElementRenderLocation;
import xaero.hud.minimap.element.render.MinimapElementRenderProvider;

import ru.testylemonad.wayline.config.WaylineConfig;
import ru.testylemonad.wayline.nav.Navigation;
import ru.testylemonad.wayline.nav.Route;
import ru.testylemonad.wayline.nav.RoutePoint;

/**
 * Feeds the current route to Xaero's element pipeline.
 *
 * <p>The route is resampled for every frame it is drawn: a dot every few blocks
 * (and one on the destination) keeps the minimap readable at any zoom without
 * handing Xaero hundreds of elements per frame.
 */
final class RouteMapProvider extends MinimapElementRenderProvider<RouteMapElement, Object> {
	/** Distance between two dots on the map, in blocks. */
	private static final double DOT_SPACING = 4.0D;
	/** Safety cap so a very long route cannot stall the frame. */
	private static final int MAX_ELEMENTS = 512;

	private final List<RouteMapElement> elements = new ArrayList<>();
	private int cursor;

	@Override
	public void begin(MinimapElementRenderLocation location, Object context) {
		elements.clear();
		cursor = 0;

		if (!WaylineConfig.get().showOnXaeroMaps) {
			return;
		}

		Navigation navigation = Navigation.get();
		Route route = navigation.route();

		if (route == null || !navigation.isNavigating() || !route.dimension().equals(navigation.dimension())) {
			return;
		}

		double travelled = 0.0D;
		double nextDot = 0.0D;

		for (int i = 0; i < route.size() && elements.size() < MAX_ELEMENTS; i++) {
			RoutePoint point = route.point(i);

			if (i > 0) {
				travelled += route.point(i - 1).distanceTo(point);
			}

			if (travelled + 1.0E-4D < nextDot) {
				continue;
			}

			nextDot = travelled + DOT_SPACING;
			elements.add(new RouteMapElement(point.x(), point.y(), point.z(), false));
		}

		RoutePoint end = route.point(route.size() - 1);
		elements.add(new RouteMapElement(end.x(), end.y(), end.z(), true));
	}

	@Override
	public boolean hasNext(MinimapElementRenderLocation location, Object context) {
		return cursor < elements.size();
	}

	@Override
	public RouteMapElement getNext(MinimapElementRenderLocation location, Object context) {
		return elements.get(cursor++);
	}

	@Override
	public void end(MinimapElementRenderLocation location, Object context) {
		cursor = 0;
		elements.clear();
	}
}
