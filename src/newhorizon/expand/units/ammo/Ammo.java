package newhorizon.expand.units.ammo;

import arc.Core;
import arc.graphics.Color;
import arc.scene.style.TextureRegionDrawable;
import mindustry.entities.bullet.BulletType;
import newhorizon.NewHorizon;

/** One kind of ammunition a unit can be switched to (see {@link AmmoSwitchAbility}). */
public class Ammo{
	/** Short name: "piercing" gives the bundle keys ammo.nh-piercing and the icon ammo-piercing. */
	public final String name;
	public final BulletType bullet;
	public final Color color;
	/** The command button that picks it; null for the standard ammunition, which is what no button means. */
	public AmmoStance stance;

	public Ammo(String name, BulletType bullet){
		this.name = name;
		this.bullet = bullet;
		this.color = bullet.hitColor;
	}

	public String localized(){
		return Core.bundle.get("ammo.nh-" + name, name);
	}

	public String description(){
		return Core.bundle.get("ammo.nh-" + name + ".description", "");
	}

	public TextureRegionDrawable icon(){
		return new TextureRegionDrawable(Core.atlas.find(NewHorizon.name("ammo-" + name)));
	}
}
