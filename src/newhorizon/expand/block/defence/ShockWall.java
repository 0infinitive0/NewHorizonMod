package newhorizon.expand.block.defence;

import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Lines;
import arc.math.Mathf;
import arc.util.Time;
import arc.util.Tmp;
import mindustry.Vars;
import mindustry.entities.Effect;
import mindustry.entities.Units;
import mindustry.gen.Sounds;
import mindustry.graphics.Drawf;
import mindustry.graphics.Layer;
import mindustry.ui.Bar;
import mindustry.world.blocks.defense.Wall;
import mindustry.world.meta.Stat;
import mindustry.world.meta.StatUnit;

import static mindustry.Vars.tilesize;

/**
 * A wall with a power-fed shock coil. Once charged, when an enemy unit (on the ground or in the air) comes within {@link #range}, it releases a
 * shockwave: every enemy unit in range is knocked away from the wall and takes {@link #damage}. Charging takes {@link #reload} ticks at full power.
 * The coil runs on the wall's own power store of {@link #capacity} units, which fills from the grid (the wall only draws power while it is not
 * full) and from touching walls that hold power (see {@link WallPowerShare}); so it keeps working through a power cut for as long as the store lasts.
 */
public class ShockWall extends Wall{
	public float range = 7f * tilesize;
	public float reload = 180f;
	public float damage = 25f;
	/** The speed (units per tick) a light unit is knocked away at. */
	public float knockback = 9f;
	public Color waveColor = Color.valueOf("ffd36b");
	/** The power store: ten full charges of the coil by default. */
	public float capacity = 5400f;
	/** The most power that one wall hands to a touching wall that holds power each tick. */
	public float transferRate = 30f;

	public final Effect wave = new Effect(32f, 400f, e -> {
		Draw.color(waveColor, Color.white, e.fout() * 0.4f);
		Lines.stroke(e.fout() * 4f + 0.5f);
		Lines.circle(e.x, e.y, e.finpow() * e.rotation);
		Draw.alpha(e.fout() * 0.5f);
		Lines.stroke(e.fout() * 8f);
		Lines.circle(e.x, e.y, e.finpow() * e.rotation * 0.85f);
	});

	public ShockWall(String name){
		super(name);
		hasPower = true;
		update = true;
	}

	@Override
	public void setStats(){
		super.setStats();
		stats.add(Stat.range, range / tilesize, StatUnit.blocks);
		stats.add(Stat.damage, damage);
		stats.add(Stat.reload, 60f / reload, StatUnit.perSecond);
		stats.add(Stat.powerCapacity, capacity, StatUnit.powerUnits);
	}

	/** Power the coil takes from the store each tick while it charges: what the wall is set to consume. */
	public float usage(){
		return consPower == null ? 0f : consPower.usage;
	}

	@Override
	public void setBars(){
		super.setBars();
		addBar("charge", (ShockWallBuild b) -> new Bar("stat.reload", waveColor, () -> Mathf.clamp(b.charge / reload)));
		addBar("store", (ShockWallBuild b) -> new Bar("stat.powercapacity", Color.valueOf("7fe0ff"), () -> b.store / capacity));
	}

	@Override
	public void drawPlace(int x, int y, int rotation, boolean valid){
		super.drawPlace(x, y, rotation, valid);
		Drawf.dashCircle(x * tilesize + offset, y * tilesize + offset, range, waveColor);
	}

	public class ShockWallBuild extends WallBuild implements WallPowerShare.Store{
		public float charge;
		public float glow;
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

		/** Whether an enemy unit is within range. */
		public boolean enemyNear(){
			boolean[] any = {false};
			Units.nearbyEnemies(team, x - range, y - range, range * 2f, range * 2f, u -> {
				if(!u.dead() && u.within(this, range + u.hitSize / 2f)) any[0] = true;
			});
			return any[0];
		}

		/** Releases the shockwave at once; returns how many units it hit. */
		public int shock(){
			int[] hit = {0};
			Units.nearbyEnemies(team, x - range, y - range, range * 2f, range * 2f, u -> {
				if(u.dead() || !u.within(this, range + u.hitSize / 2f)) return;
				hit[0]++;
				Tmp.v1.set(u.x - x, u.y - y);
				if(Tmp.v1.isZero()) Tmp.v1.set(1f, 0f);
				//Heavy units are knocked less far, but still moved: the change of speed is kick * (100 / mass + 0.5).
				float kick = knockback * (100f / Math.max(u.mass(), 1f) + 0.5f);
				Tmp.v1.nor().scl(kick * u.mass());
				u.impulseNet(Tmp.v1);
				u.damage(damage);
			});
			wave.at(x, y, range, waveColor);
			Sounds.explosion.at(x, y, 0.8f, 1.2f);
			charge = 0f;
			glow = 1f;
			return hit[0];
		}

		@Override
		public void updateTile(){
			glow = Math.max(0f, glow - Time.delta / 25f);
			if(store < capacity) store = Math.min(capacity, store + edelta() * usage());
			if(charge < reload){
				//The coil charges from the store, as fast as the store can feed it.
				float want = usage() * delta();
				float f = want <= 0f ? 1f : Mathf.clamp(store / want);
				store -= want * f;
				charge = Math.min(reload, charge + delta() * f);
			}
			WallPowerShare.share(this, Time.delta, transferRate);
			if(charge >= reload && store > 1f && !Vars.net.client() && timer(0, 4f) && enemyNear()) shock();
		}

		@Override
		public void draw(){
			super.draw();
			Draw.z(Layer.blockOver);
			float c = Mathf.clamp(charge / reload);
			Draw.color(waveColor, (0.12f + 0.5f * c * (0.7f + 0.3f * Mathf.absin(Time.time, 12f, 1f))) + glow * 0.4f);
			Draw.rect(region, x, y);
			Draw.reset();
		}

		@Override
		public void write(arc.util.io.Writes write){
			super.write(write);
			write.f(charge);
			write.f(store);
		}

		@Override
		public byte version(){
			return 1;
		}

		@Override
		public void read(arc.util.io.Reads read, byte revision){
			super.read(read, revision);
			charge = read.f();
			if(revision >= 1) store = read.f();
		}
	}
}
