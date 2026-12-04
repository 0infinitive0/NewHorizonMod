package newhorizon.content.nuke;

import arc.graphics.Color;
import arc.struct.Seq;
import mindustry.ai.UnitStance;
import mindustry.content.Fx;
import mindustry.content.Items;
import mindustry.entities.bullet.BasicBulletType;
import mindustry.entities.pattern.ShootSpread;
import mindustry.gen.MechUnit;
import mindustry.gen.Sounds;
import mindustry.type.StatusEffect;
import mindustry.type.Weapon;
import mindustry.world.blocks.units.UnitFactory;
import newhorizon.NewHorizon;
import newhorizon.expand.units.stealth.CloakStance;
import newhorizon.expand.units.stealth.StealthAbility;
import newhorizon.expand.units.unitType.StealthUnitType;

import static mindustry.type.ItemStack.with;

/**
 * The Veil: a ground assassin that cloaks. Cloaked it cannot be targeted unless a radar sees it, and cannot shoot; it uncloaks at once and
 * fires a short-range volley of great force. Built in the Nuke Builder, researched with the nukes.
 */
public class StealthUnits{
	public static StatusEffect cloaked;
	public static UnitStance cloakStance;
	public static StealthUnitType veil;

	public static void load(){
		cloaked = new StatusEffect("cloaked"){{
			color = Color.valueOf("8fd0d9");
			disarm = true;
			effect = Fx.none;
		}};

		cloakStance = new CloakStance();

		veil = new StealthUnitType("veil"){{
			constructor = MechUnit::create;
			outlineColor = Color.valueOf("14202a");
			outlineRadius = 1;
			drawCell = false;
			mechStepParticles = false;
			health = 560f;
			armor = 5f;
			speed = 0.66f;
			hitSize = 11f;
			mechSideSway = 0.2f;
			stances = Seq.with(UnitStance.stop, UnitStance.holdFire, UnitStance.pursueTarget, cloakStance);

			weapons.add(new Weapon(NewHorizon.name("veil-rifle")){{
				x = 5f;
				y = 1f;
				mirror = false;
				reload = 60f;
				recoil = 3f;
				shootY = 9f;
				shootSound = Sounds.shootBreach;
				//a sawn-off volley: five pellets that hit hard and do not go far
				shoot = new ShootSpread(5, 6f);
				inaccuracy = 2f;
				bullet = new BasicBulletType(6f, 90f){{
					lifetime = 12.5f;
					width = 6f;
					height = 10f;
					pierceArmor = true;
					backColor = Color.valueOf("8fd0d9");
					frontColor = Color.white;
					trailColor = Color.valueOf("8fd0d9");
					trailLength = 6;
					trailWidth = 1.2f;
					hitEffect = Fx.hitBulletColor;
					shootEffect = Fx.shootBig;
				}};
			}});

			StealthAbility stealth = new StealthAbility();
			stealth.stance = cloakStance;
			stealth.cloakedStatus = cloaked;
			abilities.add(stealth);
		}};

		//Built where the nukes are built.
		if(NukeBlocks.nukeBuilder instanceof UnitFactory){
			((UnitFactory)NukeBlocks.nukeBuilder).plans.add(new UnitFactory.UnitPlan(veil, 60f * 40f, with(Items.silicon, 80, Items.graphite, 60, Items.thorium, 40)));
		}
	}
}
