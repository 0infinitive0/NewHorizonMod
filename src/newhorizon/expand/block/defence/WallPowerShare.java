package newhorizon.expand.block.defence;

import arc.Events;
import arc.struct.Seq;
import arc.util.Time;
import mindustry.Vars;
import mindustry.game.EventType;
import mindustry.gen.Building;
import mindustry.game.Teams;
import mindustry.world.meta.BlockFlag;
import mindustry.world.blocks.defense.Wall;

/**
 * Walls that hold power hand it to the walls that touch them. Any wall that keeps a power store takes part, and a row of such walls levels its
 * stores out, as fractions of what each can hold (a wall that holds less takes in less): a store the wall owns itself (it implements {@link Store};
 * the Aegis Wall does) or a power buffer ({@code consumePowerBuffered}) on any {@link Wall}. Each tick the fuller wall gives the emptier one part of the
 * difference, at most {@link #rate} units; one wall on the grid charges the whole row.
 */
public class WallPowerShare{
	/** The most power one wall passes to a neighbour each tick, in power units (a power buffer passes at least a six-hundredth of what it holds in full, so a big one is not slow). */
	public static float rate = 30f;
	/** How much of the gap in fill (in power) is closed each step. */
	public static final float closing = 0.5f;
	/** The walls with a power buffer are visited every this many ticks (the ones that keep their own store do it in their own update). */
	private static final float step = 3f;
	private static boolean hooked;
	private static float counter;

	/** A wall's own power store. */
	public interface Store{
		float stored();

		void stored(float value);

		float capacity();
	}

	/** A power buffer of a plain wall, seen as a store. */
	private static class Buffer implements Store{
		final Building b;

		Buffer(Building b){
			this.b = b;
		}

		@Override
		public float stored(){
			return b.power.status * capacity();
		}

		@Override
		public void stored(float value){
			b.power.status = Math.max(0f, Math.min(1f, value / capacity()));
		}

		@Override
		public float capacity(){
			return b.block.consPower.capacity;
		}
	}

	/** Whether {@code b} is a wall with a power buffer of the second kind. */
	public static boolean buffered(Building b){
		return b.block instanceof Wall && b.power != null && b.block.consPower != null && b.block.consPower.buffered && b.block.consPower.capacity > 0f;
	}

	/** The store of a wall, or null if it has none. */
	public static Store store(Building b){
		if(b instanceof Store s) return s;
		return buffered(b) ? new Buffer(b) : null;
	}

	/**
	 * Marks a wall with a power buffer as a battery for the block indexer (a plain wall does not update itself, so it is not in the update list,
	 * and the indexer is how every one of them is found, saves included). Done for every such wall once all content has loaded.
	 */
	public static void flag(mindustry.world.Block block){
		if(block instanceof Wall && block.consPower != null && block.consPower.buffered && !block.flags.contains(BlockFlag.battery)){
			block.flags = block.flags.with(BlockFlag.battery);
		}
	}

	/** Registers the update of the walls with a power buffer; once is enough. */
	public static void init(){
		if(hooked) return;
		hooked = true;
		Events.on(EventType.ContentInitEvent.class, e -> Vars.content.blocks().each(WallPowerShare::flag));
		Events.run(EventType.Trigger.update, () -> {
			if(!Vars.state.isGame()) return;
			counter += Time.delta;
			if(counter < step) return;
			float delta = counter;
			counter = 0f;
			//A buffered block is flagged as a battery whether or not it updates itself, which a plain wall does not; so the indexer has them all.
			for(Teams.TeamData data : Vars.state.teams.present){
				Seq<Building> list = Vars.indexer.getFlagged(data.team, BlockFlag.battery);
				for(int i = 0; i < list.size; i++){
					Building b = list.get(i);
					if(!(b instanceof Store) && buffered(b)) share(b, delta, Math.max(rate, b.block.consPower.capacity / 600f));
				}
			}
		});
	}

	/** Hands part of the difference to every touching wall that holds a smaller share of its capacity; {@code delta} is the ticks it stands for and {@code rate} the most power it may pass each tick. */
	public static void share(Building from, float delta, float rate){
		Store a = store(from);
		if(a == null || a.stored() <= 1f) return;
		for(int i = 0; i < from.proximity.size; i++){
			Building other = from.proximity.get(i);
			Store n = store(other);
			if(n == null || !(other.block instanceof Wall)) continue;
			float sa = a.stored(), ca = a.capacity(), sn = n.stored(), cn = n.capacity();
			//The amount that would give both the same fill.
			float level = (sa * cn - sn * ca) / (ca + cn);
			if(level <= 0.5f) continue;
			float move = Math.min(Math.min(level * closing, rate * delta), Math.min(sa, cn - sn));
			if(move <= 0f) continue;
			a.stored(sa - move);
			n.stored(sn + move);
		}
	}
}
