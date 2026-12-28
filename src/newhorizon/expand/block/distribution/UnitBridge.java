package newhorizon.expand.block.distribution;

import arc.Core;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.TextureRegion;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.Vars;
import mindustry.content.Blocks;
import mindustry.entities.TargetPriority;
import mindustry.gen.Building;
import mindustry.world.Block;
import mindustry.world.Tile;
import mindustry.world.blocks.environment.Floor;
import mindustry.world.meta.Env;

/**
 * A deck for ground units to cross deep water, void, slag, tar and the like. A unit on a tile with a block on it already feels nothing of the floor
 * below; but the pathfinder goes by the floor, and void is solid of itself. So while a bridge stands over a liquid or over void, the tile's floor
 * is a deck floor, and the floor it covered is put back when the bridge goes. Over a liquid the deck still counts as liquid: ships pass under.
 */
public class UnitBridge extends Block{
	/** The floor under a bridge over a liquid, and under one over void (or any other floor that is solid). */
	public Floor deck, voidDeck;
	/** The rail drawn along a side with a drop beside it. */
	public TextureRegion rail;

	public UnitBridge(String name){
		super(name);
		solid = false;
		destructible = true;
		underBullets = true;
		floating = true;
		placeableLiquid = true;
		//The only way past placeableOn, which void does not have.
		ignoreBuildDarkness = true;
		envEnabled = Env.any;
		hasShadow = false;
		priority = TargetPriority.transport;
	}

	@Override
	public void load(){
		super.load();
		rail = Core.atlas.find(name + "-rail");
	}

	private boolean isDeck(Floor floor){
		return floor == deck || floor == voidDeck;
	}

	public class UnitBridgeBuild extends Building{
		/** The floor this bridge has covered, or null if the tile's own floor was left as it is. */
		public Floor under;

		@Override
		public void onProximityAdded(){
			super.onProximityAdded();
			cover();
		}

		private void cover(){
			Floor floor = tile.floor();
			//A loaded game: the floor is the deck already, and what it covers has been read.
			if(isDeck(floor)) return;
			Floor with = floor.solid ? voidDeck : floor.isLiquid ? deck : null;
			under = with == null ? null : floor;
			if(with != null) tile.setFloor(with);
		}

		@Override
		public void onRemoved(){
			super.onRemoved();
			if(under != null && isDeck(tile.floor())) tile.setFloor(under);
		}

		@Override
		public void draw(){
			Draw.rect(region, x, y);
			for(int side = 0; side < 4; side++){
				Tile next = tile.nearby(side);
				if(next == null) continue;
				Floor floor = next.floor();
				if(floor.isDeep() || (floor.solid && next.block() == Blocks.air)) Draw.rect(rail, x, y, side * 90f);
			}
		}

		@Override
		public void write(Writes write){
			super.write(write);
			write.s(under == null ? -1 : under.id);
		}

		@Override
		public void read(Reads read, byte revision){
			super.read(read, revision);
			short id = read.s();
			under = id >= 0 && Vars.content.block(id) instanceof Floor floor ? floor : null;
		}
	}
}
