package newhorizon.expand.bullets.weather;

import mindustry.Vars;
import mindustry.content.Fx;
import mindustry.entities.Units;
import mindustry.entities.bullet.BulletType;
import mindustry.game.Team;
import mindustry.gen.Bullet;
import mindustry.world.blocks.defense.turrets.Turret;
import newhorizon.expand.status.Blind;

/**
 * A local fog. For {@link #duration} ticks enemy AI shooters inside the circle, units and turrets, cannot see: they cannot pick a target farther
 * than a few tiles (see {@link Blind}), so they stand and wait while your side shoots from outside their sight. It does no damage. The team that
 * cast it and the neutral team are not blinded.
 */
public class FogOfWarBulletType extends BulletType implements newhorizon.expand.bullets.weather.Storm{
	public float radius = 190f;
	public float duration = 60f * 25f;
	/** Ticks between two rounds, and how long a blinding lasts after the last round that reached it. */
	public float interval = 15f, blindTime = 45f;
	public WeatherLook look;

	@Override
	public float stormRadius(){
		return radius;
	}

	public FogOfWarBulletType(){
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
		Units.nearbyEnemies(b.team, b.x - radius - 16f, b.y - radius - 16f, radius * 2f + 32f, radius * 2f + 32f, u -> {
			if(!u.dead() && u.team != Team.derelict && u.within(b, radius + u.hitSize / 2f)) Blind.blind(u, blindTime);
		});
		Vars.indexer.allBuildings(b.x, b.y, radius, bd -> {
			if(bd.team != b.team && bd.team != Team.derelict && bd instanceof Turret.TurretBuild) Blind.blind(bd, blindTime);
		});
	}

	@Override
	public void draw(Bullet b){
		WeatherDraw.cloud(b, radius, duration, look);
	}
}
