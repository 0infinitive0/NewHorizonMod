package newhorizon.expand.zmodular;

import mindustry.async.PhysicsProcess;
import mindustry.game.Team;
import mindustry.gen.UnitWaterMove;
import newhorizon.expand.entities.EntityRegister;
import newhorizon.expand.units.stealth.StealthAbility;

/**
 * The entity of a submarine: a water-moving unit that is hidden from an enemy team altogether while submerged and not on their radar. The game asks
 * {@code inFogTo} before it shows a unit on the minimap, lets the cursor pick it or aims anything at it, and (in multiplayer) before it sends it to a
 * player, so this covers all of those. It moves in the underwater collision layer, under the ships.
 *
 * <p>This class is in the package that sorts last, with a name that sorts after the others there (see {@link TorpedoEntity}), so that it takes a new
 * entity id and moves none of the old ones.
 */
public class UnderwaterEntity extends UnitWaterMove{
	@Override
	public int classId(){
		return EntityRegister.getID(UnderwaterEntity.class);
	}

	@Override
	public boolean inFogTo(Team viewer){
		if(viewer != team){
			StealthAbility stealth = StealthAbility.of(this);
			if(stealth != null && stealth.concealed()) return true;
		}
		return super.inFogTo(viewer);
	}

	@Override
	public int collisionLayer(){
		return PhysicsProcess.layerUnderwater;
	}
}
