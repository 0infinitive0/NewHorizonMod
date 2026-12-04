package newhorizon.expand.units.stealth;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Lines;
import arc.math.Mathf;
import arc.util.Time;
import mindustry.ai.UnitStance;
import mindustry.ai.types.CommandAI;
import mindustry.entities.Units;
import mindustry.entities.abilities.Ability;
import mindustry.gen.Unit;
import mindustry.graphics.Layer;
import mindustry.type.StatusEffect;

/**
 * Cloaking for a unit that can shoot: a cloaked unit cannot be targeted by the enemy (see {@code StealthUnitType}) unless a radar has revealed it, and
 * cannot shoot (it carries {@link #cloakedStatus}, which disarms it). It can still be hit by anything that reaches it.
 *
 * <p>{@link #progress} goes from 0 (visible) to 1 (cloaked) over {@link #cloakTime} ticks; uncloaking is at once, so it can shoot on the tick it
 * uncloaks. Who decides: a unit under a Command AI follows its {@link #stance} (a new one starts with it on); a unit a player flies is cloaked unless
 * the player is firing; any other AI is cloaked while no enemy is within {@link #awakeRange}.
 */
public class StealthAbility extends Ability{
	public float cloakTime = 45f;
	/** How near an enemy has to be before an AI-flown unit uncloaks. */
	public float awakeRange = 100f;
	public Color color = Color.valueOf("8fd0d9");
	public UnitStance stance;
	public StatusEffect cloakedStatus;

	/** 0 visible, 1 cloaked. */
	public float progress;
	/** Ticks the unit stays revealed to the enemy after a radar saw it. */
	public float revealed;
	protected boolean stanceSet;

	public static StealthAbility of(Unit unit){
		for(Ability a : unit.abilities){
			if(a instanceof StealthAbility) return (StealthAbility)a;
		}
		return null;
	}

	/** Cloaked all the way, and no radar sees it: the enemy cannot target it. */
	public boolean concealed(){
		return progress >= 1f && revealed <= 0f;
	}

	public boolean cloaked(){
		return progress > 0f;
	}

	/** A radar has seen it: it can be targeted for the next {@code ticks}. */
	public void reveal(float ticks){
		revealed = Math.max(revealed, ticks);
	}

	@Override
	public Ability copy(){
		StealthAbility copy = (StealthAbility)super.copy();
		copy.progress = 0f;
		copy.revealed = 0f;
		copy.stanceSet = false;
		return copy;
	}

	/** Whether the unit should be cloaked now. */
	protected boolean wantCloak(Unit unit){
		if(unit.isPlayer()) return !unit.isShooting;
		if(unit.controller() instanceof CommandAI){
			CommandAI ai = (CommandAI)unit.controller();
			if(stance == null) return false;
			if(!stanceSet){
				stanceSet = true;
				ai.setStance(stance, true);
			}
			return ai.hasStance(stance);
		}
		float range = Math.max(awakeRange, unit.range());
		return Units.closestTarget(unit.team, unit.x, unit.y, range, u -> u.checkTarget(unit.type.targetAir, unit.type.targetGround), t -> unit.type.targetGround) == null;
	}

	@Override
	public void update(Unit unit){
		revealed = Math.max(0f, revealed - Time.delta);
		if(wantCloak(unit)) progress = Math.min(1f, progress + Time.delta / cloakTime);
		else progress = 0f;

		if(cloakedStatus != null){
			if(progress > 0f) unit.apply(cloakedStatus, 4f);
			else if(unit.hasEffect(cloakedStatus)) unit.unapply(cloakedStatus);
		}
	}

	/** The faint ring that shows where a cloaked unit is, to everyone. */
	public void drawShimmer(Unit unit){
		if(progress <= 0f) return;
		Draw.z(Layer.flyingUnit + 0.5f);
		float a = (0.14f + 0.1f * Mathf.absin(Time.time, 20f, 1f)) * progress;
		Draw.color(color, a);
		Lines.stroke(2f);
		Lines.circle(unit.x, unit.y, unit.hitSize * 0.62f);
		Lines.stroke(1f);
		Lines.circle(unit.x, unit.y, unit.hitSize * 0.46f);
		Draw.reset();
	}

	@Override
	public void draw(Unit unit){
		drawShimmer(unit);
	}

	@Override
	public String localized(){
		return Core.bundle.get("ability.nh-stealth", "Cloak");
	}
}
