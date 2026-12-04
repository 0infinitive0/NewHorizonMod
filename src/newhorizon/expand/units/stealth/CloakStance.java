package newhorizon.expand.units.stealth;

import arc.Core;
import arc.scene.style.TextureRegionDrawable;
import mindustry.ai.UnitStance;
import mindustry.gen.Icon;

/** The Cloak button of a stealth unit: while it is on, the unit is cloaked (and cannot shoot); off, it is visible and armed (see {@link StealthAbility}). */
public class CloakStance extends UnitStance{
	public CloakStance(){
		super("nh-cloak", "eyeOff", null);
	}

	@Override
	public String localized(){
		return Core.bundle.get("stance.nh-cloak", "Cloak");
	}

	@Override
	public TextureRegionDrawable getIcon(){
		return Icon.eyeOff;
	}
}
