package newhorizon.expand.units.stealth;

import arc.Core;
import arc.util.Time;
import mindustry.entities.Units;
import mindustry.game.Team;
import mindustry.entities.abilities.Ability;
import mindustry.gen.Unit;

/**
 * A submarine under water: a cloak that is always on and does not disarm. Only a radar breaks it (a radar {@link #reveal reveals} every unit with a
 * {@link StealthAbility} in its range), and another submarine's sonar: each one listens for enemy submarines within {@link #sonarRange} and reveals
 * them the same way. Listening does not give the listener away, and it finds nothing but submarines. The unit's type draws what there is to see.
 */
public class SubmergeAbility extends StealthAbility{
	/** How far it hears enemy submarines; 0 for one that cannot. */
	public float sonarRange = 0f;
	/** Ticks to the next sweep. */
	private float sweep;

	public SubmergeAbility(){
		progress = 1f;
	}

	/** A new one is under water from the start: it does not take {@link #cloakTime} to go down. */
	@Override
	public Ability copy(){
		SubmergeAbility copy = (SubmergeAbility)super.copy();
		copy.progress = 1f;
		copy.sweep = 0f;
		return copy;
	}

	@Override
	public void update(Unit unit){
		super.update(unit);
		if(sonarRange <= 0f || (sweep -= Time.delta) > 0f) return;
		sweep = 10f;
		Units.nearbyEnemies(unit.team, unit.x - sonarRange, unit.y - sonarRange, sonarRange * 2f, sonarRange * 2f, other -> {
			if(other.team == Team.derelict || !other.within(unit, sonarRange + other.hitSize / 2f)) return;
			if(StealthAbility.of(other) instanceof SubmergeAbility found) found.reveal(30f);
		});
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
