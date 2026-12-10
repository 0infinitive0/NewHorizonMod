package newhorizon.expand.bullets.weather;

import arc.graphics.Color;
import arc.math.Mathf;
import mindustry.Vars;
import mindustry.content.Fx;
import mindustry.content.StatusEffects;
import mindustry.entities.Fires;
import mindustry.entities.Puddles;
import mindustry.entities.Units;
import mindustry.entities.bullet.BulletType;
import mindustry.game.Team;
import mindustry.gen.Bullet;
import mindustry.gen.Call;
import mindustry.gen.Puddle;
import mindustry.type.Liquid;
import mindustry.world.Tile;
import newhorizon.content.fleet.FleetLiquids;

/**
 * A local napalm rain. For {@link #duration} ticks drops of napalm fall inside {@link #radius}: enemy units in the circle burn and lose
 * {@link #unitDps} a second, enemy buildings lose {@link #buildingDps} a second, and the ground gets napalm puddles. The team that cast it is
 * spared, and nothing is put on the ground within {@link #safeRadius} of one of its buildings, so the napalm cannot start spreading in its base.
 */
public class NapalmRainBulletType extends BulletType implements newhorizon.expand.bullets.weather.Storm{
	public float radius = 144f;
	public float duration = 60f * 24f;
	/** Ticks between two drops, and between two rounds of damage. */
	public float dropInterval = 5f, hurtInterval = 12f;
	public float unitDps = 24f, buildingDps = 12f;
	public float puddleAmount = 22f;
	/** Chance that a drop on an enemy building also starts a fire. */
	public float fireChance = 0.12f;
	public float safeRadius = 6f * 8f;
	/** The spark that lights the napalm comes this many ticks before the storm ends. */
	public float igniteBefore = 20f;
	public Color color = Color.valueOf("ff8a3a");
	/** How the storm looks (the cloud, the drops and the embers). */
	public WeatherLook look;

	@Override
	public float stormRadius(){
		return radius;
	}

	public NapalmRainBulletType(){
		super(0f, 0f);
		collides = false;
		collidesTiles = false;
		hittable = false;
		absorbable = false;
		keepVelocity = false;
		hitEffect = despawnEffect = Fx.none;
		rangeOverride = 60f;
	}

	@Override
	public void init(){
		super.init();
		lifetime = duration;
	}

	@Override
	public void update(Bullet b){
		super.update(b);
		//Drops landing are only for show, and are seen on every side.
		if(look != null && b.time > WeatherDraw.formStart + 30f && b.time < duration - WeatherDraw.clearTime + 30f && b.timer.get(2, 3f)){
			float a = Mathf.random(360f), d = Mathf.sqrt(Mathf.random()) * radius;
			WeatherFx.dropSplash.at(b.x + Mathf.cosDeg(a) * d, b.y + Mathf.sinDeg(a) * d, 0f, color);
		}
		if(!Vars.net.client() && b.time >= duration - igniteBefore && b.time - arc.util.Time.delta < duration - igniteBefore) ignite(b);
		if(Vars.net.client() || b.time < 40f || b.time > duration - 30f) return;
		if(b.timer.get(0, dropInterval)) drop(b);
		if(b.timer.get(1, hurtInterval)) burn(b);
	}

	/** Whether napalm may be put on this spot: open ground, with none of the caster's buildings close. */
	public boolean safe(Bullet b, Tile t){
		return t != null && !t.solid() && !nearOwn(b, t);
	}

	/** Whether one of the caster's buildings is within the safe radius of the tile. */
	public boolean nearOwn(Bullet b, Tile t){
		boolean[] own = {false};
		Vars.indexer.eachBlock(b.team, t.worldx(), t.worldy(), safeRadius, bd -> true, bd -> own[0] = true);
		return own[0];
	}

	/** The closing spark: sets every napalm puddle in the circle alight, except the ones close to the caster's own buildings. Returns how many. */
	public int ignite(Bullet b){
		Call.effect(WeatherFx.napalmSpark, b.x, b.y, radius, color);
		int count = 0;
		int tr = (int)(radius / 8f) + 1, cx = (int)(b.x / 8f + 0.5f), cy = (int)(b.y / 8f + 0.5f);
		for(int tx = cx - tr; tx <= cx + tr; tx++){
			for(int ty = cy - tr; ty <= cy + tr; ty++){
				Tile t = Vars.world.tile(tx, ty);
				if(t == null || !Mathf.within(t.worldx(), t.worldy(), b.x, b.y, radius)) continue;
				Puddle p = Puddles.get(t);
				if(p == null || p.liquid != FleetLiquids.napalm || nearOwn(b, t)) continue;
				Fires.create(t);
				count++;
			}
		}
		return count;
	}

	protected void drop(Bullet b){
		float a = Mathf.random(360f), d = Mathf.sqrt(Mathf.random()) * radius;
		Tile t = Vars.world.tileWorld(b.x + Mathf.cosDeg(a) * d, b.y + Mathf.sinDeg(a) * d);
		if(!safe(b, t)) return;
		Liquid napalm = FleetLiquids.napalm;
		if(napalm != null) Puddles.deposit(t, napalm, puddleAmount);
		if(t.build != null && t.build.team != b.team && t.build.team != Team.derelict && Mathf.chance(fireChance)) Fires.create(t);
	}

	protected void burn(Bullet b){
		float dt = hurtInterval / 60f;
		Units.nearbyEnemies(b.team, b.x - radius, b.y - radius, radius * 2f, radius * 2f, u -> {
			if(u.dead() || u.team == Team.derelict || !u.within(b, radius + u.hitSize / 2f)) return;
			u.apply(StatusEffects.burning, 60f * 3f);
			u.damagePierce(unitDps * dt);
		});
		Vars.indexer.allBuildings(b.x, b.y, radius, bd -> {
			if(bd.team != b.team && bd.team != Team.derelict) bd.damage(b.team, buildingDps * dt);
		});
	}

	@Override
	public void draw(Bullet b){
		WeatherDraw.cloud(b, radius, duration, look);
	}
}
