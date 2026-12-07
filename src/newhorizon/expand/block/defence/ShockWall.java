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
 */
public class ShockWall extends Wall{
	public float range = 7f * tilesize;
	public float reload = 180f;
	public float damage = 25f;
	/** The speed (units per tick) a light unit is knocked away at. */
	public float knockback = 9f;
	public Color waveColor = Color.valueOf("ffd36b");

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
	}

	@Override
	public void setBars(){
		super.setBars();
		addBar("charge", (ShockWallBuild b) -> new Bar("stat.reload", waveColor, () -> Mathf.clamp(b.charge / reload)));
	}

	@Override
	public void drawPlace(int x, int y, int rotation, boolean valid){
		super.drawPlace(x, y, rotation, valid);
		Drawf.dashCircle(x * tilesize + offset, y * tilesize + offset, range, waveColor);
	}

	public class ShockWallBuild extends WallBuild{
		public float charge;
		public float glow;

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
			if(charge < reload) charge = Math.min(reload, charge + delta() * efficiency);
			if(charge >= reload && efficiency > 0.01f && !Vars.net.client() && timer(0, 4f) && enemyNear()) shock();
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
		}

		@Override
		public void read(arc.util.io.Reads read, byte revision){
			super.read(read, revision);
			charge = read.f();
		}
	}
}
