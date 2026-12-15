package ru.testylemonad.wayline.nav;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import ru.testylemonad.wayline.Wayline;

/**
 * Runs A* off the render thread.
 *
 * <p>Two daemon threads, below normal priority, are used for the whole game
 * session. Only the newest request is ever finished: submitting a new job
 * invalidates the previous one, which then stops at its next checkpoint. The
 * clipboard of results is a single slot, so the client thread never waits and
 * never blocks on a lock that the planner holds.
 */
public final class RoutePlanner {
	private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2, new ThreadFactory() {
		private final AtomicInteger counter = new AtomicInteger();

		@Override
		public Thread newThread(Runnable runnable) {
			Thread thread = new Thread(runnable, "Wayline-Pathfinder-" + counter.incrementAndGet());
			thread.setDaemon(true);
			thread.setPriority(Thread.NORM_PRIORITY - 1);
			return thread;
		}
	});

	private static final AtomicLong LATEST = new AtomicLong();
	private static final AtomicReference<Outcome> RESULT = new AtomicReference<>();

	private RoutePlanner() {
	}

	/** Why a request produced no route. */
	public enum Status {
		READY,
		NO_PATH,
		CANCELLED
	}

	public record Outcome(long id, Status status, Route route) {
	}

	/**
	 * Queue a walking search. The returned id is handed back by {@link #poll(long)}.
	 *
	 * <p>The start position is the player's exact feet position: the search
	 * works on the block under the player, while the finished route keeps the
	 * exact point so the ribbon starts where the player actually stands.
	 */
	public static long submit(RegionSnapshot world, MovementProfile profile, PathFinder.Params params,
			double startX, double startY, double startZ, int goalX, int goalY, int goalZ,
			WaypointTarget target, String dimension) {
		long id = LATEST.incrementAndGet();
		EXECUTOR.execute(() -> compute(id, world, profile, params,
				startX, startY, startZ, goalX, goalY, goalZ, target, dimension));
		return id;
	}

	private static void compute(long id, RegionSnapshot world, MovementProfile profile, PathFinder.Params params,
			double startX, double startY, double startZ, int goalX, int goalY, int goalZ,
			WaypointTarget target, String dimension) {
		try {
			if (LATEST.get() != id) {
				return;
			}

			PathFinder.Result result = PathFinder.find(world, profile, params,
					(int) Math.floor(startX), (int) Math.floor(startY), (int) Math.floor(startZ),
					goalX, goalY, goalZ);

			if (LATEST.get() != id) {
				return;
			}

			if (result.nodes().length < 2) {
				RESULT.set(new Outcome(id, Status.NO_PATH, null));
				return;
			}

			int[] smoothed = PathSmoother.smooth(world, profile, result.nodes());
			Route route = smoothed.length >= 2
					? Route.fromNodes(world, smoothed, startX, startY, startZ, target, dimension, result.partial())
					: null;

			if (route == null) {
				RESULT.set(new Outcome(id, Status.NO_PATH, null));
				return;
			}

			Wayline.LOGGER.debug("Route planned in {} ms, {} nodes expanded, {} blocks, partial={}",
					result.millis(), result.expanded(), Math.round(route.length()), result.partial());
			RESULT.set(new Outcome(id, Status.READY, route));
		} catch (RuntimeException exception) {
			Wayline.LOGGER.error("The route planner failed", exception);
			RESULT.set(new Outcome(id, Status.NO_PATH, null));
		}
	}

	/** The outcome of a request, or {@code null} while it is still running. */
	public static Outcome poll(long id) {
		Outcome outcome = RESULT.get();

		if (outcome == null || outcome.id() != id) {
			return null;
		}

		if (RESULT.compareAndSet(outcome, null)) {
			return outcome;
		}

		return null;
	}

	/** Drop whatever is running or finished. */
	public static void cancel() {
		LATEST.incrementAndGet();
		RESULT.set(null);
	}
}
