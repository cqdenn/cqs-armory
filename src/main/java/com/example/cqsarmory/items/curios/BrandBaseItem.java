package com.example.cqsarmory.items.curios;

import com.example.cqsarmory.registry.CQComponentRegistry;
import io.redspace.ironsspellbooks.item.curios.CurioBaseItem;
import io.redspace.skillcasting.container.ISkillContainer;
import io.redspace.skillcasting.skill.SkillData;

public class BrandBaseItem extends CurioBaseItem {

    public BrandBaseItem(Properties properties, SkillData... spellDataRegistryHolders) {
        super(properties.component(CQComponentRegistry.WEAPON_SKILL_CONTAINER, ISkillContainer.create(true, spellDataRegistryHolders)));
    }
}
