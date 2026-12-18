package newhorizon.expand.units.maw;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Lines;
import arc.math.Mathf;
import arc.scene.ui.layout.Table;
import mindustry.entities.abilities.Ability;
import mindustry.gen.Unit;
import mindustry.graphics.Layer;
import mindustry.graphics.Pal;
import mindustry.ui.Bar;
import newhorizon.expand.zmodular.MawEntity;

/**
 * Reactive plating: a few charges, each of which turns away one whole shot, however much damage it had. A charge that is spent starts a short
 * time in which the ship takes no damage at all and nothing more is spent; charges come back at a steady rate. The work is done where the ship
 * takes damage, in {@link MawEntity}; this class holds the numbers and draws the charges.
 *
 * <p>Damage that is not a shot is not turned away. A continuous laser's beam passes the plating, ignores armour and hurts {@link #laserMult} times
 * more. Damage over time (poison, burning, fallout) wears the plating down instead: each charge soaks {@link #dotCapacity} of the ship's health in
 * damage, no charge comes back for {@link #dotPause} ticks after the last tick of it, and what the plating cannot soak hurts {@link #dotMult} times
 * more and ignores armour.
 */
public class PlatingAbility extends Ability{
	/** How many shots it can turn away. */
	public int max = 4;
	/** Charges that come back each second. */
	public float regen = 1f;
	/** Ticks of invulnerability when a charge is spent. */
	public float window = 30f;
	/** What a continuous laser's damage is multiplied by (and it ignores armour). */
	public float laserMult = 1.5f;
	/** What damage over time is multiplied by (it ignores armour too). */
	public float dotMult = 2f;
	/** How much damage over time one charge soaks, as a share of the ship's maximum health (after {@link #dotMult}). */
	public float dotCapacity = 0.01f;
	/** Ticks after damage over time in which no charge comes back. */
	public float dotPause = 60f;
	public Color color = Color.valueOf("7fe0ff");

	@Override
	public void draw(Unit unit){
		if(!(unit instanceof MawEntity m) || unit.dead) return;
		float charge = Mathf.clamp(m.plating(this), 0f, max);
		float r = unit.hitSize * 0.62f;
		Draw.z(Layer.flyingUnit + 0.2f);
		float seg = 360f / max;
		for(int i = 0; i < max; i++){
			float f = Mathf.clamp(charge - i);
			float rot = i * seg + seg * 0.5f - 90f + unit.rotation;
			Lines.stroke(2.5f);
			Draw.color(color, 0.12f);
			Lines.arc(unit.x, unit.y, r, (seg - 14f) / 360f, rot + 7f);
			if(f > 0f){
				Draw.color(color, 0.35f + 0.5f * f);
				Lines.stroke(2.5f + 1.5f * f);
				Lines.arc(unit.x, unit.y, r, (seg - 14f) * f / 360f, rot + 7f);
			}
		}
		if(m.invuln > 0f){
			float f = Mathf.clamp(m.invuln / window);
			Draw.color(Color.white, f * 0.8f);
			Lines.stroke(3f * f + 0.5f);
			Lines.circle(unit.x, unit.y, r * 1.05f);
		}
		Draw.reset();
	}

	@Override
	public void displayBars(Unit unit, Table bars){
		if(!(unit instanceof MawEntity m)) return;
		bars.add(new Bar(() -> Core.bundle.format("bar.nh-plating", (int)m.plating(this), max), () -> Pal.techBlue, () -> m.plating(this) / max)).row();
	}

	@Override
	public void addStats(Table t){
		super.addStats(t);
		t.add(Core.bundle.format("ability.nh-plating.stats", max, regen, window / 60f, laserMult, dotMult, dotCapacity * 100f, dotPause / 60f)).wrap().width(320f).left();
		t.row();
	}

	@Override
	public String localized(){
		return Core.bundle.get("ability.nh-plating", "Reactive plating");
	}
}
