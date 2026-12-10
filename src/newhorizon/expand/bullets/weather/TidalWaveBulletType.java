package newhorizon.expand.bullets.weather;

import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.math.Interp;
import arc.math.Mathf;
import arc.math.Rand;
import mindustry.Vars;
import mindustry.content.Fx;
import mindustry.entities.Units;
import mindustry.entities.bullet.BulletType;
import mindustry.game.Team;
import mindustry.gen.Bullet;
import mindustry.graphics.Layer;
import newhorizon.content.nuke.NukeStatus;

/**
 * A tidal wave. After the cloud has formed, {@link #waves} walls of water roll through the circle one after another, each along the heading the
 * bullet was made with (its rotation), crossing the circle in {@link #travel} ticks. An enemy unit the wave front passes over is soaked (slowed, and
 * not hit again by the same wave) and shoved along with it; a <b>naval</b> unit is hit hard (a share of its health plus a flat amount), a unit
 * on the ground only lightly, and a flying unit not at all. An enemy building standing in water is battered by it too. The team that cast it and the
 * neutral team are spared. Damage and shoving are on the server only; every machine draws the same wave from the bullet's age.
 */
public class TidalWaveBulletType extends BulletType implements Storm{
	public float radius = 210f;
	/** Ticks before the first wave (the cloud forms first), the number of waves, ticks between two, and ticks one takes to cross the circle. */
	public float start = 90f, period = 330f, travel = 210f;
	public int waves = 3;
	/** How thick the front is along its way, in world units. */
	public float band = 64f;
	/** To a naval unit: a share of its maximum health, and a flat amount, each wave. */
	public float navalPercent = 0.28f, navalFlat = 140f;
	/** To any other unit on the ground, each wave. */
	public float groundDamage = 30f;
	/** The shove along the wave, in world units per tick, to a naval unit and to another one on the ground (before its size is taken into account). */
	public float navalPush = 11f, groundPush = 7f;
	/** To an enemy building standing in water: a share of its maximum health over the time the front takes to pass it, each wave. */
	public float buildingPercent = 0.06f;
	public Color color = Color.valueOf("4fa8e8"), foam = Color.valueOf("e6f6ff");
	public WeatherLook look;

	public TidalWaveBulletType(){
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

	/** The whole life of the storm: the cloud, then the waves, then a moment for it to clear. */
	public float total(){
		return start + (waves - 1) * period + travel + 60f;
	}

	@Override
	public void init(){
		super.init();
		lifetime = total();
	}

	/** How far along wave {@code i} has got, from 0 (entering the circle) to 1 (leaving it); outside that range it is not there. */
	public float progress(Bullet b, int i){
		return (b.time - start - i * period) / travel;
	}

	/** Where the front of a wave is along the heading, relative to the centre, when it is {@code p} of the way: from -radius to radius. */
	public float front(float p){
		return (p * 2f - 1f) * radius;
	}

	@Override
	public void update(Bullet b){
		super.update(b);
		if(Vars.net.client()) return;
		for(int i = 0; i < waves; i++){
			float p = progress(b, i);
			if(p < 0f || p > 1f) continue;
			hit(b, front(p));
		}
	}

	/** Everything the front at {@code s} (along the heading from the centre) is passing over now. */
	protected void hit(Bullet b, float s){
		float dx = Mathf.cosDeg(b.rotation()), dy = Mathf.sinDeg(b.rotation());
		float reach = radius + 40f;
		Units.nearbyEnemies(b.team, b.x - reach, b.y - reach, reach * 2f, reach * 2f, u -> {
			if(u.dead() || u.team == Team.derelict || u.isFlying() || u.hasEffect(NukeStatus.tideSoaked)) return;
			if(!u.within(b, radius + u.hitSize / 2f)) return;
			float along = (u.x - b.x) * dx + (u.y - b.y) * dy;
			if(Math.abs(along - s) > band / 2f + u.hitSize / 2f) return;
			boolean naval = u.type.naval;
			u.apply(NukeStatus.tideSoaked, period * 0.8f);
			if(naval) u.damagePierce(navalFlat + u.maxHealth * navalPercent);
			else u.damagePierce(groundDamage);
			float kick = (naval ? navalPush : groundPush) / (1f + u.hitSize / 50f);
			u.vel.add(dx * kick, dy * kick);
		});
		//A building in water is battered over the whole time the front takes to go by.
		float speed = 2f * radius / travel;
		float perTick = buildingPercent / Math.max(1f, band / speed);
		Vars.indexer.allBuildings(b.x, b.y, radius, bd -> {
			if(bd.team == b.team || bd.team == Team.derelict || bd.tile == null || !bd.tile.floor().isLiquid) return;
			float along = (bd.x - b.x) * dx + (bd.y - b.y) * dy;
			if(Math.abs(along - s) > band / 2f + bd.hitSize() / 2f) return;
			bd.damage(b.team, bd.maxHealth * perTick);
		});
	}

	@Override
	public void draw(Bullet b){
		WeatherDraw.cloud(b, radius, lifetime, look);
		float dx = Mathf.cosDeg(b.rotation()), dy = Mathf.sinDeg(b.rotation());
		float px = -dy, py = dx;
		Draw.z(Layer.effect);
		for(int i = 0; i < waves; i++){
			float p = progress(b, i);
			if(p <= 0f || p >= 1f) continue;
			float s = front(p);
			float half = (float)Math.sqrt(Math.max(0f, radius * radius - s * s));
			if(half < 6f) continue;
			float a = (float)Math.sqrt(Math.sin(p * Mathf.pi));
			int seg = Math.max(6, (int)(half / 8f));
			float tail = band * 1.8f;
			float cFront = Color.toFloatBits(color.r, color.g, color.b, 0.55f * a), cBack = Color.toFloatBits(color.r, color.g, color.b, 0f);
			float cFoam = Color.toFloatBits(foam.r, foam.g, foam.b, 0.8f * a);
			for(int k = 0; k < seg * 2; k++){
				float o0 = -half + k * half / seg, o1 = -half + (k + 1) * half / seg;
				float[] a0 = crest(b, s, o0, half, dx, dy, px, py), a1 = crest(b, s, o1, half, dx, dy, px, py);
				//The body of the wave behind the crest, fading into the water.
				Fill.quad(a0[0], a0[1], cFront, a1[0], a1[1], cFront, a1[0] - dx * tail, a1[1] - dy * tail, cBack, a0[0] - dx * tail, a0[1] - dy * tail, cBack);
				//The foam on the crest.
				Draw.color(foam, 0.85f * a);
				Lines.stroke(3f);
				Lines.line(a0[0], a0[1], a1[0], a1[1]);
				Draw.color(foam, 0.35f * a);
				Lines.stroke(7f);
				Lines.line(a0[0] - dx * 3f, a0[1] - dy * 3f, a1[0] - dx * 3f, a1[1] - dy * 3f);
			}
			//Spray thrown up from the crest.
			for(int k = 0; k < 18; k++){
				Rand rand = new Rand(b.id * 53L + i * 977L + k * 31L);
				float o = rand.range(1f) * half;
				float[] c = crest(b, s, o, half, dx, dy, px, py);
				float t = Mathf.mod(b.time / rand.random(20f, 34f) + rand.random(1f), 1f);
				float r = Interp.pow2Out.apply(t);
				Draw.color(foam, (1f - t) * 0.8f * a);
				Fill.circle(c[0] + dx * r * 18f + px * rand.range(6f), c[1] + dy * r * 18f + py * rand.range(6f) + r * 8f, 2.4f * (1f - t * 0.6f));
			}
		}
		Draw.reset();
	}

	/** A point on the crest of the wave at {@code s} along the heading and {@code o} across it; the crest bows forward in the middle and ripples. */
	private float[] crest(Bullet b, float s, float o, float half, float dx, float dy, float px, float py){
		float u = o / half;
		float bow = 22f * (1f - u * u) + Mathf.sin(o * 0.09f + b.time * 0.18f) * 3f;
		float f = s + bow;
		return new float[]{b.x + dx * f + px * o, b.y + dy * f + py * o};
	}
}
