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
 * <p>Every vertex of the route becomes one element, in order, each one knowing
 * the vertex before it: the painter turns two consecutive elements into one
 * drawn segment, which is what makes the route read as a solid line instead of
 * scattered dots. Very long routes are thinned by a fixed stride (the goal is
 * always kept) so a single frame can never hand Xaero hundreds of elements.
 */
final class RouteMapProvider extends MinimapElementRenderProvider<RouteMapElement, Object> {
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

		int size = route.size();
		RoutePoint end = route.point(size - 1);
		int stride = Math.max(1, (int) Math.ceil(size / (double) (MAX_ELEMENTS - 1)));
		RoutePoint previous = null;

		for (int i = 0; i < size; i += stride) {
			RoutePoint point = route.point(i);
			previous = add(point, previous, false);
		}

		if (previous != end) {
			add(end, previous, true);
		} else if (!elements.isEmpty()) {
			// The stride landed exactly on the destination: mark that vertex as the goal.
			RouteMapElement last = elements.remove(elements.size() - 1);
			elements.add(new RouteMapElement(last.x(), last.y(), last.z(), last.prevX(), last.prevZ(), true));
		}
	}

	private RoutePoint add(RoutePoint point, RoutePoint previous, boolean goal) {
		double prevX = previous == null ? point.x() : previous.x();
		double prevZ = previous == null ? point.z() : previous.z();
		elements.add(new RouteMapElement(point.x(), point.y(), point.z(), prevX, prevZ, goal));
		return point;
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
