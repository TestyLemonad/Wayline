package ru.testylemonad.wayline.nav;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import ru.testylemonad.wayline.compat.VersionedMessages;
import ru.testylemonad.wayline.compat.VersionedWorld;
import ru.testylemonad.wayline.config.WaylineConfig;
import ru.testylemonad.wayline.xaero.XaeroWaypoints;

/**
 * The whole navigation state machine: which waypoint is selected, whether a
 * snapshot is being taken, whether a search is running, and how far along the
 * route the player is.
 *
 * <p>Everything here runs on the client thread and is cheap per tick: a slice
 * of the world is sampled, a finished search is picked up, and at most a
 * nearest point search over the route is done.
 */
public final class Navigation {
	public enum State {
		IDLE,
		SAMPLING,
		PLANNING,
		NAVIGATING
	}

	private static final Navigation INSTANCE = new Navigation();
	private static final int WAYPOINT_CACHE_TICKS = 100;
	private static final double ARRIVAL_RADIUS = 4.0D;
	private static final double ARRIVAL_HEIGHT = 6.0D;

	private State state = State.IDLE;
	private WaypointTarget target;
	private Route route;
	private SnapshotBuilder builder;
	private long requestId;
	private int routeIndex = -1;
	private int replanCooldown;
	private int infoCooldown;
	private int cacheAge = Integer.MAX_VALUE;
	private List<WaypointTarget> waypoints = List.of();
	private int selected = -1;
	private String dimension = "minecraft:overworld";
	private String lastFailure = "wayline.reason.blocked";

	private Navigation() {
	}

	public static Navigation get() {
		return INSTANCE;
	}

	public State state() {
		return state;
	}

	public Route route() {
		return route;
	}

	public WaypointTarget target() {
		return target;
	}

	public String dimension() {
		return dimension;
	}

	public boolean isNavigating() {
		return state == State.NAVIGATING && route != null;
	}

	// ---------------------------------------------------------------------
	// tick
	// ---------------------------------------------------------------------

	public void tick(Minecraft client) {
		WaylineConfig config = WaylineConfig.get();

		if (!config.enabled) {
			if (state != State.IDLE) {
				reset();
			}

			return;
		}

		LocalPlayer player = client.player;
		ClientLevel level = client.level;

		if (player == null || level == null) {
			if (state != State.IDLE) {
				reset();
			}

			return;
		}

		String currentDimension = VersionedWorld.dimensionId(level.dimension()).toString();

		if (!currentDimension.equals(dimension)) {
			dimension = currentDimension;

			if (state != State.IDLE) {
				reset();
				return;
			}
		}

		if (cacheAge < Integer.MAX_VALUE) {
			cacheAge++;
		}

		if (replanCooldown > 0) {
			replanCooldown--;
		}

		if (infoCooldown > 0) {
			infoCooldown--;
		}

		switch (state) {
			case SAMPLING -> tickSampling(client, level, player, config);
			case PLANNING -> tickPlanning(client, config);
			case NAVIGATING -> tickNavigating(client, player, config);
			default -> {
			}
		}
	}

	private void tickSampling(Minecraft client, ClientLevel level, LocalPlayer player, WaylineConfig config) {
		if (builder == null || target == null) {
			reset();
			return;
		}

		if (!builder.step(level, config.sampleBudgetPerTick)) {
			if (config.showActionBar && infoCooldown == 0) {
				VersionedMessages.overlay(client.player, Component.translatable("wayline.hud.planning",
						displayName(target)));
				infoCooldown = config.actionBarIntervalTicks;
			}

			return;
		}

		RegionSnapshot snapshot = builder.snapshot();
		builder = null;

		int goalY = target.hasHeight()
				? target.y()
				: SnapshotBuilder.surfaceY(snapshot, target.x(), target.z(), (int) Math.floor(player.getY()));
		MovementProfile profile = profile(player, config);
		double straightDistance = Math.sqrt(Math.pow(target.x() - player.getX(), 2.0D)
				+ Math.pow(target.z() - player.getZ(), 2.0D));

		if (profile.elytra() && straightDistance >= config.elytraMinDistance) {
			Route glide = ElytraRouter.build(snapshot, target, dimension, profile,
					(int) Math.floor(player.getX()), (int) Math.floor(player.getY()), (int) Math.floor(player.getZ()),
					target.x(), goalY, target.z());

			if (glide != null) {
				accept(client, glide);
				return;
			}
		}

		PathFinder.Params params = PathFinder.Params.of(config.maxFallDistance, config.maxSearchNodes, config.maxSearchMillis);
		requestId = RoutePlanner.submit(snapshot, profile, params,
				player.getX(), player.getY(), player.getZ(),
				target.x(), goalY, target.z(), target, dimension);
		state = State.PLANNING;
	}

	private void tickPlanning(Minecraft client, WaylineConfig config) {
		RoutePlanner.Outcome outcome = RoutePlanner.poll(requestId);

		if (outcome == null) {
			return;
		}

		if (outcome.status() == RoutePlanner.Status.READY && outcome.route() != null) {
			accept(client, outcome.route());
			return;
		}

		state = State.IDLE;
		route = null;
		Component name = target == null ? Component.empty() : displayName(target);
		message(client, "wayline.message.planning_failed", name, Component.translatable(lastFailure));
	}

	private void tickNavigating(Minecraft client, LocalPlayer player, WaylineConfig config) {
		Route current = route;

		if (current == null || target == null) {
			reset();
			return;
		}

		double px = player.getX();
		double py = player.getY() + 0.5D;
		double pz = player.getZ();
		int index = current.nearestIndex(px, py, pz, routeIndex);
		routeIndex = index;

		double toTargetX = target.x() + 0.5D - px;
		double toTargetZ = target.z() + 0.5D - pz;
		double horizontalToTarget = Math.sqrt(toTargetX * toTargetX + toTargetZ * toTargetZ);
		boolean closeEnough = horizontalToTarget <= ARRIVAL_RADIUS
				&& (!target.hasHeight() || Math.abs(target.y() - py) <= ARRIVAL_HEIGHT);

		if (closeEnough) {
			message(client, "wayline.message.arrived", displayName(target));
			reset();
			return;
		}

		double offRoute = current.distanceFrom(px, py, pz, index);
		double remaining = current.remaining(px, py, pz, index);
		boolean routeExhausted = remaining <= 3.0D;

		if (routeExhausted || (offRoute > config.replanDeviation && replanCooldown <= 0)) {
			replanCooldown = config.replanCooldownTicks;
			beginPlanning(client, false);
			return;
		}

		if (config.showActionBar && infoCooldown == 0) {
			VersionedMessages.overlay(client.player, Component.translatable("wayline.hud.line",
					displayName(target),
					Math.round(remaining),
					Route.formatDuration(remaining / Math.max(0.1D, averageSpeed(current, config))),
					Component.translatable(current.mode() == Route.Mode.ELYTRA
							? "wayline.message.elytra"
							: "wayline.message.walking")));
			infoCooldown = config.actionBarIntervalTicks;
		}
	}

	private static double averageSpeed(Route route, WaylineConfig config) {
		double seconds = route.estimatedSeconds(config);
		return seconds <= 0.0D ? config.walkSpeed : route.length() / seconds;
	}

	// ---------------------------------------------------------------------
	// commands
	// ---------------------------------------------------------------------

	/** Start navigating to the selected waypoint, or stop when already navigating. */
	public void toggle(Minecraft client) {
		if (state != State.IDLE) {
			cancel(client);
			return;
		}

		refreshWaypoints(client, true);

		if (waypoints.isEmpty()) {
			lastFailure = "wayline.reason.blocked";
			message(client, "wayline.message.no_xaero");
			return;
		}

		if (selected < 0 || selected >= waypoints.size()) {
			selected = 0;
		}

		target = waypoints.get(selected);
		beginPlanning(client, true);
	}

	/**
	 * Navigate straight to the given waypoint, whatever is selected in the
	 * list. Used by Xaero's World Map menu, where the player points at one
	 * concrete waypoint and asks for a route to it.
	 */
	public void navigateTo(Minecraft client, WaypointTarget waypoint) {
		refreshWaypoints(client, true);
		selected = -1;

		for (int i = 0; i < waypoints.size(); i++) {
			WaypointTarget candidate = waypoints.get(i);

			if (candidate.x() == waypoint.x()
					&& candidate.y() == waypoint.y()
					&& candidate.z() == waypoint.z()
					&& candidate.name().equals(waypoint.name())) {
				selected = i;
				break;
			}
		}

		target = waypoint;
		beginPlanning(client, true);
	}

	/** Select the next waypoint of the list; re-plans when the player is already navigating. */
	public void cycleWaypoint(Minecraft client) {
		refreshWaypoints(client, true);

		if (waypoints.isEmpty()) {
			message(client, "wayline.message.no_xaero");
			return;
		}

		selected = (selected + 1) % waypoints.size();
		target = waypoints.get(selected);
		message(client, "wayline.message.target", displayName(target), Math.round(distanceTo(client, target)));

		if (state != State.IDLE) {
			beginPlanning(client, true);
		}
	}

	public void cancel(Minecraft client) {
		if (state == State.IDLE) {
			return;
		}

		reset();
		message(client, "wayline.message.cancelled");
	}

	/** Re-read the waypoint files and the settings. */
	public int reload(Minecraft client) {
		WaylineConfig.load();
		refreshWaypoints(client, true);
		return waypoints.size();
	}

	public void reset() {
		RoutePlanner.cancel();
		state = State.IDLE;
		route = null;
		builder = null;
		routeIndex = -1;
		infoCooldown = 0;
	}

	private void beginPlanning(Minecraft client, boolean announce) {
		LocalPlayer player = client.player;
		ClientLevel level = client.level;

		if (player == null || level == null || target == null) {
			return;
		}

		WaylineConfig config = WaylineConfig.get();
		RoutePlanner.cancel();
		route = null;
		routeIndex = -1;
		int startY = (int) Math.floor(player.getY());
		int goalY = target.hasHeight() ? target.y() : startY;
		builder = SnapshotBuilder.create(level, player.blockPosition().getX(), startY, player.blockPosition().getZ(),
				target.x(), goalY, target.z(), config);
		state = State.SAMPLING;
		infoCooldown = 0;

		if (announce) {
			message(client, "wayline.message.planning", displayName(target));
		}
	}

	private void accept(Minecraft client, Route planned) {
		route = planned;
		state = State.NAVIGATING;
		routeIndex = -1;
		replanCooldown = WaylineConfig.get().replanCooldownTicks;
		infoCooldown = 0;
		lastFailure = planned.partial() ? "wayline.reason.budget" : "wayline.reason.blocked";
		message(client, "wayline.message.route_ready",
				displayName(planned.target()),
				Math.round(planned.length()),
				Route.formatDuration(planned.estimatedSeconds(WaylineConfig.get())),
				Component.translatable(planned.mode() == Route.Mode.ELYTRA
						? "wayline.message.elytra"
						: "wayline.message.walking"));
	}

	// ---------------------------------------------------------------------
	// helpers
	// ---------------------------------------------------------------------

	private void refreshWaypoints(Minecraft client, boolean force) {
		if (!force && cacheAge < WAYPOINT_CACHE_TICKS) {
			return;
		}

		waypoints = XaeroWaypoints.load(client);
		cacheAge = 0;

		if (selected >= waypoints.size()) {
			selected = waypoints.isEmpty() ? -1 : 0;
		}
	}

	public List<WaypointTarget> waypoints() {
		if (cacheAge > WAYPOINT_CACHE_TICKS) {
			refreshWaypoints(Minecraft.getInstance(), false);
		}

		return waypoints;
	}

	private static double distanceTo(Minecraft client, WaypointTarget waypoint) {
		LocalPlayer player = client.player;

		if (player == null) {
			return 0.0D;
		}

		return waypoint.distanceTo(player.getX(), player.getY(), player.getZ());
	}

	private static MovementProfile profile(LocalPlayer player, WaylineConfig config) {
		// Falls of any depth are only safe with a working elytra in the chest
		// (a broken one cannot glide) or while actually flying in creative.
		// Everything else must respect config.maxFallDistance.
		ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
		boolean workingElytra = chest.is(Items.ELYTRA) && chest.getDamageValue() < chest.getMaxDamage();
		boolean flying = player.getAbilities().flying;
		boolean elytra = (config.useElytra && workingElytra) || flying;
		return new MovementProfile(elytra, config.allowJumping, config.allowLadders, config.allowWater, config.allowDangerousBlocks);
	}

	/** The waypoint name as a component; Xaero's own waypoints store a translation key. */
	public static Component displayName(WaypointTarget waypoint) {
		String name = waypoint.name();
		return name.startsWith("gui.") || name.startsWith("wayline.") || name.startsWith("multiplayer.")
				? Component.translatable(name)
				: Component.literal(name);
	}

	public static void message(Minecraft client, String key, Object... arguments) {
		if (client.player == null) {
			return;
		}

		VersionedMessages.system(client.player, Component.translatable(key, arguments));
	}
}
