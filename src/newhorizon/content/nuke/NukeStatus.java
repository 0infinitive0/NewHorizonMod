package newhorizon.content.nuke;

import arc.graphics.Color;
import mindustry.content.Fx;
import mindustry.type.StatusEffect;

public class NukeStatus{
	/** Radioactive fallout: sluggishness (the damage comes from the zone, as a share of health). */
	public static StatusEffect irradiated;
	/** Wading through fallout: a heavy drag on movement, nothing else. */
	public static StatusEffect falloutSlow;
	/** Hit by an electromagnetic pulse: nearly stopped, weapons offline. */
	public static StatusEffect empShock;
	/** Frozen in time and disarmed: cannot move or shoot. */
	public static StatusEffect temporalLock;
	/** In a tornado: cannot walk or fly off on its own. */
	public static StatusEffect tornadoCaught;
	/** A nuke launched from orbit: nothing can target or hit it. Not shown, no other effect. */
	public static StatusEffect highAltitude;
	/** Scorched by a Serpent's flames: cannot heal for a moment (see NoHeal). */
	public static StatusEffect unhealable;
	/** Lost in fog: an AI shooter with this cannot see farther than a few tiles (see Blind). Gives no other effect. */
	public static StatusEffect blinded;
	/** Cannot turn: the body and the rotating weapons keep facing the way they were (see TurnLock). Gives no other effect. */
	public static StatusEffect turnLocked;
	/** Caught in a wind blast: it cannot walk against the wind. */
	public static StatusEffect windswept;
	/** Hit by a tidal wave: soaked and slowed, and not hit again by the same wave. */
	public static StatusEffect tideSoaked;

	public static void load(){
		irradiated = new StatusEffect("irradiated"){{
			color = Color.valueOf("9bff4a");
			speedMultiplier = 0.8f;
			healthMultiplier = 0.85f;
			effect = Fx.sporeSlowed;
			effectChance = 0.12f;
		}};

		falloutSlow = new StatusEffect("fallout-slow"){{
			color = Color.valueOf("9bff4a");
			speedMultiplier = 0.4f;
			effect = Fx.none;
		}};

		empShock = new StatusEffect("emp-shock"){{
			color = Color.valueOf("7fd8ff");
			speedMultiplier = 0.35f;
			reloadMultiplier = 0f;
			disarm = true;
			effect = Fx.shootSmallSmoke;
			effectChance = 0.1f;
		}};

		newhorizon.expand.status.NoHeal.hook();
		unhealable = new StatusEffect("unhealable"){
			{
				color = Color.valueOf("ff7846");
				effect = Fx.none;
			}

			@Override
			public void update(mindustry.gen.Unit unit, mindustry.entities.units.StatusEntry entry){
				super.update(unit, entry);
				newhorizon.expand.status.NoHeal.hold(unit);
			}
		};

		blinded = new StatusEffect("blinded"){{
			color = Color.valueOf("c9d1d9");
			effect = Fx.none;
		}};
		newhorizon.expand.status.Blind.hook(blinded);

		windswept = new StatusEffect("windswept"){{
			color = Color.valueOf("dfe9f2");
			speedMultiplier = 0.55f;
			effect = Fx.none;
		}};

		tideSoaked = new StatusEffect("tide-soaked"){{
			color = Color.valueOf("4fa8e8");
			speedMultiplier = 0.65f;
			effect = Fx.wet;
			effectChance = 0.1f;
		}};

		turnLocked = new StatusEffect("turn-locked"){{
			color = Color.valueOf("9fb4cc");
			effect = Fx.shootSmallSmoke;
			effectChance = 0.05f;
		}};
		newhorizon.expand.status.TurnLock.hook(turnLocked);

		highAltitude = new StatusEffect("high-altitude"){{
			show = false;
			effect = Fx.none;
		}};

		tornadoCaught = new StatusEffect("tornado-caught"){{
			color = Color.valueOf("9bb7d4");
			speedMultiplier = 0f;
			show = false;
			effect = Fx.none;
		}};

		temporalLock = new StatusEffect("temporal-lock"){{
			color = Color.valueOf("2b9bff");
			speedMultiplier = 0f;
			reloadMultiplier = 0f;
			dragMultiplier = 5f;
			disarm = true;
			effect = Fx.freezing;
			effectChance = 0.06f;
		}};
	}
}
