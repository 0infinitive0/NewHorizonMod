package newhorizon.expand.block.distribution;

import arc.Core;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.TextureRegion;
import arc.math.geom.Geometry;
import arc.math.geom.Point2;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.Vars;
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
	/**
	 * What a bridge is drawn from, so that bridges side by side make one structure: the plating, the frame along an open side (drawn for the
	 * right side), the outer curve where two open sides meet and the inner corner where two joined sides leave a gap (both drawn for top right).
	 */
	public TextureRegion plating, edge, curve, inner;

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
		plating = Core.atlas.find(name + "-deck");
		edge = Core.atlas.find(name + "-edge");
		curve = Core.atlas.find(name + "-curve");
		inner = Core.atlas.find(name + "-inner");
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
			Draw.rect(plating, x, y);
			//Sides and corners both go anticlockwise from the right; corner i lies between sides i and i + 1.
			for(int side = 0; side < 4; side++){
				if(!joins(Geometry.d4[side])) Draw.rect(edge, x, y, side * 90f);
			}
			for(int corner = 0; corner < 4; corner++){
				boolean first = joins(Geometry.d4[corner]), second = joins(Geometry.d4[(corner + 1) % 4]);
				if(!first && !second) Draw.rect(curve, x, y, corner * 90f);
				else if(first && second && !joins(Geometry.d8edge[corner])) Draw.rect(inner, x, y, corner * 90f);
			}
		}

		/** Whether there is a bridge, of any team, that many tiles over. */
		private boolean joins(Point2 offset){
			Tile next = Vars.world.tile(tile.x + offset.x, tile.y + offset.y);
			return next != null && next.block() == block;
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
