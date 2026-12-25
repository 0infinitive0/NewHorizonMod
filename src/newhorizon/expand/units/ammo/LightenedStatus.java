package newhorizon.expand.units.ammo;

import arc.Events;
import arc.math.Mathf;
import arc.util.Tmp;
import mindustry.game.EventType;
import mindustry.gen.Bullet;
import mindustry.gen.Unit;

/**
 * Lightened: a status that stacks, each stack taking weight off the unit. Every hit adds a stack and starts the time again. It stops stacking at
 * {@link #maxStacks}, or once the unit has no weight left.
 *
 * <p>The game works out a unit's weight from its size and offers no way to change it, so what this does is make pushes count for more: bullet
 * knockback from any weapon (added on top, as the hit is reported) and the mod's own blasts and pulls (which ask {@link #massOf}). Units still
 * shove each other as before.
 */
public class LightenedStatus extends StackingStatus{
	/** Each stack takes this share of the unit's own weight, and never less than {@link #minPerStack} (a Dagger weighs about 200, a Reign about 2800). */
	public float shareOfWeight = 0.02f, minPerStack = 20f;
	/** A push never treats a unit as lighter than this share of its own weight: nothing with no weight could be pushed a finite way. */
	public float minPushShare = 0.2f;

	private static LightenedStatus instance;

	public LightenedStatus(String name){
		super(name);
		instance = this;
		Events.on(EventType.UnitDamageEvent.class, e -> push(e.unit, e.bullet));
	}

	/** The weight one stack takes off this unit. */
	public float perStack(Unit unit){
		return Math.max(unit.mass() * shareOfWeight, minPerStack);
	}

	@Override
	public int cap(Unit unit){
		return Math.min(maxStacks, Mathf.ceil(unit.mass() / perStack(unit) - 0.001f));
	}

	/** What the unit weighs now, down to nothing. */
	public float weight(Unit unit){
		return Math.max(0f, unit.mass() - stacks(unit) * perStack(unit));
	}

	/** The weight a push or a pull should go by: the unit's own, less what this status has taken off. */
	public static float massOf(Unit unit){
		if(instance == null || instance.stacks(unit) == 0) return unit.mass();
		return Math.max(unit.mass() * instance.minPushShare, instance.weight(unit));
	}

	/** A bullet has already pushed the unit by its full weight: add what the lost weight is worth. */
	private void push(Unit unit, Bullet bullet){
		if(unit == null || bullet == null || bullet.type.knockback == 0f || stacks(unit) == 0) return;
		float extra = unit.mass() / massOf(unit) - 1f;
		float knockback = bullet.type.knockback;
		Tmp.v1.set(unit.x - bullet.x, unit.y - bullet.y).nor().scl(knockback * 80f * unit.type.knockbackMultiplier * extra);
		if(bullet.type.impact) Tmp.v1.setAngle(bullet.rotation() + (knockback < 0f ? 180f : 0f));
		unit.impulse(Tmp.v1);
	}
}
