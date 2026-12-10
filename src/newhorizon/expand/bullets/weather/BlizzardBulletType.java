package newhorizon.expand.bullets.weather;

import mindustry.Vars;
import mindustry.content.Fx;
import mindustry.content.StatusEffects;
import mindustry.entities.Units;
import mindustry.entities.bullet.BulletType;
import mindustry.game.Team;
import mindustry.gen.Bullet;

/**
 * A local blizzard. For {@link #duration} ticks every enemy unit in the circle is frozen (slower, and it takes more damage) and takes a little
 * cold damage, and every enemy building in it takes some damage and is slowed: turrets fire slower and factories work slower. The team that
 * cast it is spared, and so is the neutral team.
 */
public class BlizzardBulletType extends BulletType implements newhorizon.expand.bullets.weather.Storm{
	public float radius = 170f;
	public float duration = 60f * 30f;
	/** Ticks between two rounds of effects. */
	public float interval = 12f;
	public float unitDps = 10f, buildingDps = 8f;
	/** How long the freeze lasts after the last round that reached a unit, in ticks. */
	public float chillTime = 60f * 3f;
	/** The slow-down put on enemy buildings (the share of normal speed they keep) and how long it lasts after each round. */
	public float buildingSpeed = 0.5f, slowTime = 30f;
	public WeatherLook look;

	@Override
	public float stormRadius(){
		return radius;
	}

	public BlizzardBulletType(){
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
		if(Vars.net.client() || b.time < 40f || b.time > duration - 30f || !b.timer.get(0, interval)) return;
		float dt = interval / 60f;
		Units.nearbyEnemies(b.team, b.x - radius - 16f, b.y - radius - 16f, radius * 2f + 32f, radius * 2f + 32f, u -> {
			if(u.dead() || u.team == Team.derelict || !u.within(b, radius + u.hitSize / 2f)) return;
			u.apply(StatusEffects.freezing, chillTime);
			u.damagePierce(unitDps * dt);
		});
		Vars.indexer.allBuildings(b.x, b.y, radius, bd -> {
			if(bd.team == b.team || bd.team == Team.derelict) return;
			bd.damage(b.team, buildingDps * dt);
			bd.applySlowdown(buildingSpeed, slowTime);
		});
	}

	@Override
	public void draw(Bullet b){
		WeatherDraw.cloud(b, radius, duration, look);
	}
}
