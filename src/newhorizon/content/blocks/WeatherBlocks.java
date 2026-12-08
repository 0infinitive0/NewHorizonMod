package newhorizon.content.blocks;

import arc.graphics.Color;
import mindustry.content.Items;
import mindustry.type.Category;
import newhorizon.content.nuke.NukeBullets;
import newhorizon.expand.block.defence.BlightMine;
import newhorizon.expand.block.weather.WeatherCrafter;
import newhorizon.expand.bullets.nuke.MeteorStormBulletType;
import newhorizon.expand.bullets.weather.LightningStormBulletType;
import newhorizon.expand.bullets.weather.NapalmRainBulletType;

import static mindustry.type.ItemStack.with;

/**
 * The Weather Crafter and its three local storms (a meteor shower, a lightning storm and a napalm rain, all of which spare the team that casts
 * them), and the Blight Mine.
 */
public class WeatherBlocks{
	public static MeteorStormBulletType meteorStrike;
	public static LightningStormBulletType lightningStorm;
	public static NapalmRainBulletType napalmRain;
	public static WeatherCrafter weatherCrafter;
	public static BlightMine blightMine;

	public static void load(){
		//Eight seconds of meteors over 18 tiles, one every 12 ticks, each a 34-wide blast of 450.
		meteorStrike = new MeteorStormBulletType(){{
			radius = 144f;
			duration = 60f * 8f;
			interval = 12f;
			fall = 48f;
			impactRadius = 34f;
			impactDamage = 450f;
			color = Color.valueOf("d9822b");
			cloud = Color.valueOf("ffb067");
			enemiesOnly = true;
		}};

		lightningStorm = new LightningStormBulletType();
		napalmRain = new NapalmRainBulletType();

		weatherCrafter = new WeatherCrafter("weather-crafter"){{
			requirements(Category.effect, with(Items.phaseFabric, 120, Items.surgeAlloy, 150, Items.plastanium, 150, Items.thorium, 250, Items.silicon, 350));
			health = 4200;
			armor = 6f;
			consumePower(6f);
			storms = new mindustry.entities.bullet.BulletType[]{meteorStrike, lightningStorm, napalmRain};
		}};

		blightMine = new BlightMine("blight-mine"){{
			requirements(Category.effect, with(Items.sporePod, 20, Items.silicon, 30, Items.titanium, 15, Items.lead, 20));
			health = 60;
		}};
	}
}
