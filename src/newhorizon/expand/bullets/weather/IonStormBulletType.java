package newhorizon.expand.bullets.weather;

import arc.graphics.Color;
import arc.math.Mathf;
import mindustry.Vars;
import mindustry.content.Fx;
import mindustry.entities.Lightning;
import mindustry.entities.Units;
import mindustry.entities.bullet.BulletType;
import mindustry.game.Team;
import mindustry.gen.Bullet;
import mindustry.gen.Call;
import newhorizon.content.nuke.NukeStatus;

/**
 * A local ion storm. For {@link #duration} ticks every enemy unit in the circle is held in an electromagnetic pulse (the EMP Shock status:
 * nearly stopped, weapons off) and takes a little damage; every enemy building that uses or makes power is switched off while it is in the storm;
 * and blue-violet arcs now and then strike enemies in it. The team that cast it and the neutral team are spared.
 */
public class IonStormBulletType extends BulletType implements newhorizon.expand.bullets.weather.Storm{
	public float radius = 160f;
	public float duration = 60f * 20f;
	/** Ticks between two rounds of effects, and how long the pulse lasts on a unit after the last round that reached it. */
	public float interval = 12f, shockTime = 40f;
	/** How long a building stays off after the last round that reached it (see PowerCut). */
	public float offTime = 45f;
	public float unitDps = 6f, buildingDps = 3f;
	/** Ticks between two arcs, and what an arc does. */
	public float arcInterval = 24f, arcDamage = 14f;
	public int arcLength = 10;
	public Color color = Color.valueOf("b58cff");
	public WeatherLook look;

	@Override
	public float stormRadius(){
		return radius;
	}

	public IonStormBulletType(){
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
		if(Vars.net.client() || b.time < 40f || b.time > duration - 30f) return;
		if(b.timer.get(0, interval)) pulse(b);
		if(b.timer.get(1, arcInterval)) arc(b);
	}

	/** One round: the pulse on every enemy unit, the power cut on every enemy building. */
	protected void pulse(Bullet b){
		float dt = interval / 60f;
		Units.nearbyEnemies(b.team, b.x - radius - 16f, b.y - radius - 16f, radius * 2f + 32f, radius * 2f + 32f, u -> {
			if(u.dead() || u.team == Team.derelict || !u.within(b, radius + u.hitSize / 2f)) return;
			u.apply(NukeStatus.empShock, shockTime);
			u.damagePierce(unitDps * dt);
		});
		Vars.indexer.allBuildings(b.x, b.y, radius, bd -> {
			if(bd.team == b.team || bd.team == Team.derelict) return;
			if(buildingDps > 0f) bd.damage(b.team, buildingDps * dt);
			if(bd.block.hasPower){
				newhorizon.expand.status.PowerCut.cut(bd, offTime);
			}
		});
	}

	/** An arc from the cloud: it strikes a random spot in the circle and runs on along the ground, hurting what it meets. */
	protected void arc(Bullet b){
		float a = Mathf.random(360f), d = Mathf.sqrt(Mathf.random()) * radius;
		float tx = b.x + Mathf.cosDeg(a) * d, ty = b.y + Mathf.sinDeg(a) * d;
		Call.effect(WeatherFx.bolt, tx, ty, 230f, color);
		Call.effect(WeatherFx.thunder, tx, ty, 0f, color);
		for(int i = 0; i < 2; i++) Lightning.create(b.team, color, arcDamage, tx, ty, Mathf.random(360f), arcLength);
	}

	@Override
	public void draw(Bullet b){
		WeatherDraw.cloud(b, radius, duration, look);
	}
}
