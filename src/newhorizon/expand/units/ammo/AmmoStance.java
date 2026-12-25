package newhorizon.expand.units.ammo;

import arc.scene.style.TextureRegionDrawable;
import mindustry.ai.UnitStance;

/** The command button that loads one kind of ammunition. Only one can be on at a time; with none on, the unit fires its standard rounds. */
public class AmmoStance extends UnitStance{
	public final Ammo ammo;

	public AmmoStance(Ammo ammo){
		super("nh-ammo-" + ammo.name, "cancel", null);
		this.ammo = ammo;
	}

	@Override
	public String localized(){
		return ammo.localized();
	}

	@Override
	public TextureRegionDrawable getIcon(){
		return ammo.icon();
	}
}
