package newhorizon.expand.zmodular;

import mindustry.gen.PayloadUnit;
import mindustry.world.blocks.payloads.BuildPayload;
import newhorizon.expand.entities.EntityRegister;

/**
 * The Porter's body: a payload unit that sets a block down facing the way it did when it was picked up, not the way the unit does.
 *
 * <p>The name sorts after the other classes of this package on purpose: {@link EntityRegister} gives ids in the order of the classes' names, and
 * a class that sorted earlier would move the ids of the others.
 */
public class TransportEntity extends PayloadUnit{
	@Override
	public int classId(){
		return EntityRegister.getID(TransportEntity.class);
	}

	@Override
	public boolean dropBlock(BuildPayload payload){
		float facing = rotation;
		rotation = payload.build.rotation * 90f;
		boolean done = super.dropBlock(payload);
		rotation = facing;
		return done;
	}

	public static TransportEntity create(){
		return new TransportEntity();
	}
}
