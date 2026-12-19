package com.nucleus.client.divan;

import com.nucleus.NucleusLog;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import com.nucleus.NucleusMod;
import com.nucleus.client.hollows.HollowsDetector;
import com.nucleus.client.jackpot.JackpotAnimation;
import com.nucleus.client.waypoints.WaypointRenderer;

/**
 * Mines of Divan treasure renderer, same gizmo style as temple waypoints.
 * Box + distance label, solver spots only, with an optional line from the
 * crosshair and drawing through walls (both settings, on by default).
 * The spot is worked out from the Metal Detector's own distance readings,
 * the same as a waypoint you place yourself, so showing it through blocks
 * reveals nothing the game didn't tell you (see README "Hypixel rules").
 */
public final class DivanChestRenderer {
	private DivanChestRenderer() {
	}

	public static void register() {
		LevelRenderEvents.BEFORE_GIZMOS.register(context -> render());
	}

	private static void render() {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null || client.player == null) {
			return;
		}
		if (!NucleusMod.CONFIG.reap3rEnabled) {
			return;
		}
		if (!NucleusMod.CONFIG.divanChestEnabled) {
			return;
		}
		if (!HollowsDetector.inMinesOfDivan(client)) {
			return;
		}
		if (JackpotAnimation.cinematicActive()) {
			return;
		}
		java.util.List<BlockPos> allowed = DivanDetectorSolver.visibleSpots();
		if (allowed.isEmpty() && DivanDetectorSolver.lastRealSpot() == null) {
			return;
		}
		boolean text = NucleusMod.CONFIG.divanChestText;
		int color = NucleusMod.CONFIG.divanChestColor;
		boolean walls = NucleusMod.CONFIG.divanThroughWalls;
		boolean tracer = NucleusMod.CONFIG.divanTracer;
		// Line end: a point just in front of the camera. Starting exactly
		// at the camera gets cut off by the near plane and vanishes.
		Vec3 crosshair = null;
		if (tracer) {
			try {
				var cam = client.gameRenderer.mainCamera();
				Vec3 camPos = cam.position();
				org.joml.Vector3fc fwd = cam.forwardVector();
				crosshair = new Vec3(camPos.x + fwd.x() * 2.0, camPos.y + fwd.y() * 2.0, camPos.z + fwd.z() * 2.0);
			} catch (Exception ex) {
				NucleusLog.ignored(ex);
			}
		}
		float outlineWidth = NucleusMod.CONFIG.waypointOutlineWidth;
		if (outlineWidth < 0.5f) {
			outlineWidth = 0.5f;
		} else if (outlineWidth > 10.0f) {
			outlineWidth = 10.0f;
		}
		int fill = (0x55 << 24) | (color & 0x00FFFFFF);

		Vec3 eye = client.player.getEyePosition();
		// Near waypoints without a real chest close by are already filtered
		// out (the ghost marker below remembers the last real one instead).
		if (!allowed.isEmpty()) {
			// Primary = nearest: full box + text. The rest render
			// dimmed (box only) so a wide set stays
			// readable while walking it down.
			BlockPos primary = null;
			double bestDist = Double.MAX_VALUE;
			for (BlockPos pos : allowed) {
				double d = eye.distanceTo(Vec3.atCenterOf(pos));
				if (d < bestDist) {
					bestDist = d;
					primary = pos;
				}
			}
			int dimOutline = WaypointRenderer.dimColor(color, 0.35f);
			int dimFill = (0x22 << 24) | (WaypointRenderer.dimColor(color, 0.35f) & 0x00FFFFFF);
			for (BlockPos pos : allowed) {
				try {
					Vec3 center = Vec3.atCenterOf(pos);
					if (pos.equals(primary)) {
						AABB box = new AABB(pos).inflate(0.02);
						var boxProps = Gizmos.cuboid(box, GizmoStyle.strokeAndFill(color, outlineWidth, fill));
						if (walls) {
							boxProps.setAlwaysOnTop();
						}
						if (crosshair != null) {
							var lineProps = Gizmos.line(center, crosshair, color);
							if (walls) {
								lineProps.setAlwaysOnTop();
							}
						}
						if (text) {
							double dist = eye.distanceTo(center);
							String label = "Treasure §7(" + (int) dist + "m)";
							var textProps = Gizmos.billboardTextOverBlock(label, pos, 1, color, 1.0f);
							if (walls) {
								textProps.setAlwaysOnTop();
							}
						}
					} else {
						AABB box = new AABB(pos).inflate(0.02);
						var boxProps = Gizmos.cuboid(box, GizmoStyle.strokeAndFill(dimOutline, outlineWidth, dimFill));
						if (walls) {
							boxProps.setAlwaysOnTop();
						}
					}
				} catch (Exception e) {
					NucleusMod.LOGGER.debug("Divan predict gizmo failed: {}", e.getMessage());
					return;
				}
			}
			// Close 50/50: two candidates within 8 blocks share one dimmed
			// midpoint marker so you walk between them, not past them.
			if (allowed.size() == 2) {
				try {
					BlockPos a = allowed.get(0);
					BlockPos b = allowed.get(1);
					double dx = (a.getX() + 0.5) - (b.getX() + 0.5);
					double dy = (a.getY() + 0.5) - (b.getY() + 0.5);
					double dz = (a.getZ() + 0.5) - (b.getZ() + 0.5);
					if (dx * dx + dy * dy + dz * dz <= 64.0) {
						Vec3 mid = new Vec3(
							(a.getX() + 0.5 + b.getX() + 0.5) / 2.0,
							(a.getY() + 0.5 + b.getY() + 0.5) / 2.0,
							(a.getZ() + 0.5 + b.getZ() + 0.5) / 2.0);
						AABB box = new AABB(
							mid.x - 0.5, mid.y - 0.5, mid.z - 0.5,
							mid.x + 0.5, mid.y + 0.5, mid.z + 0.5);
						var midProps = Gizmos.cuboid(box, GizmoStyle.strokeAndFill(dimOutline, outlineWidth, dimFill));
						if (walls) {
							midProps.setAlwaysOnTop();
						}
					}
				} catch (Exception ex) {
					NucleusLog.ignored(ex);
				}
			}
			return;
		}
		// Burner ghost: nothing real rendered — one dim box where the last
		// real waypoint was, no text, until a real one
		// appears. Also covers the emptied set (walked-up clear), so the
		// marker is never wiped just for getting close.
		{
			BlockPos ghost = DivanDetectorSolver.lastRealSpot();
			if (ghost != null) {
				try {
					int dimOutline = WaypointRenderer.dimColor(color, 0.35f);
					int dimFill = (0x22 << 24) | (WaypointRenderer.dimColor(color, 0.35f) & 0x00FFFFFF);
					AABB box = new AABB(ghost).inflate(0.02);
					var ghostProps = Gizmos.cuboid(box, GizmoStyle.strokeAndFill(dimOutline, outlineWidth, dimFill));
					if (walls) {
						ghostProps.setAlwaysOnTop();
					}
				} catch (Exception ex) {
					NucleusLog.ignored(ex);
				}
			}
		}
	}
}
