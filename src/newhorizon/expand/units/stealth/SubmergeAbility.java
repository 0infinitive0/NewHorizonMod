package newhorizon.expand.units.stealth;

import arc.Core;
import mindustry.entities.abilities.Ability;
import mindustry.gen.Unit;

/**
 * A submarine under water: a cloak that is always on and does not disarm. Only a radar breaks it (a radar {@link #reveal reveals} every unit with a
 * {@link StealthAbility} in its range). The unit's type draws what there is to see.
 */
public class SubmergeAbility extends StealthAbility{
	public SubmergeAbility(){
		progress = 1f;
	}

	/** A new one is under water from the start: it does not take {@link #cloakTime} to go down. */
	@Override
	public Ability copy(){
		SubmergeAbility copy = (SubmergeAbility)super.copy();
		copy.progress = 1f;
		return copy;
	}

	@Override
	protected boolean wantCloak(Unit unit){
		return true;
	}

	@Override
	public void draw(Unit unit){}

	@Override
	public String localized(){
		return Core.bundle.get("ability.nh-submerged", "Submerged");
	}
}
