package newhorizon.expand.units.unitType;

import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Lines;
import arc.math.Mathf;
import arc.util.Time;
import mindustry.Vars;
import mindustry.gen.Unit;
import mindustry.graphics.Drawf;
import mindustry.graphics.Layer;
import mindustry.graphics.Pal;
import newhorizon.expand.units.stealth.StealthAbility;
import newhorizon.expand.zmodular.UnderwaterEntity;

/**
 * The type of a submarine (with a {@code SubmergeAbility}). An enemy sees nothing at all of it, not even the ring a cloaked unit leaves, unless their
 * radar covers it. Whoever does see it sees it under the water; a red ring marks it while a radar has it.
 */
public class SubmarineUnitType extends StealthUnitType{
	public SubmarineUnitType(String name){
		super(name);
		constructor = UnderwaterEntity::new;
		//No wake, engine glow or shadow to give it away.
		trailLength = 0;
		engineSize = 0f;
		drawSoftShadow = false;
	}

	@Override
	public void draw(Unit unit){
		StealthAbility a = StealthAbility.of(unit);
		if(a != null && a.concealed() && !Vars.headless && Vars.player != null && Vars.player.team() != unit.team) return;

		Drawf.underwater(() -> super.draw(unit));

		if(a != null && a.revealed > 0f){
			Draw.z(Layer.flyingUnit + 0.5f);
			Draw.color(Pal.remove, 0.5f + Mathf.absin(Time.time, 6f, 0.4f));
			Lines.stroke(1.5f);
			Lines.circle(unit.x, unit.y, unit.hitSize * 0.75f);
			Draw.reset();
		}
	}
}
