package newhorizon.expand.units.torpedo;

import mindustry.type.unit.MissileUnitType;
import newhorizon.expand.zmodular.TorpedoEntity;

/** A missile unit that sails: it follows the water, homes on the nearest target (or where its launcher aims) and goes off when it arrives or runs out of time. */
public class TorpedoUnitType extends MissileUnitType{
	public TorpedoUnitType(String name){
		super(name);
		constructor = TorpedoEntity::new;
		flying = false;
		naval = true;
		controller = u -> new TorpedoAI();
	}
}
