package newhorizon.content.blocks;

import arc.graphics.Color;
import mindustry.content.Fx;
import mindustry.content.Items;
import mindustry.entities.bullet.LaserBulletType;
import mindustry.type.Category;
import mindustry.type.StatusEffect;
import mindustry.world.blocks.defense.ForceProjector;
import newhorizon.expand.block.chronos.TimeDilationField;
import newhorizon.expand.block.defence.AdaptedWall;
import newhorizon.expand.block.defence.AegisWall;
import newhorizon.expand.block.defence.ArcWall;
import newhorizon.expand.block.defence.CapacitorWall;
import newhorizon.expand.block.defence.DynamoWall;
import newhorizon.expand.block.defence.RegenWall;
import newhorizon.expand.block.defence.DomeWall;
import newhorizon.expand.block.defence.FocusMender;
import newhorizon.expand.block.defence.MirrorWall;
import newhorizon.expand.block.defence.PhaseDoor;
import newhorizon.expand.block.defence.ShockWall;
import newhorizon.expand.block.defence.TemporalMine;

import static mindustry.type.ItemStack.with;

/**
 * Nine blocks made of base game items, researched in the Serpulo tree: the Mirror Wall (sends lasers back), the Aegis Wall (spends power to soak
 * damage), the Phase Door (shut to enemies, open to allies), the Dome Wall (also holds flying enemies), the Shield Wall and the Bastion Projector
 * (shields), the Focus Mender (heals one block, fast), the Shock Wall (knocks enemies away) and the Temporal Mine (freezes and disarms).
 */
public class FortressBlocks{
	public static MirrorWall mirrorWall;
	public static AegisWall aegisWall;
	public static AdaptedWall adaptedWall;
	public static CapacitorWall capacitorWall;
	public static DynamoWall dynamoWall;
	public static ArcWall arcWall;
	public static RegenWall regenWall;
	public static PhaseDoor phaseDoor;
	public static DomeWall domeWall;
	public static ForceProjector shieldWall, bastionProjector;
	public static FocusMender focusMender;
	/** Enemy shots that enter it all but stop, and run out where they are. */
	public static TimeDilationField inertiaField;
	/** Keeps a unit in the Inertia Field nearly still. */
	public static StatusEffect inertiaDrag;
	public static ShockWall shockWall;
	public static TemporalMine temporalMine;
	/** A small flyer with a weak continuous laser that is always on, for trying out walls (built in the Ground Factory). */
	/** A weak continuous laser that never stops and needs nothing, for trying out the Mirror Wall and the other defences. */

	/** Holds a flying unit nearly still. */
	public static StatusEffect domeLock;

	public static void load(){
		newhorizon.expand.block.defence.WallPowerShare.init();
		domeLock = new StatusEffect("dome-lock"){{
			color = Color.valueOf("c7a4ff");
			speedMultiplier = 0.08f;
			effect = Fx.none;
		}};

		mirrorWall = new MirrorWall("mirror-wall"){{
			requirements(Category.defense, with(Items.plastanium, 20, Items.titanium, 24, Items.silicon, 30, Items.metaglass, 20));
			size = 2;
			health = 1900;
			armor = 4f;
			beam = new LaserBulletType(0f){{
				length = 230f;
				width = 14f;
				lifetime = 16f;
				colors = new Color[]{Color.valueOf("7fd8ff").a(0.4f), Color.valueOf("b8ecff"), Color.white};
				hitEffect = Fx.hitLaserBlast;
				hitColor = Color.valueOf("7fd8ff");
				shootEffect = Fx.none;
				smokeEffect = Fx.none;
				despawnEffect = Fx.none;
				collidesAir = true;
				collidesGround = true;
			}};
		}};

		aegisWall = new AegisWall("aegis-wall"){{
			requirements(Category.defense, with(Items.thorium, 36, Items.silicon, 40, Items.lead, 40, Items.surgeAlloy, 12));
			size = 2;
			health = 2600;
			armor = 6f;
			capacity = 4000f;
			consumePower(3f);
		}};

		//A battery that is a wall: 60000 power, shared with the walls that touch it.
		capacitorWall = new CapacitorWall("capacitor-wall"){{
			requirements(Category.defense, with(Items.thorium, 30, Items.silicon, 40, Items.lead, 60, Items.graphite, 30));
			size = 2;
			health = 2200;
			armor = 4f;
			consumePowerBuffered(60000f);
		}};

		//A battery that makes 0.8 power for every point of damage that reaches it.
		dynamoWall = new DynamoWall("dynamo-wall"){{
			requirements(Category.defense, with(Items.thorium, 40, Items.silicon, 60, Items.lead, 40, Items.surgeAlloy, 14, Items.plastanium, 10));
			size = 2;
			health = 8400;
			armor = 6f;
			generateRatio = 0.8f;
			consumePowerBuffered(24000f);
		}};

		//Two bolts of 34 at the nearest enemy within 11 tiles, 100 power a volley, twice a second at most, and an answer to being hit.
		arcWall = new ArcWall("arc-wall"){{
			requirements(Category.defense, with(Items.surgeAlloy, 20, Items.thorium, 40, Items.silicon, 50, Items.titanium, 40));
			size = 2;
			health = 2400;
			armor = 4f;
			capacity = 6000f;
			consumePower(2f);
		}};

		//Mends itself 4.5% of its health a second and touching blocks half as much, for 60 and 30 power a pulse.
		regenWall = new RegenWall("regen-wall"){{
			requirements(Category.defense, with(Items.plastanium, 20, Items.thorium, 40, Items.silicon, 60, Items.metaglass, 30));
			size = 2;
			health = 2000;
			armor = 4f;
			capacity = 8000f;
			consumePower(2f);
		}};

		//Every point of damage adds 0.5 to its maximum health, with no limit.
		adaptedWall = new AdaptedWall("adapted-wall"){{
			requirements(Category.defense, with(Items.titanium, 40, Items.thorium, 20, Items.silicon, 30, Items.plastanium, 12));
			size = 2;
			health = 1800;
			armor = 4f;
			growth = 0.5f;
		}};

		phaseDoor = new PhaseDoor("phase-door"){{
			requirements(Category.defense, with(Items.phaseFabric, 30, Items.silicon, 40, Items.titanium, 24));
			size = 2;
			health = 1200;
		}};

		domeWall = new DomeWall("dome-wall"){{
			requirements(Category.defense, with(Items.phaseFabric, 30, Items.thorium, 40, Items.silicon, 60, Items.titanium, 40));
			size = 2;
			health = 2000;
			armor = 4f;
			lock = domeLock;
			consumePower(1.5f);
		}};

		shieldWall = new ForceProjector("shield-wall"){{
			requirements(Category.defense, with(Items.thorium, 80, Items.titanium, 80, Items.silicon, 120, Items.plastanium, 30));
			size = 2;
			health = 1800;
			armor = 8f;
			radius = 32f;
			shieldHealth = 1500f;
			cooldownNormal = 2.5f;
			cooldownLiquid = 1.6f;
			cooldownBrokenBase = 0.6f;
			phaseRadiusBoost = 8f;
			phaseShieldBoost = 600f;
			itemConsumer = consumeItem(Items.phaseFabric).boost();
			consumePower(3f);
		}};

		bastionProjector = new ForceProjector("bastion-projector"){{
			requirements(Category.effect, with(Items.surgeAlloy, 160, Items.thorium, 260, Items.silicon, 300, Items.plastanium, 160, Items.phaseFabric, 100));
			size = 4;
			health = 2600;
			armor = 8f;
			radius = 210f;
			shieldHealth = 8000f;
			cooldownNormal = 5f;
			cooldownLiquid = 4f;
			cooldownBrokenBase = 3.2f;
			phaseRadiusBoost = 80f;
			phaseShieldBoost = 3000f;
			itemConsumer = consumeItem(Items.phaseFabric).boost();
			consumePower(10f);
		}};

		inertiaDrag = new StatusEffect("inertia-drag"){{
			color = Color.valueOf("9b7bff");
			//Units run at the same rate in the Inertia Field as bullets do.
			speedMultiplier = 0.05f;
			reloadMultiplier = 0.05f;
		}};

		inertiaField = new TimeDilationField("inertia-field"){{
			requirements(Category.effect, with(Items.surgeAlloy, 80, Items.thorium, 100, Items.silicon, 250, Items.graphite, 150, Items.phaseFabric, 100));
			size = 3;
			health = 900;
			range = 120f;
			slow = inertiaDrag.speedMultiplier;
			unitStatus = inertiaDrag;
			longerLife = false;
			color = Color.valueOf("9b7bff");
			lightColor = Color.valueOf("d8ccff");
			clockFace = false;
			consumePower(10f);
		}};

		focusMender = new FocusMender("focus-mender"){{
			requirements(Category.effect, with(Items.titanium, 60, Items.silicon, 80, Items.plastanium, 30, Items.lead, 100));
			size = 2;
			health = 700;
			consumePower(2.5f);
			consumeItem(Items.silicon).boost();
		}};

		shockWall = new ShockWall("shock-wall"){{
			requirements(Category.defense, with(Items.surgeAlloy, 24, Items.thorium, 40, Items.silicon, 60, Items.titanium, 40));
			size = 2;
			health = 2400;
			armor = 4f;
			consumePower(3f);
		}};

		temporalMine = new TemporalMine("temporal-mine"){{
			requirements(Category.effect, with(Items.phaseFabric, 8, Items.silicon, 30, Items.titanium, 20, Items.thorium, 10));
			health = 60;
			//The Temporal Lock the temporal nuke uses: no moving, no shooting.
			lock = newhorizon.content.nuke.NukeStatus.temporalLock;
		}};

	}
}
