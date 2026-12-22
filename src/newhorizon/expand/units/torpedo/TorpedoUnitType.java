package newhorizon.expand.units.torpedo;

import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.util.Log;
import arc.util.Tmp;
import mindustry.gen.Unit;
import mindustry.type.unit.MissileUnitType;
import newhorizon.expand.zmodular.TorpedoEntity;

/**
 * A missile unit that sails: it follows the water, homes on the nearest target (or where its launcher aims) and goes off when it arrives or runs out of time.
 *
 * <p>If its sprite is not in the atlas it draws a plain torpedo shape instead of the game's missing-texture square, and says so in the log.
 */
public class TorpedoUnitType extends MissileUnitType{
	public TorpedoUnitType(String name){
		super(name);
		constructor = TorpedoEntity::new;
		flying = false;
		naval = true;
		controller = u -> new TorpedoAI();
	}

	@Override
	public void load(){
		super.load();
		if(!region.found()) Log.warn("Torpedo sprite '@' is not in the atlas; drawing a plain shape.", name);
	}

	/** A torpedo is on the water: it has no shadow (and the shadow would be drawn from the icon). */
	@Override
	public void drawShadow(Unit unit){}

	@Override
	public void drawBody(Unit unit){
		if(region.found()){
			super.drawBody(unit);
			return;
		}
		float r = unit.rotation;
		Draw.color(Color.valueOf("14202a"));
		Lines.stroke(4.4f);
		Lines.lineAngleCenter(unit.x, unit.y, r, 13f);
		Fill.tri(unit.x + Tmp.v1.trns(r, 8f).x + Tmp.v2.trns(r + 90f, 2.7f).x, unit.y + Tmp.v1.y + Tmp.v2.y, unit.x + Tmp.v1.x - Tmp.v2.x, unit.y + Tmp.v1.y - Tmp.v2.y, unit.x + Tmp.v3.trns(r, 13f).x, unit.y + Tmp.v3.y);
		Draw.color(Color.valueOf("7aa6bd"));
		Lines.stroke(3.2f);
		Lines.lineAngleCenter(unit.x, unit.y, r, 12f);
		Draw.color(Color.valueOf("ff6a2a"));
		Lines.stroke(3.2f);
		Lines.lineAngleCenter(unit.x - Tmp.v1.trns(r, 1f).x, unit.y - Tmp.v1.y, r, 2f);
		Draw.reset();
	}
}
