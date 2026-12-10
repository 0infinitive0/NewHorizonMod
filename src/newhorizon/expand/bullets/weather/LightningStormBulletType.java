package newhorizon.expand.bullets.weather;

import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.math.Mathf;
import arc.math.Rand;
import arc.struct.Seq;
import mindustry.Vars;
import mindustry.content.Fx;
import mindustry.content.StatusEffects;
import mindustry.entities.Damage;
import mindustry.entities.Effect;
import mindustry.entities.Lightning;
import mindustry.entities.Units;
import mindustry.entities.bullet.BulletType;
import mindustry.game.Team;
import mindustry.gen.Bullet;
import mindustry.gen.Call;
import arc.math.geom.Position;
import mindustry.gen.Sounds;
import mindustry.graphics.Drawf;
import mindustry.graphics.Layer;
import mindustry.type.StatusEffect;

/**
 * A local lightning storm. For {@link #duration} ticks a bolt falls every {@link #interval} ticks inside {@link #radius} of the bullet: most
 * on a random enemy unit or building in the circle, the rest at a random spot. A bolt does {@link #boltDamage} in a small blast and throws
 * chain lightning around it; it spares the team that cast the storm (the bullet's team).
 */
public class LightningStormBulletType extends BulletType implements newhorizon.expand.bullets.weather.Storm{
	public float radius = 144f;
	public float duration = 60f * 16f, interval = 8f;
	public float boltDamage = 120f, blastRadius = 28f;
	/** Share of the bolts that go for a unit or building; the others strike anywhere in the circle. */
	public float aimedShare = 0.7f;
	public float chainDamage = 22f;
	public int chainLength = 12;
	public StatusEffect shock = StatusEffects.shocked;
	/** How long Wet lasts after the last time a unit was in the storm, in ticks. */
	public float wetTime = 60f * 4f;
	public Color color = Color.valueOf("a9d8ff");

	/** How the storm looks (the cloud and the rain); the bolts themselves are {@link WeatherFx#bolt}. */
	public WeatherLook look;

	@Override
	public float stormRadius(){
		return radius;
	}

	public LightningStormBulletType(){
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
		if(b.timer.get(0, interval) && b.time > 30f && b.time < duration - 20f) bolt(b);
		if(!Vars.net.client() && b.time > 30f && b.time < duration - 20f && b.timer.get(1, 12f)) soak(b);
	}

	/** Everything enemy in the circle, struck or not, is wet while it is in the storm (and for a few seconds after): a wet unit takes more from a shock. */
	protected void soak(Bullet b){
		Units.nearbyEnemies(b.team, b.x - radius - 16f, b.y - radius - 16f, radius * 2f + 32f, radius * 2f + 32f, u -> {
			if(!u.dead() && u.team != Team.derelict && u.within(b, radius + u.hitSize / 2f)) u.apply(StatusEffects.wet, wetTime);
		});
	}

	/** One bolt: a target is picked here (the same on every machine would need the same random numbers, so only the server does the damage). */
	protected void bolt(Bullet b){
		float tx, ty;
		Position aimed = Mathf.chance(aimedShare) ? pick(b) : null;
		if(aimed != null){
			tx = aimed.getX();
			ty = aimed.getY();
		}else{
			float a = Mathf.random(360f), d = Mathf.sqrt(Mathf.random()) * radius;
			tx = b.x + Mathf.cosDeg(a) * d;
			ty = b.y + Mathf.sinDeg(a) * d;
		}
		//Only the server picks a bolt; its look is sent to every machine, so what is seen is what did the damage.
		if(Vars.net.client()) return;
		Call.effect(WeatherFx.bolt, tx, ty, 230f, color);
		Call.effect(WeatherFx.thunder, tx, ty, 0f, color);
		Call.effect(WeatherFx.scorch, tx, ty, blastRadius * 0.7f, color);

		Damage.damage(b.team, tx, ty, blastRadius, boltDamage, false, true, true);
		Units.nearbyEnemies(b.team, tx - blastRadius, ty - blastRadius, blastRadius * 2f, blastRadius * 2f, u -> {
			if(!u.dead() && u.team != Team.derelict && u.within(tx, ty, blastRadius + u.hitSize / 2f)) u.apply(shock, 60f * 2f);
		});
		for(int i = 0; i < 3; i++) Lightning.create(b.team, color, chainDamage, tx, ty, Mathf.random(360f), chainLength);
	}

	private static final Seq<Position> candidates = new Seq<>();

	/** A random enemy unit or building in the circle, or null. */
	protected Position pick(Bullet b){
		candidates.clear();
		Units.nearbyEnemies(b.team, b.x - radius, b.y - radius, radius * 2f, radius * 2f, u -> {
			if(!u.dead() && u.team != Team.derelict && u.within(b, radius)) candidates.add(u);
		});
		Vars.indexer.allBuildings(b.x, b.y, radius, bd -> {
			if(bd.team != b.team && bd.team != Team.derelict && bd.block.targetable) candidates.add(bd);
		});
		return candidates.isEmpty() ? null : candidates.random();
	}

	@Override
	public void draw(Bullet b){
		WeatherDraw.cloud(b, radius, duration, look);
	}
}
