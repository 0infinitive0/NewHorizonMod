package newhorizon.expand.status;

import arc.Events;
import arc.struct.ObjectMap;
import arc.util.Time;
import mindustry.game.EventType;
import mindustry.gen.Building;
import mindustry.gen.Groups;

/**
 * Switches blocks off for a while. The game keeps a switched-off block off until something switches it on, so this remembers every block it
 * switched off and when to turn it on again, at the start of every tick. A block that was already off for another reason (a processor, say) is left
 * alone. A block that is still off when a map is loaded (a save made during a storm) is switched on.
 */
public class PowerCut{
	private static final ObjectMap<Building, Float> off = new ObjectMap<>();
	private static boolean hooked;

	public static void hook(){
		if(hooked) return;
		hooked = true;
		Events.run(EventType.Trigger.update, PowerCut::update);
		Events.on(EventType.ResetEvent.class, e -> off.clear());
		Events.on(EventType.WorldLoadEvent.class, e -> {
			off.clear();
			Groups.build.each(b -> b.enabled = true);
		});
	}

	/** Switches a block off for {@code time} ticks (or keeps it off that long from now). Server side. */
	public static void cut(Building build, float time){
		hook();
		if(build.enabled){
			build.enabled = false;
			off.put(build, Time.time + time);
		}else if(off.containsKey(build)){
			off.put(build, Time.time + time);
		}
	}

	public static boolean isCut(Building build){
		return off.containsKey(build);
	}

	/** One tick of it (public so a test can drive it). */
	public static void update(){
		if(off.isEmpty()) return;
		for(Building b : off.keys().toSeq()){
			if(!b.isValid()){
				off.remove(b);
			}else if(off.get(b, 0f) < Time.time){
				b.enabled = true;
				off.remove(b);
			}
		}
	}
}
