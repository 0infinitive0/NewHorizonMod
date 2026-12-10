package newhorizon.expand.status;

import arc.Events;
import arc.struct.ObjectMap;
import arc.struct.Seq;
import arc.util.Reflect;
import arc.util.Time;
import mindustry.entities.Units;
import mindustry.entities.units.AIController;
import mindustry.game.EventType;
import mindustry.gen.Building;
import mindustry.gen.Unit;
import mindustry.type.StatusEffect;
import mindustry.world.blocks.defense.turrets.Turret;

/**
 * Takes the sight away from enemy AI. A blinded unit (it has the given status effect) or turret (it was blinded for a time) cannot pick a target
 * farther than {@link #sight} away: its target is dropped every tick, and it is kept from looking for a new one unless something is within sight.
 * Done at the start of every game tick ({@link EventType.Trigger#update}, before the units and blocks update), so a blinded shooter does not
 * get even one shot in on a far target. Units a player is controlling are not affected.
 */
public class Blind{
	/** How far a blinded shooter can see, in world units (and a little more for the size of what it looks at). */
	public static float sight = 4f * 8f;

	private static StatusEffect status;
	private static final Seq<Unit> units = new Seq<>();
	private static final ObjectMap<Building, Float> turrets = new ObjectMap<>();
	private static boolean hooked;
	private static int aiTimer = -1;

	public static void hook(StatusEffect blinded){
		status = blinded;
		if(hooked) return;
		hooked = true;
		Events.run(EventType.Trigger.update, Blind::update);
		Events.on(EventType.WorldLoadEvent.class, e -> clear());
		Events.on(EventType.ResetEvent.class, e -> clear());
	}

	private static void clear(){
		units.clear();
		turrets.clear();
	}

	/** Blinds a unit for {@code time} ticks. Server side. */
	public static void blind(Unit unit, float time){
		if(unit == null || unit.dead() || status == null) return;
		unit.apply(status, time);
		if(!units.contains(unit, true)) units.add(unit);
	}

	/** Blinds a turret for {@code time} ticks. Server side. */
	public static void blind(Building build, float time){
		if(!(build instanceof Turret.TurretBuild)) return;
		turrets.put(build, Time.time + time);
	}

	/** Whether the unit is blinded now. */
	public static boolean blinded(Unit unit){
		return status != null && unit.hasEffect(status);
	}

	/** One tick of it (public so a test can drive it). */
	public static void update(){
		if(units.isEmpty() && turrets.isEmpty()) return;
		for(int i = units.size - 1; i >= 0; i--){
			Unit u = units.get(i);
			if(u == null || !u.isAdded() || u.dead() || !blinded(u)){
				units.remove(i);
				continue;
			}
			if(u.controller() instanceof AIController){
				AIController ai = (AIController)u.controller();
				blindAI(ai, u);
			}
		}
		for(Building b : turrets.keys().toSeq()){
			if(!b.isValid() || turrets.get(b, 0f) < Time.time){
				turrets.remove(b);
				continue;
			}
			blindTurret((Turret.TurretBuild)b);
		}
	}

	private static boolean somethingNear(arc.math.geom.Position at, mindustry.game.Team team, float range){
		return Units.closestTarget(team, at.getX(), at.getY(), range, u -> true, b -> true) != null;
	}

	private static void blindAI(AIController ai, Unit u){
		if(aiTimer < 0) aiTimer = Reflect.get(AIController.class, "timerTarget");
		mindustry.gen.Teamc target = Reflect.get(AIController.class, ai, "target");
		if(target != null && !u.within(target, sight + (target instanceof Unit ? ((Unit)target).hitSize / 2f : target instanceof Building ? ((Building)target).block.size * 4f : 0f))){
			Reflect.set(AIController.class, ai, "target", null);
			target = null;
		}
		//With nothing in sight it does not look.
		if(target == null && !somethingNear(u, u.team, sight)){
			arc.util.Interval timer = Reflect.get(AIController.class, ai, "timer");
			timer.get(aiTimer, 0f);
		}
	}

	private static void blindTurret(Turret.TurretBuild t){
		float reach = sight + t.block.size * 4f;
		if(t.target != null && !t.within(t.target, reach + (t.target instanceof Unit ? ((Unit)t.target).hitSize / 2f : t.target instanceof Building ? ((Building)t.target).block.size * 4f : 0f))){
			t.target = null;
		}
		if(t.target == null && !somethingNear(t, t.team, reach)){
			t.timer.get(((Turret)t.block).timerTarget, 0f);
		}
	}
}
