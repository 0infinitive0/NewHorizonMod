package newhorizon.expand.units.ammo;

import arc.Events;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.struct.IntIntMap;
import arc.struct.IntSeq;
import mindustry.entities.Effect;
import mindustry.game.EventType;
import mindustry.gen.Groups;
import mindustry.gen.Unit;
import mindustry.graphics.Layer;
import mindustry.type.StatusEffect;

/**
 * A status that stacks: every time it is applied adds a stack (up to {@link #cap}) and starts the time again, and all of them go together when
 * the time runs out. A status effect keeps no count, so the stacks are recorded here, the way Blight records its own.
 */
public class StackingStatus extends StatusEffect{
	public int maxStacks = 50;
	/** How far outside the unit the ring that shows the stacks is drawn, so that two kinds do not sit on each other. */
	public float ringGap = 4f;

	/** Stacks by unit id. Not saved: the status lasts seconds, and the next hit starts the count again. */
	private final IntIntMap stacks = new IntIntMap();
	private final IntSeq finished = new IntSeq();

	public StackingStatus(String name){
		super(name);
		effect = new Effect(30f, e -> {
			Draw.color(e.color);
			Fill.circle(e.x, e.y + e.fin() * 9f, e.fout() * 1.6f);
		});
		effectChance = 0.08f;
		Events.run(EventType.Trigger.update, this::prune);
		Events.on(EventType.ResetEvent.class, e -> stacks.clear());
	}

	/** The most stacks this unit can carry. */
	public int cap(Unit unit){
		return maxStacks;
	}

	/** How many stacks the unit has: 0 once the status has run out. */
	public int stacks(Unit unit){
		return unit.getDuration(this) > 0f ? count(unit) : 0;
	}

	/** The recorded stacks, for use while the unit is going through its statuses. */
	protected int count(Unit unit){
		return stacks.get(unit.id, 0);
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

	@Override
	public void applied(Unit unit, float time, boolean extend){
		super.applied(unit, time, extend);
		stacks.put(unit.id, Math.min(cap(unit), extend ? count(unit) + 1 : 1));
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
		Lines.arc(unit.x, unit.y, unit.hitSize / 2f + ringGap, n / (float)cap(unit), 90f);
		Draw.reset();
	}
}
