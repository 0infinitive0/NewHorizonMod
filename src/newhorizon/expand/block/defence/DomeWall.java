package newhorizon.expand.block.defence;

import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.math.Mathf;
import arc.util.Time;
import mindustry.entities.Units;
import mindustry.graphics.Drawf;
import mindustry.graphics.Layer;
import mindustry.type.StatusEffect;
import mindustry.world.blocks.defense.Wall;
import mindustry.world.meta.Stat;
import mindustry.world.meta.StatUnit;

import static mindustry.Vars.tilesize;

/**
 * A wall that keeps flying enemies off as well as walkers. The wall stops what walks. While it is powered a dome covers it: an enemy flying unit
 * inside is held by {@link #lock} (nearly stopped) and takes {@link #dps} damage a second. Allies are not touched.
 */
public class DomeWall extends Wall{
	public float domeRadius = 5f * tilesize;
	public float dps = 30f;
	public StatusEffect lock;
	public Color domeColor = Color.valueOf("c7a4ff");

	public DomeWall(String name){
		super(name);
		hasPower = true;
		update = true;
	}

	@Override
	public void setStats(){
		super.setStats();
		stats.add(Stat.range, domeRadius / tilesize, StatUnit.blocks);
		stats.add(Stat.damage, dps, StatUnit.perSecond);
	}

	@Override
	public void drawPlace(int x, int y, int rotation, boolean valid){
		super.drawPlace(x, y, rotation, valid);
		Drawf.dashCircle(x * tilesize + offset, y * tilesize + offset, domeRadius, domeColor);
	}

	public class DomeWallBuild extends WallBuild{
		public float domeAlpha;

		@Override
		public void updateTile(){
			domeAlpha = Mathf.lerpDelta(domeAlpha, efficiency > 0.01f ? 1f : 0f, 0.05f);
			if(efficiency <= 0.01f || !timer(0, 5f)) return;

			float r = domeRadius;
			Units.nearbyEnemies(team, x - r, y - r, r * 2f, r * 2f, u -> {
				if(u.dead() || !u.isFlying() || !u.within(this, r + u.hitSize / 2f)) return;
				if(lock != null) u.apply(lock, 12f);
				u.damagePierce(dps * efficiency * 5f / 60f);
			});
		}

		@Override
		public void draw(){
			super.draw();
			if(domeAlpha < 0.02f) return;
			Draw.z(Layer.shields);
			Draw.color(domeColor, 0.07f * domeAlpha);
			Fill.circle(x, y, domeRadius);
			Draw.color(domeColor, (0.45f + 0.15f * Mathf.absin(Time.time, 25f, 1f)) * domeAlpha);
			Lines.stroke(1.4f);
			Lines.circle(x, y, domeRadius);
			Draw.reset();
		}
	}
}
