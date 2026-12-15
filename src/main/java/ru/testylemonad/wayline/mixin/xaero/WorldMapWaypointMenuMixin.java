package ru.testylemonad.wayline.mixin.xaero;

import java.util.ArrayList;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import xaero.map.gui.IRightClickableElement;
import xaero.map.gui.dropdown.rightclick.RightClickOption;
import xaero.map.mods.gui.Waypoint;
import xaero.map.mods.gui.WaypointReader;

import ru.testylemonad.wayline.Wayline;
import ru.testylemonad.wayline.nav.Navigation;
import ru.testylemonad.wayline.nav.WaypointTarget;

/**
 * Adds Wayline's "Build route" entry to the right-click menu of a waypoint on
 * Xaero's World Map.
 *
 * <p>{@link WaypointReader#getRightClickOptions} builds the menu shown after a
 * right click on a waypoint (edit, teleport, share, disable, delete); the
 * injection appends Wayline's option to that list, and selecting it turns the
 * clicked waypoint into a {@link WaypointTarget} and starts planning right
 * away.
 *
 * <p>The whole hook is deliberately defensive: the injection is allowed to be
 * missing ({@code require = 0}) and the handler wraps everything in try-catch,
 * so a future Xaero version that changes the menu can only cost the menu
 * entry - never the game. All supported Wayline targets compile against the
 * same Xaero 26.x line, so one shared mixin covers them; if Xaero ever splits
 * the signature per game version, this class moves to {@code src/compat}.
 */
@Mixin(value = WaypointReader.class, remap = false)
public class WorldMapWaypointMenuMixin {
	@Inject(
			method = "getRightClickOptions(Lxaero/map/mods/gui/Waypoint;Lxaero/map/gui/IRightClickableElement;)Ljava/util/ArrayList;",
			at = @At("RETURN"),
			require = 0)
	private void wayline$addBuildRoute(Waypoint element, IRightClickableElement target,
			CallbackInfoReturnable<ArrayList<RightClickOption>> cir) {
		try {
			ArrayList<RightClickOption> options = cir.getReturnValue();

			if (options == null || element == null) {
				return;
			}

			// Name, coordinates, "Edit Waypoint" come first; the route entry
			// goes right after them, before teleport and the rest.
			int index = Math.min(3, options.size());
			options.add(index, new RightClickOption("wayline.xaero.build_route", index, target) {
				@Override
				public void onAction(Screen screen) {
					try {
						WaypointTarget waypoint = new WaypointTarget(
								element.getName(),
								element.getX(),
								element.isyIncluded() ? element.getY() : Integer.MIN_VALUE,
								element.getZ(),
								Navigation.get().dimension(),
								element.getColor(),
								element.isDisabled(),
								element.getType() == 1);
						Navigation.get().navigateTo(Minecraft.getInstance(), waypoint);
					} catch (RuntimeException | LinkageError exception) {
						Wayline.LOGGER.error("Could not start navigation from Xaero's World Map", exception);
					}
				}
			});
		} catch (RuntimeException | LinkageError exception) {
			Wayline.LOGGER.error("Could not add Wayline's route option to Xaero's waypoint menu", exception);
		}
	}
}
