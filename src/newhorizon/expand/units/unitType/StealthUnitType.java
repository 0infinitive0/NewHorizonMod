package newhorizon.expand.units.unitType;

import mindustry.Vars;
import mindustry.game.Team;
import mindustry.gen.Unit;
import newhorizon.expand.units.stealth.StealthAbility;

/**
 * The type of a stealth unit: while it is cloaked and no radar has seen it, the enemy cannot target it ({@code targetable}); it is not drawn for the
 * enemy either, only the shimmer of its cloak. It can still be hit (nothing here changes {@code hittable}).
 */
public class StealthUnitType extends NHUnitType{
	public StealthUnitType(String name){
		super(name);
	}

	@Override
	public boolean targetable(Unit unit, Team targeter){
		StealthAbility a = StealthAbility.of(unit);
		if(a != null && targeter != unit.team && a.concealed()) return false;
		return super.targetable(unit, targeter);
	}

	@Override
	public void draw(Unit unit){
		StealthAbility a = StealthAbility.of(unit);
		boolean viewerIsEnemy = !Vars.headless && Vars.player != null && Vars.player.team() != unit.team;
		if(a != null && viewerIsEnemy && a.concealed()){
			a.drawShimmer(unit);
			return;
		}
		super.draw(unit);
	}
}
