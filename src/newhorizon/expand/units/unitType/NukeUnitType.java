package newhorizon.expand.units.unitType;

import arc.Core;
import arc.util.Strings;
import mindustry.game.Team;
import mindustry.gen.Unit;
import mindustry.type.UnitType;
import mindustry.world.meta.Stat;
import newhorizon.content.nuke.NukeStatus;
import newhorizon.content.nuke.NukeUnits;

import static mindustry.Vars.tilesize;

/**
 * A nuke. One that has been launched from orbit is flying too high to be shot at: while it has the high altitude status, nothing
 * targets it and bullets pass it by.
 */
public class NukeUnitType extends NHUnitType{
	private static final Stat activeStat = new Stat("nh-nuke-active");

	public NukeUnitType(String name){
		super(name);
	}

	/** The Core Database lists the inactive form only (the active one is hidden), so its page also tells what the active form is like. */
	@Override
	public void setStats(){
		super.setStats();
		if(!NukeUnits.isInactive(this)) return;
		UnitType active = NukeUnits.counterpart(this);
		stats.add(activeStat, table -> table.add(Core.bundle.format("nh.nuke.active", (int)active.health,
			Strings.autoFixed(active.speed * 60f / tilesize, 1))).wrap().width(500f).left());
	}

	protected boolean high(Unit unit){
		return NukeStatus.highAltitude != null && unit.hasEffect(NukeStatus.highAltitude);
	}

	@Override
	public boolean targetable(Unit unit, Team targeter){
		return !high(unit) && super.targetable(unit, targeter);
	}

	@Override
	public boolean hittable(Unit unit){
		return !high(unit) && super.hittable(unit);
	}
}
