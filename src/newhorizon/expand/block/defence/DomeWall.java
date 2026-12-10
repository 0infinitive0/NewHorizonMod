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
 * The dome runs on the wall's own power store of {@link #capacity} units: it fills from the grid (the wall only draws power while it is not full)
 * and from touching walls that hold power (see {@link WallPowerShare}), and is spent while the dome is hurting a flyer, so it keeps working
 * through a power cut for as long as the store lasts. With an empty store the dome is down.
 */
public class DomeWall extends Wall{
	public float domeRadius = 5f * tilesize;
	public float dps = 30f;
	public StatusEffect lock;
	public Color domeColor = Color.valueOf("c7a4ff");
	/** The power store: about a minute of the dome at work. */
	public float capacity = 6000f;
	/** The most power that one wall hands to a touching wall that holds power each tick. */
	public float transferRate = 30f;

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
		stats.add(Stat.powerCapacity, capacity, StatUnit.powerUnits);
	}

	/** Power the dome takes from the store each tick while it is hurting a flyer: what the wall is set to consume. */
	public float usage(){
		return consPower == null ? 0f : consPower.usage;
	}

	@Override
	public void setBars(){
		super.setBars();
		addBar("store", (DomeWallBuild b) -> new mindustry.ui.Bar("stat.powercapacity", domeColor, () -> b.store / capacity));
	}

	@Override
	public void drawPlace(int x, int y, int rotation, boolean valid){
		super.drawPlace(x, y, rotation, valid);
		Drawf.dashCircle(x * tilesize + offset, y * tilesize + offset, domeRadius, domeColor);
	}

	public class DomeWallBuild extends WallBuild implements WallPowerShare.Store{
		public float domeAlpha;
		/** Power in the store. */
		public float store;

		@Override
		public float stored(){
			return store;
		}

		@Override
		public void stored(float value){
			store = value;
		}

		@Override
		public float capacity(){
			return capacity;
		}

		@Override
		public boolean shouldConsume(){
			return store < capacity;
		}

		@Override
		public void updateTile(){
			if(store < capacity) store = Math.min(capacity, store + edelta() * usage());
			WallPowerShare.share(this, Time.delta, transferRate);
			domeAlpha = Mathf.lerpDelta(domeAlpha, store > 1f ? 1f : 0f, 0.05f);
			if(store <= 1f || !timer(0, 5f)) return;

			float r = domeRadius;
			//What this round needs from the store, and how much of it the store can give.
			float want = usage() * 5f;
			float f = want <= 0f ? 1f : Mathf.clamp(store / want);
			boolean[] hit = {false};
			Units.nearbyEnemies(team, x - r, y - r, r * 2f, r * 2f, u -> {
				if(u.dead() || !u.isFlying() || !u.within(this, r + u.hitSize / 2f)) return;
				hit[0] = true;
				if(lock != null) u.apply(lock, 12f);
				u.damagePierce(dps * f * 5f / 60f);
			});
			if(hit[0]) store -= want * f;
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

		@Override
		public void write(arc.util.io.Writes write){
			super.write(write);
			write.f(store);
		}

		@Override
		public void read(arc.util.io.Reads read, byte revision){
			super.read(read, revision);
			if(revision >= 1) store = read.f();
		}

		@Override
		public byte version(){
			return 1;
		}
	}
}
