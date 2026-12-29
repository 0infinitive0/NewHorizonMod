package newhorizon.content.blocks;

import mindustry.content.Blocks;
import mindustry.content.TechTree;
import mindustry.content.TechTree.TechNode;
import mindustry.content.UnitTypes;
import mindustry.ctype.UnlockableContent;
import mindustry.game.Objectives;
import newhorizon.content.supply.SupplyBlocks;

/**
 * The fast belts (conveyors, plastanium conveyors, junctions, routers, distributors) and the Stack Drill are researched in the base game's
 * Serpulo tree, under the blocks they improve, not in the New Horizon tree.
 */
public class BaseGameTechTree{
	public static void loadOtherPlanets(){
		belts();
		stackDrill();
		airDefense();
		navalDefense();
		fortress();
	}

	private static TechNode find(UnlockableContent content){
		return content == null ? null : TechTree.all.find(n -> n.content == content);
	}

	private static TechNode child(TechNode parent, UnlockableContent content){
		if(parent == null || content == null) return null;
		return new TechNode(parent, content, content.researchRequirements());
	}

	private static void belts(){
		if(FastBelts.plain[0] == null) return;

		//Plain conveyors: after the top Supply conveyor if that is in the tree, else after the titanium conveyor.
		TechNode top = SupplyBlocks.conveyors != null && SupplyBlocks.conveyors[3] != null ? find(SupplyBlocks.conveyors[3]) : null;
		TechNode c = top != null ? top : find(Blocks.titaniumConveyor);
		for(int i = 0; i < 3; i++){
			c = child(c, FastBelts.plain[i]);
			if(i == 0 && c != null) c.objectives.add(new Objectives.Research(Blocks.titaniumConveyor));
		}

		//Plastanium conveyors under the base game's.
		TechNode p = find(Blocks.plastaniumConveyor);
		for(int i = 0; i < 3; i++) p = child(p, FastBelts.batch[i]);

		//Junctions under the junction.
		TechNode j = find(Blocks.junction);
		for(int i = 0; i < 3; i++) j = child(j, FastBelts.junction[i]);

		//Routers under the router, each distributor under the router of its tier.
		TechNode r = find(Blocks.router);
		for(int i = 0; i < 3; i++){
			r = child(r, FastBelts.router[i]);
			child(r, FastBelts.distributor[i]);
		}
	}

	private static void stackDrill(){
		//Next to the laser drill (thorium is its tier too); the Mega it is fed with has to be known first.
		TechNode drill = child(find(Blocks.laserDrill), ProductionBlocks.stackDrill);
		if(drill != null) drill.objectives.add(new Objectives.Research(UnitTypes.mega));
	}

	private static void airDefense(){
		if(AirDefenseBlocks.aaMissileBattery == null) return;
		//The missile battery next to the Ripple's other children, the lure under the Scatter.
		child(find(Blocks.ripple), AirDefenseBlocks.aaMissileBattery);
		child(find(Blocks.scatter), AirDefenseBlocks.lureBeacon);
	}

	private static void navalDefense(){
		if(NavalDefenseBlocks.tidebreaker == null) return;
		child(find(Blocks.plastaniumWall), NavalDefenseBlocks.stoicWall);
		//The launcher takes radiation nukes, so those are researched first.
		TechNode launcher = child(find(Blocks.ripple), NavalDefenseBlocks.tidebreaker);
		if(launcher != null && newhorizon.content.nuke.NukeUnits.radiation != null){
			launcher.objectives.add(new Objectives.Research(newhorizon.content.nuke.NukeUnits.radiation));
		}
	}

	private static void fortress(){
		if(FortressBlocks.mirrorWall == null) return;
		child(find(Blocks.plastaniumWall), FortressBlocks.mirrorWall);
		child(find(Blocks.thoriumWall), FortressBlocks.aegisWall);
		child(find(UnitTypes.flare), newhorizon.content.OrbUnits.aegisOrb);
		child(find(Blocks.thoriumWall), FortressBlocks.capacitorWall);
		child(find(Blocks.titaniumWallLarge), FortressBlocks.adaptedWall);
		child(find(Blocks.surgeWall), FortressBlocks.dynamoWall);
		child(find(Blocks.surgeWall), FortressBlocks.arcWall);
		child(find(Blocks.plastaniumWall), FortressBlocks.regenWall);
		child(find(Blocks.doorLarge), FortressBlocks.phaseDoor);
		child(find(Blocks.phaseWall), FortressBlocks.domeWall);
		child(find(Blocks.surgeWall), FortressBlocks.shockWall);
		child(find(Blocks.forceProjector), FortressBlocks.shieldWall);
		child(find(Blocks.forceProjector), FortressBlocks.bastionProjector);
		child(find(Blocks.forceProjector), FortressBlocks.inertiaField);
		child(find(Blocks.mendProjector), FortressBlocks.focusMender);
		child(find(Blocks.shockMine), FortressBlocks.temporalMine);
		child(find(Blocks.shockMine), newhorizon.content.blocks.WeatherBlocks.blightMine);
	}
}
