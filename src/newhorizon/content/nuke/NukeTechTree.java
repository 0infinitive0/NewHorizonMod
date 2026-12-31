package newhorizon.content.nuke;

import arc.struct.Seq;
import mindustry.content.Blocks;
import mindustry.content.Items;
import mindustry.content.Planets;
import mindustry.content.TechTree;
import mindustry.content.TechTree.TechNode;
import mindustry.ctype.UnlockableContent;
import mindustry.game.Objectives;
import mindustry.type.ItemStack;
import newhorizon.content.NHBlocks;

import static mindustry.content.TechTree.node;

/**
 * The nukes belong to no faction: their branch hangs on its own from the Serpulo, Erekir and New Horizon trees, behind each tree's
 * silicon block, like the other things that work on every planet.
 */
public class NukeTechTree{
	private static final ItemStack[] cost = ItemStack.with(Items.silicon, 700, Items.graphite, 500, Items.thorium, 400);

	/** Inside the New Horizon tree. */
	public static void load(){
		node(NukeBlocks.nukeBuilder, cost, Seq.with(new Objectives.Research(NHBlocks.jumpGatePrimary)), () -> fill(TechTree.context()));
	}

	/** The vanilla trees of the other planets. */
	public static void loadOtherPlanets(){
		attach(Planets.serpulo == null ? null : Planets.serpulo.techTree, Blocks.siliconSmelter);
		attach(Planets.erekir == null ? null : Planets.erekir.techTree, Blocks.siliconArcFurnace);
		//The Omni Miner hangs on the mono's node, where its Air Factory is.
		TechNode mono = TechTree.all.find(n -> n.content == mindustry.content.UnitTypes.mono);
		if(mono != null && OmniDrones.omniMiner != null) new TechNode(mono, OmniDrones.omniMiner, OmniDrones.omniMiner.researchRequirements());
		//The submarine hangs on the Naval Factory that builds it.
		TechNode navalFactory = TechTree.all.find(n -> n.content == Blocks.navalFactory);
		if(navalFactory != null) child(navalFactory, SubmarineUnits.submarine);
	}

	private static void attach(TechNode root, UnlockableContent gate){
		if(root == null || gate == null) return;
		TechNode builder = new TechNode(root, NukeBlocks.nukeBuilder, cost);
		builder.objectives.add(new Objectives.Research(gate));
		fill(builder);
	}

	private static void fill(TechNode builder){
		child(builder, PhalanxUnits.phalanx);
		child(builder, TransportUnits.porter);
		child(builder, NukeBlocks.unitBridge);
		TechNode unloader = child(builder, NukeBlocks.nukeRapidUnloader);
		child(child(unloader, NukeBlocks.fluxUnloader), NukeBlocks.phaseUnloader);
		TechNode launcher = child(builder, NukeBlocks.nukeLauncher);
		child(launcher, NukeBlocks.multiNukeLauncher);
		TechNode orbital = child(launcher, NukeBlocks.orbitalLauncher);
		child(orbital, newhorizon.content.blocks.WeatherBlocks.weatherCrafter);
		TechNode radar = child(builder, NukeBlocks.trackingRadar);
		child(radar, NukeBlocks.longRangeRadar);
		for(UnlockableContent defence : new UnlockableContent[]{NukeBlocks.cloakProjector, NukeBlocks.decoyBeacon, NukeBlocks.nukeJammer, NukeBlocks.nukeInterceptor, NukeUnits.carrier, StealthUnits.veil}){
			child(builder, defence);
		}
		TechNode siphon = null;
		for(UnlockableContent unit : NukeUnits.inactive){
			TechNode node = child(builder, unit);
			if(unit == NukeUnits.siphon) siphon = node;
		}
		//What omni-matter is for hangs off the siphon nuke, which is what makes it.
		if(siphon != null){
			//Omni-matter itself is found by getting some into the core. A leaf, so nothing has to wait for it.
			child(siphon, NukeItems.omniMatter).objectives.add(new Objectives.Produce(NukeItems.omniMatter));
			TechNode factory = child(siphon, OmniBlocks.omniFactory);
			child(factory, OmniBlocks.omniExtractor);
			child(factory, OmniBlocks.omniShield);
			child(factory, OmniBlocks.omniWall);
			child(factory, OmniBlocks.omniStabilizer);
			child(factory, OmniBlocks.antiMatterCannon);
			TechNode dock = child(factory, OmniBlocks.crabDock);
			child(dock, CrabUnits.kingCrab);
			TechNode gravityDock = child(factory, OmniBlocks.gravityDock);
			child(gravityDock, GravityUnits.gravityBase);
			TechNode abyssalDock = child(factory, OmniBlocks.abyssalDock);
			child(abyssalDock, MawUnits.abyssalMaw);
			TechNode foundry = child(factory, OmniBlocks.modularFoundry);
			TechNode frame = child(foundry, ModularUnits.frame);
			child(foundry, OmniBlocks.refitBay);
			for(newhorizon.expand.units.modular.ModulePart part : newhorizon.expand.units.modular.ModulePart.all){
				child(frame, part.pod);
			}
			TechNode nest = child(factory, OmniBlocks.serpentNest);
			TechNode head = child(nest, SerpentUnits.head);
			child(head, SerpentUnits.body);
		}
	}

	private static TechNode child(TechNode parent, UnlockableContent content){
		return new TechNode(parent, content, content.researchRequirements());
	}
}
