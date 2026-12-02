package newhorizon.expand.bullets;

import arc.Events;
import arc.struct.ObjectMap;
import arc.struct.Seq;
import arc.util.Time;
import mindustry.Vars;
import mindustry.content.Fx;
import mindustry.entities.abilities.Ability;
import mindustry.entities.abilities.ForceFieldAbility;
import mindustry.entities.abilities.ShieldArcAbility;
import mindustry.game.EventType;
import mindustry.gen.Unit;
import mindustry.type.StatusEffect;

/**
 * Strips a unit's shield and keeps it from coming back for a while.
 *
 * <p>A unit's shield is {@code unit.shield}. The Force Field ability breaks its field by itself when the shield reaches 0 (it takes the shield
 * down by its cooldown and starts regenerating from there), so setting the shield to 0 starts the field's own cooldown. The Shield Arc ability keeps
 * its health in the ability's {@code data} and is broken by putting that below 0 by its cooldown.
 *
 * <p>For {@code lockTicks} after that, every gain of the shield from any source (the field's own regeneration once its cooldown is over, an ally's
 * Shield Regen Field) is undone each tick, the way {@link newhorizon.expand.bullets.ricochet.AntiHeal} does it for health. A second hit refreshes
 * the lock; it ends at once when the unit dies or is removed. A locked unit also gets the visible {@link #status}.
 */
public class ShieldStrip{
	/** The visible marker for a locked unit (set by the content loader; null in a test that does not need it). */
	public static StatusEffect status;

	private static final ObjectMap<Unit, Lock> locks = new ObjectMap<>();
	private static final Seq<Unit> finished = new Seq<>();
	private static boolean hooked;

	private static class Lock{
		float left;
	}

	public static void load(){
		if(hooked) return;
		hooked = true;
		Events.run(EventType.Trigger.update, ShieldStrip::update);
		Events.on(EventType.ResetEvent.class, e -> locks.clear());
	}

	/** Whether the unit has anything of the kind: a shield now, a Force Field or a Shield Arc. */
	public static boolean shielded(Unit unit){
		if(unit.shield > 0f) return true;
		for(Ability a : unit.abilities){
			if(a instanceof ForceFieldAbility || a instanceof ShieldArcAbility) return true;
		}
		return false;
	}

	/**
	 * Strips the unit's shield and locks its regeneration for {@code lockTicks}. Server side. The lock is put on every unit hit, even one with no
	 * shield at this moment (a Bryde between two pulses of its own Shield Regen Field, a unit next to an enemy one), so that the next gain does not
	 * come. Returns whether there was a shield to strip.
	 */
	public static boolean strip(Unit unit, float lockTicks){
		if(unit == null || Vars.net.client() || !unit.isAdded() || unit.dead()) return false;

		boolean had = unit.shield > 0f;
		unit.shield = Math.min(unit.shield, 0f);
		for(Ability a : unit.abilities){
			if(a instanceof ShieldArcAbility){
				ShieldArcAbility arc = (ShieldArcAbility)a;
				if(arc.data > 0f){
					had = true;
					arc.data = -arc.cooldown * arc.regen;
				}
			}
		}
		if(had) Fx.shieldBreak.at(unit.x, unit.y, unit.hitSize, unit.type.shieldColor(unit));

		if(lockTicks > 0f){
			Lock lock = locks.get(unit);
			if(lock == null) locks.put(unit, lock = new Lock());
			lock.left = Math.max(lock.left, lockTicks);
			if(status != null) unit.apply(status, lockTicks);
		}
		return had;
	}

	public static boolean isLocked(Unit unit){
		return locks.containsKey(unit);
	}

	public static int size(){
		return locks.size;
	}

	public static void clear(){
		locks.clear();
	}

	/** One tick (public so a test can drive it). */
	public static void update(){
		if(locks.isEmpty() || Vars.net.client()) return;

		finished.clear();
		for(ObjectMap.Entry<Unit, Lock> e : locks){
			Unit unit = e.key;
			Lock lock = e.value;
			lock.left -= Time.delta;
			if(lock.left <= 0f || !unit.isAdded() || unit.dead()){
				finished.add(unit);
				continue;
			}
			if(unit.shield > 0f) unit.shield = 0f;
			for(Ability a : unit.abilities){
				if(a instanceof ShieldArcAbility && a.data > 0f) a.data = 0f;
			}
		}
		for(int i = 0; i < finished.size; i++) locks.remove(finished.get(i));
		finished.clear();
	}
}
