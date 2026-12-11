package newhorizon.expand.packets;

import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.gen.Unit;
import mindustry.net.NetConnection;
import mindustry.net.Packet;
import newhorizon.expand.units.ablility.SelfDestructAbility;

/** A player pressed the self destruct key. The server checks that the sender really flies a unit that can do it. */
public class SelfDestructPacket extends Packet{
	private byte[] DATA = NODATA;

	public SelfDestructPacket(){}

	@Override
	public void write(Writes WRITE){}

	@Override
	public void read(Reads READ, int LENGTH){
		DATA = READ.b(LENGTH);
	}

	@Override
	public void handled(){
		BAIS.setBytes(DATA);
	}

	@Override
	public void handleServer(NetConnection con){
		if(con == null || con.player == null) return;
		apply(con.player.unit());
	}

	/** Sets the unit off, if it can. */
	public static boolean apply(Unit unit){
		SelfDestructAbility a = SelfDestructAbility.of(unit);
		if(a == null) return false;
		a.detonate(unit);
		return true;
	}
}
