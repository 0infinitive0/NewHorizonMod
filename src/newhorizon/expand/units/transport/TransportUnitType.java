package newhorizon.expand.units.transport;

import arc.Core;
import arc.Events;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.math.geom.Geometry;
import mindustry.Vars;
import mindustry.core.World;
import mindustry.game.EventType;
import mindustry.gen.Building;
import mindustry.gen.Call;
import mindustry.gen.Payloadc;
import mindustry.gen.Player;
import mindustry.gen.Unit;
import mindustry.graphics.Drawf;
import mindustry.graphics.Layer;
import mindustry.graphics.Pal;
import mindustry.type.UnitType;
import mindustry.world.Block;
import mindustry.world.Build;
import mindustry.world.Tile;
import mindustry.world.blocks.payloads.BuildPayload;
import mindustry.world.meta.BuildVisibility;

/**
 * A flyer that moves blocks for its pilot by the cursor: click a block of your own within reach to lift it, click where it is to go to set it
 * down. The game's payload system carries it, so it keeps what it holds and how it is set; the usual pick up and drop keys still work too.
 */
public class TransportUnitType extends UnitType{
	/** How far from the unit a block can be lifted or set down. */
	public float reach = 20f * Vars.tilesize;

	private static boolean hooked;

	public TransportUnitType(String name){
		super(name);
	}

	/** Taps reach the server from every player, so the lifting is done there. */
	public static void hook(){
		if(hooked) return;
		hooked = true;
		Events.on(EventType.TapEvent.class, e -> tap(e.player, e.tile));
	}

	public static void tap(Player player, Tile tile){
		if(Vars.net.client() || player == null || tile == null) return;
		Unit unit = player.unit();
		if(unit == null || !(unit.type instanceof TransportUnitType type) || !(unit instanceof Payloadc carrier)) return;
		//A click that is giving orders to other units is not for this one.
		if(player == Vars.player && Vars.control != null && Vars.control.input.commandMode) return;
		if(!carrier.hasPayload()){
			Building build = tile.build;
			if(build != null && type.canLift(unit, build)) Call.pickedBuildPayload(unit, build, true);
		}else{
			//After the game has finished with this click: set down at once, the block would take the click too and open its menu.
			Core.app.post(() -> type.setDown(unit, tile.x, tile.y));
		}
	}

	public boolean canLift(Unit unit, Building build){
		return unit instanceof Payloadc carrier && !carrier.hasPayload()
			&& build.team == unit.team && build.block.buildVisibility != BuildVisibility.hidden && build.canPickup() && carrier.canPickup(build)
			&& unit.within(build, reach + build.block.size * Vars.tilesize / 2f);
	}

	/** Whether the block the unit is carrying can go on that tile. */
	public boolean canSetDown(Unit unit, int x, int y){
		if(!(unit instanceof Payloadc carrier) || !carrier.hasPayload() || !(carrier.payloads().peek() instanceof BuildPayload payload)) return false;
		Block block = payload.block();
		return unit.within(x * Vars.tilesize + block.offset, y * Vars.tilesize + block.offset, reach + block.size * Vars.tilesize / 2f)
			&& Build.validPlace(block, payload.build.team, x, y, payload.build.rotation, false);
	}

	public void setDown(Unit unit, int x, int y){
		if(!unit.isAdded() || !canSetDown(unit, x, y)) return;
		Block block = ((BuildPayload)((Payloadc)unit).payloads().peek()).block();
		Call.payloadDropped(unit, x * Vars.tilesize + block.offset, y * Vars.tilesize + block.offset);
	}

	@Override
	public void draw(Unit unit){
		super.draw(unit);
		//The pilot alone sees what a click would do.
		if(unit.isLocal()) drawCursor(unit);
		Draw.reset();
	}

	private void drawCursor(Unit unit){
		Draw.z(Layer.overlayUI);
		Drawf.dashCircle(unit.x, unit.y, reach, Pal.accent);
		//A touch screen has no cursor to show anything under.
		if(Vars.mobile) return;
		int x = World.toTile(Core.input.mouseWorldX()), y = World.toTile(Core.input.mouseWorldY());
		Tile tile = Vars.world.tile(x, y);
		if(tile == null || !(unit instanceof Payloadc carrier)) return;

		if(!carrier.hasPayload()){
			Building build = tile.build;
			if(build != null && canLift(unit, build)){
				Drawf.line(Pal.accent, unit.x, unit.y, build.x, build.y);
				square(build.x, build.y, build.block.size, Pal.accent);
			}
		}else if(carrier.payloads().peek() instanceof BuildPayload payload){
			Block block = payload.block();
			float wx = x * Vars.tilesize + block.offset, wy = y * Vars.tilesize + block.offset;
			Color color = canSetDown(unit, x, y) ? Pal.accent : Pal.remove;
			Draw.z(Layer.overlayUI);
			Draw.mixcol(color, 0.3f);
			Draw.alpha(0.7f);
			Draw.rect(block.fullIcon, wx, wy, block.rotate ? payload.build.rotation * 90f : 0f);
			Draw.reset();
			Draw.z(Layer.overlayUI);
			Drawf.line(color, unit.x, unit.y, wx, wy);
			square(wx, wy, block.size, color);
		}
	}

	private static void square(float x, float y, int size, Color color){
		float half = size * Vars.tilesize / 2f + 1f;
		for(int i = 0; i < 4; i++){
			Drawf.line(color, x + Geometry.d8edge[i].x * half, y + Geometry.d8edge[i].y * half, x + Geometry.d8edge[(i + 1) % 4].x * half, y + Geometry.d8edge[(i + 1) % 4].y * half);
		}
	}
}
