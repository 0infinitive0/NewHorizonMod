package newhorizon.expand.bullets.weather;

import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Lines;
import arc.math.Mathf;
import arc.math.Rand;
import arc.util.Tmp;
import mindustry.Vars;
import mindustry.content.Fx;
import mindustry.entities.Units;
import mindustry.entities.bullet.BulletType;
import mindustry.game.Team;
import mindustry.gen.Bullet;
import mindustry.graphics.Layer;
import newhorizon.content.nuke.NukeStatus;

/**
 * A wind blast: for {@link #duration} ticks a gale blows through the circle along the heading the bullet was made with (its rotation), and
 * every enemy unit in it, on the ground or in the air, is thrown that way. The wind builds up over its first second and eases off at the end;
 * it is a little weaker at the edge, and a big unit is pushed less than a small one. A unit in it also walks at half speed (it cannot walk
 * against the wind) and takes a little damage. The team that cast it and the neutral team are spared. The wind is only felt on the server (the
 * units' movement is sent from there); every machine draws the same streaks, from the bullet's age alone.
 */
public class WindBlastBulletType extends BulletType implements Storm{
	public float radius = 160f;
	public float duration = 60f * 14f;
	/** The wind's push as speed gained per tick, and the speed along the wind it will not push a unit beyond, in world units per tick. */
	public float push = 2.2f, maxSpeed = 5f;
	/** Damage per second to an enemy unit in the wind. */
	public float dps = 3f;
	/** Ticks before the wind starts (the cloud forms first) and ticks it takes to reach full force, and to die away. */
	public float start = 40f, rise = 50f, fall = 70f;
	public Color color = Color.valueOf("dfe9f2");
	public WeatherLook look;

	public WindBlastBulletType(){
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
	public float stormRadius(){
		return radius;
	}

	@Override
	public boolean directional(){
		return true;
	}

	@Override
	public void init(){
		super.init();
		lifetime = duration;
	}

	/** How hard it blows now, from zero to one. */
	public float force(Bullet b){
		return Mathf.clamp(Math.min((b.time - start) / rise, (duration - b.time) / fall));
	}

	@Override
	public void update(Bullet b){
		super.update(b);
		float f = force(b);
		if(Vars.net.client() || f <= 0f) return;
		float dx = Mathf.cosDeg(b.rotation()), dy = Mathf.sinDeg(b.rotation());
		Units.nearbyEnemies(b.team, b.x - radius - 16f, b.y - radius - 16f, radius * 2f + 32f, radius * 2f + 32f, u -> {
			if(u.dead() || u.team == Team.derelict) return;
			float d = u.dst(b);
			if(d > radius + u.hitSize / 2f) return;
			//Weaker toward the edge, and a heavy unit hardly notices it.
			float edge = Mathf.lerp(1f, 0.55f, Mathf.clamp(d / radius));
			float accel = push * f * edge / (1f + u.hitSize / 12f);
			float along = u.vel.x * dx + u.vel.y * dy;
			float room = maxSpeed * f * edge - along;
			if(room > 0f){
				float a = Math.min(accel, room);
				u.vel.add(dx * a, dy * a);
			}
			u.apply(NukeStatus.windswept, 20f);
			if(dps > 0f) u.damageContinuousPierce(dps / 60f);
		});
	}

	@Override
	public void draw(Bullet b){
		WeatherDraw.cloud(b, radius, duration, look);
		float f = force(b);
		if(f <= 0.01f) return;
		float dx = Mathf.cosDeg(b.rotation()), dy = Mathf.sinDeg(b.rotation());
		float px = -dy, py = dx;
		int streaks = 46;
		Draw.z(Layer.effect);
		for(int i = 0; i < streaks; i++){
			Rand rand = new Rand(b.id * 131L + i * 29L);
			float cycle = rand.random(46f, 80f);
			float p = Mathf.mod(b.time / cycle + rand.random(1f), 1f);
			float side = rand.range(1f) * radius;
			float along = (p * 2f - 1f) * radius * 1.15f;
			float x = b.x + dx * along + px * side, y = b.y + dy * along + py * side;
			if(!Mathf.within(x - b.x, y - b.y, radius * 1.02f)) continue;
			float len = rand.random(34f, 90f);
			float a = Mathf.sin(p * Mathf.pi) * f * rand.random(0.35f, 0.8f);
			Draw.color(color, a);
			Lines.stroke(rand.random(1f, 2.4f));
			Lines.line(x - dx * len, y - dy * len, x, y);
			if(i % 3 == 0){
				//Dust and grit carried by it.
				Draw.color(Tmp.c1.set(color).lerp(Color.valueOf("b8a98a"), 0.5f), a * 0.8f);
				arc.graphics.g2d.Fill.circle(x - dx * len * 0.4f, y - dy * len * 0.4f, 1.4f);
			}
		}
		Draw.reset();
	}
}
