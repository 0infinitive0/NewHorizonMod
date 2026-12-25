package newhorizon.expand.units.ammo;

import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.math.Mathf;
import arc.util.Nullable;
import arc.util.Tmp;
import mindustry.content.Fx;
import mindustry.entities.bullet.BulletType;
import mindustry.gen.Bullet;
import mindustry.gen.Unit;
import mindustry.graphics.Layer;

/**
 * A charge left behind by a round: it sits where the round struck, riding along on the unit it stuck to, and blows up when its time is up. If
 * that unit dies first, the charge goes off where the unit was. It cannot be shot down or absorbed. Give it its splash damage and hit effect.
 */
public class DelayedChargeBulletType extends BulletType{
	/** Where on which unit a charge is stuck. */
	private static class Stuck{
		final Unit unit;
		final float x, y, rotation;

		Stuck(Unit unit, float x, float y){
			this.unit = unit;
			this.x = x;
			this.y = y;
			this.rotation = unit.rotation;
		}
	}

	public DelayedChargeBulletType(float delay){
		super(0f, 0f);
		lifetime = delay;
		//Running out is what sets it off.
		despawnHit = true;
		collides = collidesTiles = false;
		hittable = absorbable = reflectable = false;
		keepVelocity = false;
		despawnEffect = shootEffect = smokeEffect = Fx.none;
		//Over the units it is stuck on.
		layer = Layer.flyingUnit + 1f;
		drawSize = 40f;
	}

	/** Leaves a charge for the round {@code b} at (x, y), stuck to {@code on} if it struck a unit. */
	public void plant(Bullet b, float x, float y, @Nullable Unit on){
		if(on == null){
			create(b.owner, b.team, x, y, 0f);
			return;
		}
		//A fast round may have got past the unit by the time it is noticed: keep the charge on its hull.
		Tmp.v1.set(x - on.x, y - on.y).limit(on.hitSize / 2f);
		Bullet charge = create(b.owner, b.team, on.x + Tmp.v1.x, on.y + Tmp.v1.y, 0f);
		if(charge != null) charge.data = new Stuck(on, Tmp.v1.x, Tmp.v1.y);
	}

	@Override
	public void update(Bullet b){
		super.update(b);
		if(b.data instanceof Stuck s && s.unit.isAdded() && !s.unit.dead){
			Tmp.v1.set(s.x, s.y).rotate(s.unit.rotation - s.rotation);
			b.set(s.unit.x + Tmp.v1.x, s.unit.y + Tmp.v1.y);
		}
	}

	/** A light that blinks faster as the time runs out. */
	@Override
	public void draw(Bullet b){
		boolean lit = Mathf.sin(b.fin() * b.fin() * 90f) > 0f;
		Draw.color(hitColor);
		Fill.circle(b.x, b.y, lit ? 1.9f : 1.2f);
		if(lit){
			Draw.color(arc.graphics.Color.white);
			Fill.circle(b.x, b.y, 0.8f);
		}
		Draw.reset();
	}
}
