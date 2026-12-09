package newhorizon.content.blocks;

import arc.graphics.Color;
import mindustry.content.Items;
import mindustry.entities.pattern.ShootAlternate;
import mindustry.gen.Sounds;
import mindustry.graphics.Pal;
import mindustry.type.Category;
import mindustry.type.Item;
import newhorizon.content.nuke.NukeFx;
import newhorizon.content.nuke.NukeStatus;
import newhorizon.content.nuke.NukeUnits;
import newhorizon.expand.block.defence.OneHitWall;
import newhorizon.expand.block.turrets.NavalNukeTurret;
import newhorizon.expand.bullets.NavalNukeBulletType;
import newhorizon.expand.bullets.nuke.ZoneBulletType;

import static mindustry.type.ItemStack.with;

/**
 * Two blocks made of base game items, researched in the Serpulo tree: the Stoic Wall, which loses 1 health to every hit, and the Tidebreaker, a
 * missile launcher of very long range that shoots radiation nukes at naval units only.
 */
public class NavalDefenseBlocks{
	public static OneHitWall stoicWall;
	public static NavalNukeTurret tidebreaker;
	/** Stands for one round of the Tidebreaker in the game's ammo list. */
	public static Item radiationRound;
	public static NavalNukeBulletType nukeMissile;
	public static ZoneBulletType navalFallout;

	public static final float range = 550f;

	public static void load(){
		stoicWall = new OneHitWall("stoic-wall"){{
			requirements(Category.defense, with(Items.titanium, 24, Items.thorium, 40, Items.plastanium, 24, Items.silicon, 24));
			size = 2;
			health = 2000;
			armor = 0f;
		}};

		radiationRound = new Item("radiation-round", Color.valueOf("9bff4a")){{
			hidden = true;
			buildable = false;
		}};

		//The fallout of the radiation nuke at half its size, and only for enemies.
		navalFallout = new ZoneBulletType(){{
			radius = 120f;
			lifetime = 60f * 25f;
			unitDps = 0f;
			buildingDps = 0f;
			unitPercent = 0.05f;
			buildingPercent = 0.04f;
			zoneStatus = NukeStatus.irradiated;
			//everything that wades through it crawls
			slowStatus = NukeStatus.falloutSlow;
			buildingSlow = 0.6f;
			color = Color.valueOf("9bff4a");
			particle = NukeFx.fallout;
			particleDensity = 0.000028f;
			enemiesOnly = true;
		}};

		nukeMissile = new NavalNukeBulletType(6f){{
			sprite = NukeUnits.radiationActive;
			blastRadius = 110f;
			dose = 0.25f;
			zone = navalFallout;
			//one nuke is four rounds
			ammoMultiplier = 4f;
			lifetime = NavalDefenseBlocks.range / 6f * 1.1f;
		}};

		tidebreaker = new NavalNukeTurret("tidebreaker"){{
			requirements(Category.turret, with(Items.titanium, 400, Items.silicon, 350, Items.plastanium, 200, Items.thorium, 250, Items.surgeAlloy, 150));
			size = 4;
			health = 5000;
			armor = 8f;
			this.range = NavalDefenseBlocks.range;
			reload = 480f;
			rotateSpeed = 1.6f;
			//water or cryofluid speeds the reload
			coolant = consumeCoolant(0.3f);
			recoil = 2f;
			inaccuracy = 0.5f;
			maxAmmo = 12;
			ammoPerShot = 1;
			consumeAmmoOnce = false;
			targetAir = false;
			targetGround = true;
			//only naval units, no structures
			unitFilter = u -> u.type.naval;
			buildingFilter = b -> false;
			unitSort = mindustry.entities.UnitSorts.strongest;
			shootSound = Sounds.shootMissileLarge;
			outlineColor = Pal.darkOutline;
			nukes = new mindustry.type.UnitType[]{NukeUnits.radiation, NukeUnits.radiationActive};
			round = radiationRound;

			//two at a time
			shoot = new ShootAlternate(){{
				shots = 2;
				shotDelay = 12f;
				spread = 24f;
				barrels = 2;
			}};

			NavalNukeTurret.RackDraw d = new NavalNukeTurret.RackDraw();
			d.missile = NukeUnits.radiationActive;
			drawer = d;

			ammo(radiationRound, nukeMissile);
		}};
	}
}
