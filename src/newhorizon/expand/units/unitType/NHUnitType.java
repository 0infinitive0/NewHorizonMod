package newhorizon.expand.units.unitType;

import arc.struct.Seq;
import mindustry.graphics.MultiPacker;
import mindustry.type.ItemStack;
import mindustry.type.StatusEffect;
import mindustry.type.UnitType;
import mindustry.type.Weapon;
import mindustry.world.meta.Stat;
import mindustry.world.meta.StatValues;
import newhorizon.content.NHItems;
import newhorizon.util.func.GridUtil;

public class NHUnitType extends UnitType {
    public NHUnitType(String name) {
        super(name);

    }

    @Override
    public void init() {
        super.init();
        float maxWeaponRange = 0;
        for (Weapon weapon : weapons) {
            if (weapon.range() > maxWeaponRange) {
                maxWeaponRange = weapon.range();
            }
        }
        fogRadius = maxWeaponRange / 8;
    }

    /**
     * The unit's info page lists every effect it is immune to, the hidden ones too (and the Ancient units are immune to every harmful effect
     * there is). Those are left off the page; the unit keeps the immunity.
     */
    @Override
    public void setStats() {
        super.setStats();
        if (!immunities.toSeq().contains(StatusEffect::isHidden)) return;
        stats.remove(Stat.immunities);
        Seq<StatusEffect> shown = immunities.toSeq().select(s -> !s.isHidden()).sort();
        if (shown.any()) stats.add(Stat.immunities, StatValues.statusEffects(shown));
    }

    @Override
    public void createIcons(MultiPacker packer) {
        super.createIcons(packer);
        GridUtil.register(this);
    }

    public void setRequirements(ItemStack[] stacks) {
        cachedRequirements = stacks;
        totalRequirements = firstRequirements = ItemStack.mult(stacks, 1 / 15f);
    }
}
