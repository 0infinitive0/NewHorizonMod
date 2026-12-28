package newhorizon.content.nuke;

import arc.graphics.Color;
import mindustry.Vars;
import mindustry.type.UnitType;
import newhorizon.expand.units.transport.TransportUnitType;
import newhorizon.expand.zmodular.TransportEntity;

/** The Porter: the flyer that moves blocks about. */
public class TransportUnits{
	public static UnitType porter;

	public static void load(){
		TransportUnitType.hook();

		//A unit's own name is plain: the game puts the mod's name in front of it.
		porter = new TransportUnitType("porter"){{
			constructor = TransportEntity::create;
			outlineColor = Color.valueOf("1b1b22");
			flying = true;
			lowAltitude = true;
			health = 700f;
			armor = 4f;
			hitSize = 20f;
			speed = 2.6f;
			accel = 0.07f;
			drag = 0.05f;
			rotateSpeed = 6f;
			engineOffset = 12f;
			engineSize = 3.5f;
			//Room for one block of up to 4x4.
			payloadCapacity = (4f * 4f) * Vars.tilePayload;
			pickupUnits = false;
			isEnemy = false;
		}};
	}
}
