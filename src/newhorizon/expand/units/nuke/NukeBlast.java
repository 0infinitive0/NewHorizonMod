package newhorizon.expand.units.nuke;

import newhorizon.expand.units.ammo.LightenedStatus;
import arc.graphics.Color;
import arc.math.Mathf;
import arc.math.geom.Geometry;
import arc.struct.IntSet;
import arc.util.Tmp;
import mindustry.core.World;
import mindustry.gen.Building;
import mindustry.Vars;
import mindustry.content.Blocks;
import mindustry.content.Fx;
import mindustry.entities.Damage;
import mindustry.entities.Effect;
import mindustry.entities.Units;
import mindustry.game.Team;
import mindustry.gen.Sounds;
import mindustry.gen.Unit;
import mindustry.world.Block;
import mindustry.world.Tile;
import newhorizon.content.nuke.NukeFx;

import static mindustry.Vars.tilesize;

/** What a nuke does when it dies. */
public class NukeBlast{
	/**
	 * Blows the nuke up where it is. The visuals run everywhere, the damage and everything else only on the server. Damage is dealt by no
	 * team, so it hits everything in reach: enemies, allies and structures of every side, other nukes included.
	 */
	public static void explode(Unit unit, Warhead warhead, boolean active){
		float x = unit.x, y = unit.y;

		if(active){
			warhead.visual(x, y);
			if(warhead.radius >= 100f) NukeFx.aftermath.at(x, y, warhead.radius, warhead.color);
			if(warhead.radius < 100f) Effect.shake(3f, 20f, x, y);
			else Effect.shake(warhead.damage > 0f ? 14f : 5f, warhead.damage > 0f ? 90f : 30f, x, y);
			Sounds.explosion.at(x, y, 0.7f, 2.6f);
			if(warhead.damage > 0f) Fx.dynamicExplosion.at(x, y, warhead.radius / 24f);
		}else{
			NukeFx.blast.at(x, y, Warhead.inactiveRadius, Color.valueOf("ffb347"));
			Effect.shake(5f, 30f, x, y);
			Sounds.explosion.at(x, y, 1.1f, 1f);
		}

		//Bullets are simulated on every side, so what a blast leaves behind is made everywhere; the damage and the rest only on the server.
		if(active) warhead.spawn(x, y, unit.team, unit);

		if(Vars.net.client()) return;

		if(active){
			warhead.detonate(x, y, unit.team, unit);
		}else{
			//An inactive nuke's blast is stopped by walls like any explosion.
			Damage.damage(Team.derelict, x, y, Warhead.inactiveRadius, Warhead.inactiveDamage, false, true, true);
			warhead.inactiveSpecial(x, y, unit.team, unit);
		}
	}

	/**
	 * A blast that walls stop: it hurts everything in reach, whichever side, but what is behind a wall gets less. Buildings take it the way the base game's
	 * explosions spread it, through the tiles, each solid building using up as much of the blast as it has health. A unit on the ground takes the blast
	 * (full at the centre, about 40% at the edge) minus the health of every solid building on the straight line between it and the blast; a unit in
	 * the air is over the walls and takes all of it. Server side.
	 */
	public static void blast(float x, float y, float radius, float damage){
		if(Vars.net.client() || damage <= 0f) return;
		Damage.tileDamage(Team.derelict, World.toTile(x), World.toTile(y), radius / tilesize, damage);
		Units.nearby(x - radius - 64f, y - radius - 64f, (radius + 64f) * 2f, (radius + 64f) * 2f, u -> {
			if(u.dead() || !u.isAdded() || u.team == Team.derelict || !u.hittable() || !u.within(x, y, radius + u.hitSize / 2f)) return;
			float dst = Math.max(0f, u.dst(x, y));
			float amount = damage * Mathf.lerp(Math.max(0f, 1f - dst / radius), 1f, 0.4f);
			if(u.isGrounded()) amount = Math.max(0f, amount - absorbed(x, y, u.x, u.y));
			if(amount > 0f) u.damage(amount);
			//The same shove the base game's explosions give.
			Tmp.v3.set(u.x - x, u.y - y).setLength(Math.max(0f, 1f - dst / radius) * 2f / LightenedStatus.massOf(u));
			u.vel.add(Tmp.v3);
		});
	}

	private static final IntSet seen = new IntSet();

	/** The health of every solid building on the line from one point to the other: what the blast has to get through. */
	private static float absorbed(float x0, float y0, float x1, float y1){
		seen.clear();
		float[] sum = {0f};
		Vars.world.raycastEach(World.toTile(x0), World.toTile(y0), World.toTile(x1), World.toTile(y1), (tx, ty) -> {
			Building b = Vars.world.build(tx, ty);
			if(b != null && b.block.solid && b.health > 0f && seen.add(b.id)) sum[0] += b.health;
			return false;
		});
		return sum[0];
	}

	/** A blast of the given size that hurts everything, with the damage stopped by walls the way {@link #blast} does it. Server side. */
	public static void blastAt(float x, float y, float radius, float damage, Color color, boolean showEffects){
		if(showEffects){
			NukeFx.blast.at(x, y, radius, color);
			Effect.shake(14f, 90f, x, y);
			Sounds.explosion.at(x, y, 0.7f, 2.6f);
			Fx.dynamicExplosion.at(x, y, radius / 24f);
		}
		if(Vars.net.client()) return;
		blast(x, y, radius, damage);
	}

	/** Whether {@code block} can be put on the tile: it is free, the ground takes buildings, and nothing is standing where a solid one would go. */
	public static boolean canFill(Tile tile, Block block){
		if(tile == null || tile.build != null || tile.block() != Blocks.air) return false;
		if(!tile.floor().placeableOn || tile.floor().isDeep()) return false;
		return !(block.solid && Units.anyEntities(tile.worldx() - tilesize / 2f, tile.worldy() - tilesize / 2f, tilesize, tilesize, true));
	}

	/**
	 * Puts {@code block}, on {@code team}, on every free tile within {@code radius} of the point. Server side. Returns how many were placed.
	 * Tiles that something stands on, or that cannot be built on, are left as they are.
	 */
	public static int fill(float x, float y, float radius, Block block, Team team){
		if(Vars.net.client() || block == null) return 0;

		int[] count = {0};
		Geometry.circle(Vars.world.toTile(x), Vars.world.toTile(y), (int)(radius / tilesize), (tx, ty) -> {
			Tile tile = Vars.world.tile(tx, ty);
			if(!canFill(tile, block)) return;
			tile.setNet(block, team, 0);
			NukeSpawned.claim(tile.build);
			count[0]++;
		});
		return count[0];
	}
}
