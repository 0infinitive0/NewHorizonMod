package newhorizon.expand.units.maw;

import newhorizon.expand.units.ammo.LightenedStatus;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.math.Mathf;
import arc.math.geom.Vec2;
import arc.util.Time;
import arc.util.Tmp;
import mindustry.Vars;
import mindustry.entities.Damage;
import mindustry.entities.Effect;
import mindustry.entities.Units;
import mindustry.entities.bullet.BulletType;
import mindustry.gen.Bullet;
import mindustry.gen.Unit;
import mindustry.graphics.Layer;

/**
 * The black hole of the Maw's cannon. It cannot be shot down, targeted or absorbed. It drifts towards the nearest enemy unit it can sense and,
 * with none about, stays where it is. Enemy units in its reach are dragged in, and once a second it hurts every enemy unit and block in the reach.
 * When its time is up it goes off in a blast.
 */
public class MawHoleBulletType extends BulletType{
	/** How far it pulls and hurts. */
	public float radius = 320f;
	/** How far it can sense a unit to drift towards. */
	public float seekRange = 800f;
	/** Top speed of the drift, and how fast it gets there, per tick. */
	public float driftSpeed = 1.4f, driftAccel = 0.05f;
	/** Pull on a unit at the edge and at the centre, per tick. */
	public float pullEdge = 0.04f, pullCenter = 0.8f;
	/** The least a heavy unit's pull is scaled down to (light units are scaled up to 1.5 at most). */
	public float minMassScale = 0.25f;
	/** Damage once a second to every enemy unit and every enemy block in the reach. */
	public float unitPulse = 450f, blockPulse = 600f;
	/** The inner circle, as a share of the reach, and what a unit or block in it takes from a pulse (times). */
	public float innerFraction = 0.35f, innerMult = 2f;
	/** The blast at the end. */
	public float blastRadius = 300f, blastDamage = 5000f;
	public Color ring1 = Color.valueOf("c58bff"), ring2 = Color.valueOf("5a2fd0"), glowColor = Color.valueOf("8a4bff"), holeColor = Color.valueOf("05020c"), edgeColor = Color.valueOf("e3c8ff");

	public MawHoleBulletType(){
		super(0f, 0f);
		lifetime = 60f * 15f;
		collides = false;
		collidesTiles = false;
		collidesGround = true;
		collidesAir = true;
		//Not shot down by point defence, not taken by a force field, not damaged by anything.
		hittable = false;
		absorbable = false;
		reflectable = false;
		keepVelocity = false;
		despawnHit = false;
		hitEffect = despawnEffect = mindustry.content.Fx.none;
		lightColor = glowColor;
		lightRadius = 120f;
		lightOpacity = 0.6f;
		rangeOverride = 60f;
	}

	private float life(Bullet b){
		return Mathf.clamp(b.fin() < 0.08f ? b.fin() / 0.08f : 1f);
	}

	@Override
	public void update(Bullet b){
		super.update(b);
		float r = radius * life(b);

		//Drift towards the nearest enemy unit; with none in sense, slow to a stop.
		if(b.timer(2, 12f) || (b.data instanceof Unit t0 && t0.dead)){
			b.data = Units.closestEnemy(b.team, b.x, b.y, seekRange, u -> !u.dead && u.isValid());
		}
		if(b.data instanceof Unit t && !t.dead){
			Vec2 want = Tmp.v1.set(t).sub(b).limit(driftSpeed);
			if(b.dst(t) < 12f) want.setZero();
			b.vel.approachDelta(want, driftAccel);
		}else{
			b.vel.approachDelta(Vec2.ZERO, driftAccel);
		}

		Units.nearbyEnemies(b.team, b.x - r, b.y - r, r * 2f, r * 2f, unit -> {
			float dst = unit.dst(b);
			if(dst > r + unit.hitSize / 2f) return;
			float t = 1f - Mathf.clamp(dst / r);
			float force = Mathf.lerp(pullEdge, pullCenter, t * t);
			//Heavier things are harder to drag in.
			unit.vel.add(Tmp.v2.set(b).sub(unit).nor().scl(force * Mathf.clamp(300f / LightenedStatus.massOf(unit), minMassScale, 1.5f) * Time.delta));
		});

		//Once a second: every enemy unit and block in the reach.
		if(b.timer(1, 60f) && b.time > 1f){
			pulse(b, r);
		}
	}

	private void pulse(Bullet b, float r){
		Units.nearbyEnemies(b.team, b.x - r, b.y - r, r * 2f, r * 2f, unit -> {
			if(unit.dead || unit.dst(b) > r + unit.hitSize / 2f) return;
			boolean inner = unit.dst(b) - unit.hitSize / 2f <= r * innerFraction;
			unit.damage(unitPulse * (inner ? innerMult : 1f) * b.damageMultiplier());
		});
		Vars.indexer.allBuildings(b.x, b.y, r, build -> {
			if(build.team == b.team || !build.isValid()) return;
			boolean inner = build.dst(b) - build.block.size * 4f <= r * innerFraction;
			build.damage(b.team, blockPulse * (inner ? innerMult : 1f) * b.damageMultiplier());
		});
		MawFx.holePulse.at(b.x, b.y, r, ring1);
	}

	@Override
	public void despawned(Bullet b){
		super.despawned(b);
		Damage.damage(b.team, b.x, b.y, blastRadius, blastDamage * b.damageMultiplier(), true, collidesAir, collidesGround);
		MawFx.holeBlast.at(b.x, b.y, blastRadius, ring1);
		Effect.shake(14f, 30f, b.x, b.y);
	}

	@Override
	public void draw(Bullet b){
		float life = life(b);
		float r = radius * life;
		//In the last second it swells and flickers, a warning that it is about to go.
		float warn = Mathf.clamp((b.time - (b.lifetime - 60f)) / 60f);
		float core = r * 0.2f * (1f + 0.25f * warn * Mathf.absin(Time.time, 3f, 1f));

		Draw.z(Layer.effect + 0.5f);
		//Faint accretion rings, spinning faster the closer to the middle.
		for(int i = 0; i < 5; i++){
			float f = (i + 1) / 5f;
			Draw.color(i % 2 == 0 ? ring1 : ring2, 0.2f + 0.12f * (1f - f));
			Lines.stroke(1.8f);
			float rr = r * f;
			float spin = (Time.time * 360f / (90f / f)) % 360f + b.id * 13f;
			Lines.arc(b.x, b.y, rr, 0.6f, spin);
			Lines.arc(b.x, b.y, rr, 0.3f, spin + 180f);
		}
		//the inner circle, where everything takes double
		Draw.color(ring1, 0.35f);
		Lines.stroke(1.4f);
		Lines.dashCircle(b.x, b.y, r * innerFraction);
		Draw.color(glowColor, 0.28f);
		Fill.circle(b.x, b.y, core * 1.9f);
		Draw.color(holeColor);
		Fill.circle(b.x, b.y, core);
		Draw.color(edgeColor, 0.95f);
		Lines.stroke(2.4f);
		Lines.circle(b.x, b.y, core);
		Draw.color(Color.white, 0.7f * warn);
		Lines.circle(b.x, b.y, core * 1.25f);
		Draw.reset();
	}
}
