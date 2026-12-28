package newhorizon.expand.units.ammo;

import arc.Events;
import arc.struct.IntFloatMap;
import mindustry.Vars;
import mindustry.game.EventType;
import mindustry.gen.Unit;

/**
 * Weakened: a status that stacks, each stack taking 1% of a unit's health, up to half of it at {@link #maxStacks}. The most it can have comes
 * down and what it has comes down in step, so a unit at half health is still at half. When the time runs out both come back, again in step:
 * it never kills by itself, and it undoes no damage.
 */
public class WeakenStatus extends StackingStatus{
	/** Share of its health each stack takes. */
	public float healthPerStack = 0.01f;

	/** The share of its health each weakened unit has left. */
	private final IntFloatMap left = new IntFloatMap();

	public WeakenStatus(String name){
		super(name);
		Events.on(EventType.UnitDestroyEvent.class, e -> left.remove(e.unit.id, 1f));
		Events.on(EventType.ResetEvent.class, e -> left.clear());
	}

	@Override
	public void applied(Unit unit, float time, boolean extend){
		super.applied(unit, time, extend);
		scale(unit, 1f - healthPerStack * count(unit));
	}

	@Override
	public void onRemoved(Unit unit){
		scale(unit, 1f);
		super.onRemoved(unit);
	}

	/** Brings the unit's health, and the most it can have, to this share of what they would be unweakened. */
	private void scale(Unit unit, float share){
		//The server's numbers are sent to the other players.
		if(Vars.net.client()) return;
		float now = left.get(unit.id, 1f);
		if(share == now) return;
		unit.maxHealth *= share / now;
		unit.health *= share / now;
		if(share >= 1f){
			left.remove(unit.id, 1f);
		}else{
			left.put(unit.id, share);
		}
	}
}
