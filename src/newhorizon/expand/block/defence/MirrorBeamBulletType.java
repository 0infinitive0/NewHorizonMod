package newhorizon.expand.block.defence;

import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.Lines;
import arc.math.Mathf;
import arc.util.Time;
import arc.util.Tmp;
import mindustry.entities.bullet.LaserBulletType;
import mindustry.gen.Bullet;
import mindustry.graphics.Drawf;

/**
 * The beam a {@link MirrorWall} sends back for a continuous beam. A continuous beam is drawn as one steady bar as wide as its {@code width}, and the wall
 * makes a new short beam on every damage tick, so this one is drawn like the continuous beam is (same width, same colours, each layer a little thinner
 * than the one below) and keeps that width until the last part of its life, so the beams that follow each other read as one beam.
 */
public class MirrorBeamBulletType extends LaserBulletType{
	/** How thick the thinnest layer is compared to the widest, as for a continuous laser. */
	public float strokeFrom = 1f, strokeTo = 0.5f;
	public float oscScl = 2f, oscMag = 0.3f;
	/** The part of its life, at the end, over which it thins away. */
	public float fadePart = 0.3f;

	public MirrorBeamBulletType(float damage){
		super(damage);
	}

	@Override
	public void draw(Bullet b){
		float realLength = b.fdata;
		float fout = Mathf.clamp(b.fout() / fadePart);
		float baseLen = realLength * Mathf.curve(b.fin(), 0f, 0.1f);
		float rot = b.rotation();
		for(int i = 0; i < colors.length; i++){
			Draw.color(colors[i]);
			float t = colors.length > 1 ? i / (float)(colors.length - 1) : 0f;
			float stroke = (width + Mathf.absin(Time.time, oscScl, oscMag)) * fout * Mathf.lerp(strokeFrom, strokeTo, t);
			Lines.stroke(stroke);
			Lines.lineAngle(b.x, b.y, rot, baseLen, false);
			Fill.circle(b.x, b.y, stroke / 2f);
			Tmp.v1.trns(rot, baseLen);
			Fill.circle(b.x + Tmp.v1.x, b.y + Tmp.v1.y, stroke / 2f);
		}
		Draw.reset();
		Tmp.v1.trns(rot, baseLen * 1.05f);
		Drawf.light(b.x, b.y, b.x + Tmp.v1.x, b.y + Tmp.v1.y, width * 1.6f * fout, colors[0], 0.6f);
	}
}
