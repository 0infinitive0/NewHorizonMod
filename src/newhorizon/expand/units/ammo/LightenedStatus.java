package newhorizon.expand.units.ammo;

import arc.Events;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.math.Mathf;
import arc.struct.IntIntMap;
import arc.struct.IntSeq;
import arc.util.Tmp;
import mindustry.entities.Effect;
import mindustry.game.EventType;
import mindustry.gen.Groups;
import mindustry.gen.Bullet;
import mindustry.gen.Unit;
import mindustry.graphics.Layer;
import mindustry.type.StatusEffect;

/**
 * Lightened: a status that stacks, each stack taking weight off the unit. Every hit adds a stack and starts the time again. It stops stacking at
 * {@link #maxStacks}, or once the unit has no weight left.
 *
 * <p>A status effect keeps no count, so the stacks are recorded here, the way Blight records its own.
 *
 * <p>The game works out a unit's weight from its size and offers no way to change it, so what this does is make pushes count for more: bullet
 * knockback from any weapon (added on top, as the hit is reported) and the mod's own blasts and pulls (which ask {@link #massOf}). Units still
 * shove each other as before.
 */
public class LightenedStatus extends StatusEffect{
	/** Each stack takes this share of the unit's own weight, and never less than {@link #minPerStack} (a Dagger weighs about 200, a Reign about 2800). */
	public float shareOfWeight = 0.02f, minPerStack = 20f;
	public int maxStacks = 50;
	/** A push never treats a unit as lighter than this share of its own weight: nothing with no weight could be pushed a finite way. */
	public float minPushShare = 0.2f;

	/** Stacks by unit id. Not saved: the status lasts seconds, and the next hit starts the count again. */
	private final IntIntMap stacks = new IntIntMap();
	private final IntSeq finished = new IntSeq();
	private static LightenedStatus instance;

	public LightenedStatus(String name){
		super(name);
		instance = this;
		effect = new Effect(30f, e -> {
			Draw.color(e.color);
			Fill.circle(e.x, e.y + e.fin() * 9f, e.fout() * 1.6f);
		});
		effectChance = 0.08f;
		Events.on(EventType.UnitDamageEvent.class, e -> push(e.unit, e.bullet));
		Events.run(EventType.Trigger.update, this::prune);
		Events.on(EventType.ResetEvent.class, e -> stacks.clear());
	}

	/** The weight one stack takes off this unit. */
	public float perStack(Unit unit){
		return Math.max(unit.mass() * shareOfWeight, minPerStack);
	}

	/** The most stacks this unit can carry. */
	public int cap(Unit unit){
		return Math.min(maxStacks, Mathf.ceil(unit.mass() / perStack(unit) - 0.001f));
	}

	/** How many stacks the unit has: 0 once the status has run out. */
	public int stacks(Unit unit){
		return unit.getDuration(this) > 0f ? stacks.get(unit.id, 0) : 0;
	}

	/** Forgets units that are gone or no longer carry the status (public so a test can drive it). */
	public void prune(){
		if(stacks.size == 0) return;
		finished.clear();
		for(IntIntMap.Entry entry : stacks){
			Unit unit = Groups.unit.getByID(entry.key);
			if(unit == null || !unit.isAdded() || unit.getDuration(this) <= 0f) finished.add(entry.key);
		}
		for(int i = 0; i < finished.size; i++) stacks.remove(finished.get(i));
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

	@Override
	public void applied(Unit unit, float time, boolean extend){
		super.applied(unit, time, extend);
		stacks.put(unit.id, Math.min(cap(unit), extend ? stacks.get(unit.id, 0) + 1 : 1));
	}

	@Override
	public void onRemoved(Unit unit){
		super.onRemoved(unit);
		stacks.remove(unit.id);
	}

	/** A ring round the unit, filling up as the stacks build. */
	@Override
	public void draw(Unit unit){
		super.draw(unit);
		int n = stacks(unit);
		if(n == 0) return;
		Draw.z(Layer.effect);
		Draw.color(color, 0.8f);
		Lines.stroke(1.4f);
		Lines.arc(unit.x, unit.y, unit.hitSize / 2f + 4f, n / (float)cap(unit), 90f);
		Draw.reset();
	}
}
