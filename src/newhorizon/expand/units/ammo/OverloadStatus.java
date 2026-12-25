package newhorizon.expand.units.ammo;

import arc.util.Time;
import mindustry.Vars;
import mindustry.entities.units.StatusEntry;
import mindustry.gen.Unit;

/** Overload: a stacking shock. Each stack slows a unit's movement and reload a little more. */
public class OverloadStatus extends StackingStatus{
	/** Share of speed and of fire rate each stack takes: 50 stacks leave nothing of either. */
	public float slowPerStack = 0.02f;

	public OverloadStatus(String name){
		super(name);
		//The multipliers are each unit's own, held on its entry for the status: the game saves them and sends them to other players.
		dynamic = true;
	}

	@Override
	public void update(Unit unit, StatusEntry entry){
		super.update(unit, entry);
		if(Vars.net.client()) return;
		int n = count(unit);
		if(n > 0) entry.speedMultiplier = entry.reloadMultiplier = Math.max(0f, 1f - slowPerStack * n);
		//The game reuses entries without clearing them: hand this one back clean on its last tick.
		if(entry.time <= Time.delta) entry.speedMultiplier = entry.reloadMultiplier = 1f;
	}
}
