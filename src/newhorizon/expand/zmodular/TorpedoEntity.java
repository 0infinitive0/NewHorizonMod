package newhorizon.expand.zmodular;

import arc.util.Time;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.gen.TimedKillc;
import mindustry.gen.UnitWaterMove;
import newhorizon.expand.entities.EntityRegister;

/**
 * The entity of a torpedo: a missile unit that sails on water. The game's own missile entity ({@code TimedKillUnit}) does not float, so this is a
 * water-moving unit that does what a timed-kill unit does: it lives for {@link #lifetime} ticks and then dies, which sets off its warhead.
 *
 * <p>This class is in the package that sorts last (see {@link ChimeraEntity}): {@link EntityRegister} gives ids in the order of the classes'
 * names, and a class that sorted earlier would move the ids of the others.
 */
public class TorpedoEntity extends UnitWaterMove implements TimedKillc{
	public float time, lifetime;

	@Override
	public int classId(){
		return EntityRegister.getID(TorpedoEntity.class);
	}

	@Override
	public void update(){
		super.update();
		time = Math.min(time + Time.delta, lifetime);
		if(time >= lifetime) kill();
	}

	@Override public float fin(){ return lifetime <= 0f ? 1f : time / lifetime; }
	@Override public float lifetime(){ return lifetime; }
	@Override public float time(){ return time; }
	@Override public void lifetime(float v){ lifetime = v; }
	@Override public void time(float v){ time = v; }

	@Override
	public void write(Writes write){
		super.write(write);
		write.f(lifetime);
		write.f(time);
	}

	@Override
	public void read(Reads read){
		super.read(read);
		lifetime = read.f();
		time = read.f();
	}

	@Override
	public void writeSync(Writes write){
		super.writeSync(write);
		write.f(lifetime);
		write.f(time);
	}

	@Override
	public void readSync(Reads read){
		super.readSync(read);
		lifetime = read.f();
		time = read.f();
	}
}
