package newhorizon.expand.units.maw;

import arc.Core;
import arc.scene.style.TextureRegionDrawable;
import mindustry.ai.UnitStance;
import mindustry.gen.Icon;

/** The Hold ICBMs button of the Abyssal Maw: while it is on, a Maw under orders does not fire its intercontinental missiles by itself (see {@link StanceWeapon}). */
public class HoldIcbmStance extends UnitStance{
	public HoldIcbmStance(){
		super("nh-hold-icbm", "cancel", null);
	}

	@Override
	public String localized(){
		return Core.bundle.get("stance.nh-hold-icbm", "Hold ICBMs");
	}

	@Override
	public TextureRegionDrawable getIcon(){
		return Icon.cancel;
	}
}
