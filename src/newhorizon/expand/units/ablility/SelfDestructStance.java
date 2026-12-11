package newhorizon.expand.units.ablility;

import arc.Core;
import arc.scene.style.TextureRegionDrawable;
import mindustry.ai.UnitStance;
import mindustry.gen.Icon;

/** The Self destruct button of a unit that can blow itself up: turning it on sets the unit off at once (see {@link SelfDestructAbility}). */
public class SelfDestructStance extends UnitStance{
	public SelfDestructStance(){
		super("nh-self-destruct", "warning", null);
	}

	@Override
	public String localized(){
		return Core.bundle.get("stance.nh-self-destruct", "Self destruct");
	}

	@Override
	public TextureRegionDrawable getIcon(){
		return Icon.warning;
	}
}
