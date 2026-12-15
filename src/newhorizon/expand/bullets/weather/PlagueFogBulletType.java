package newhorizon.expand.bullets.weather;

import arc.math.Mathf;
import mindustry.Vars;
import mindustry.content.Fx;
import mindustry.entities.Units;
import mindustry.entities.bullet.BulletType;
import mindustry.game.Team;
import mindustry.gen.Bullet;
import newhorizon.content.spore.SporeContent;
import newhorizon.expand.units.spore.BlightInfection;

/**
 * A local fog of spores. For {@link #duration} ticks every {@link #interval} ticks (every second) each enemy unit in the circle that can carry Blight gets it
 * (and one more stack of it, see {@link BlightInfection}); Blight hurts over time, slows a little, and an infected unit that dies bursts into Spore
 * Motes. It does not hurt buildings. The team that cast it and the neutral team are spared.
 */
public class PlagueFogBulletType extends BulletType implements newhorizon.expand.bullets.weather.Storm{
	public float radius = 170f;
	public float duration = 60f * 25f;
	/** Ticks between two rounds; each round adds one stack. */
	public float interval = 60f;
	public WeatherLook look;

	@Override
	public float stormRadius(){
		return radius;
	}

	public PlagueFogBulletType(){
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
		//Spores drifting up out of the fog, for show on every side.
		if(look != null && !Vars.headless && b.time > WeatherDraw.formStart + 30f && b.time < duration - WeatherDraw.clearTime && b.timer.get(2, 10f)){
			float a = Mathf.random(360f), d = Mathf.sqrt(Mathf.random()) * radius;
			newhorizon.content.spore.SporeFx.moteBurstSmall.at(b.x + Mathf.cosDeg(a) * d, b.y + Mathf.sinDeg(a) * d, 0f, look.glow);
		}
		if(Vars.net.client() || SporeContent.blight == null || b.time < 40f || b.time > duration - 30f || !b.timer.get(0, interval)) return;
		//Each round is its own "blast" so that it adds a stack.
		int blast = b.id * 4096 + (int)(b.time / interval);
		Units.nearbyEnemies(b.team, b.x - radius - 16f, b.y - radius - 16f, radius * 2f + 32f, radius * 2f + 32f, u -> {
			if(u.dead() || u.team == Team.derelict || !u.within(b, radius + u.hitSize / 2f)) return;
			u.apply(SporeContent.blight, 60f * 10f);
			BlightInfection.infect(u, b.team, blast);
		});
	}

	@Override
	public void draw(Bullet b){
		WeatherDraw.cloud(b, radius, duration, look);
	}
}
